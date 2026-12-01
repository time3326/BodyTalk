package com.smhrd.service;

import com.smhrd.entity.FoodDb;
import com.smhrd.repository.FoodDbRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 식단 사진 음식 인식 (11/25 팀원 FoodChat.java를 서비스로 옮김 → 12/01 비전 LLM(FastAPI)으로 교체)
 *
 *  흐름: 사진 → AI 서버(/recognize/food)가 '음식 DB(food_db)에 있는 음식'으로 연결
 *        → 확정(match): 화면이 바로 목록에 넣음
 *        → 후보(cands) 또는 못 찾음: 식약처 후보(gov)를 같이 보여 줌 → 그래도 없으면 화면에서 직접 입력
 *        → 식약처 음식을 고르면 AI가 알려 준 음식 분류의 1회 제공량(food_db 같은 분류의 중앙값)을 연결
 *
 *  - recognize: 음식 사진 → [{name, match(food_db 1인분 값), cands(후보), category}]
 *  - gov: 음식 이름 + 분류 → 식약처 식품영양성분DB(FoodNtrCpntDbInfo03) 후보, 값은 '분류의 1회 제공량' 기준으로 환산
 * 키는 환경변수로만 받는다: FOOD_API_KEY(공공데이터포털 Decoding 키). OPENAI_API_KEY는 이제 AI 서버(FastAPI)의 .env에만 있으면 된다.
 * 사진은 AI 서버로 보내기만 하고 바디톡 서버·DB에는 저장하지 않는다.
 */
@Service
public class FoodVisionService {

    private static final Set<String> TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final long CATALOG_TTL_MS = 10 * 60 * 1000L;   // 음식 DB 목록을 10분 동안 기억 (매 사진마다 DB를 읽지 않으려고)

    /**
     * 식약처 검색에서 AI가 부르는 이름과 식약처 이름이 자주 다른 것 (찾을 때만 바꿔 씀).
     * 같은 음식이 다른 이름으로 있을 때 여기 한 줄씩 추가.
     */
    private static final Map<String, String> ALIAS = Map.ofEntries(
            Map.entry("밥", "쌀밥"), Map.entry("공기밥", "쌀밥"), Map.entry("흰밥", "쌀밥"), Map.entry("흰쌀밥", "쌀밥"),
            Map.entry("김치", "배추김치"));

    /** 찾을 때 쓸 이름: 띄어쓰기 없앤 뒤 ALIAS에 있으면 바꾼 이름, 없으면 그대로 */
    public static String searchName(String name) {
        String k = name == null ? "" : name.replaceAll("\\s+", "");
        return ALIAS.getOrDefault(k, k);
    }
    private static final String GOV_URL = "https://apis.data.go.kr/1471000/FoodNtrCpntDbInfo03/getFoodNtrCpntDbInq03";

    /** 한 음식 분류의 1회 제공량 (grams가 null이면 그 분류의 1인분 값이 없다는 뜻) */
    private record Portion(BigDecimal grams, String unit) {}

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper om;
    private final AiServerClient ai;
    private final FoodDbRepository foodRepo;
    private final String foodKey;

    private volatile String catalogJson;
    private volatile long catalogAt;
    private volatile Map<String, Integer> nameIdx = Map.of();   // 12/01 띄어쓰기 뺀 음식 DB 이름 → 음식 번호 (AI가 확정 못 한 이름을 이름 그대로 다시 찾을 때 씀)
    private final Map<String, Portion> portions = new ConcurrentHashMap<>();   // 분류 → 1회 제공량 (food_db를 고치면 서버를 다시 켜야 반영)

    public FoodVisionService(ObjectMapper om, AiServerClient ai, FoodDbRepository foodRepo,
                             @Value("${FOOD_API_KEY:}") String foodKey) {
        this.om = om;
        this.ai = ai;
        this.foodRepo = foodRepo;
        this.foodKey = foodKey == null ? "" : foodKey.trim();
    }

    /** 사진 인식을 쓸 수 있는지. 이제 OpenAI 키는 AI 서버가 갖고 있어서 항상 true (AI 서버가 꺼져 있으면 인식할 때 오류 문장이 나옴) */
    public boolean ready() { return true; }

    /** 식약처 후보 찾기를 쓸 수 있는지 (FOOD_API_KEY 있음) */
    public boolean govReady() { return !foodKey.isEmpty(); }

    // ================= 사진 → 음식 DB =================

    /**
     * 사진 속 음식 (최대 8개). 항목마다:
     *   name     : 확정이면 음식 DB 이름, 아니면 사진에서 본 이름 (식약처 검색어)
     *   match    : 음식 DB로 확정된 음식 (1인분 기준 id·name·portion·kcal·carb·protein·fat·avoid) 또는 null
     *   cands    : 확정은 아니지만 비슷한 음식 DB 후보 (같은 모양, 최대 3개)
     *   category : 음식 DB 분류 (식약처 음식의 1회 제공량을 연결할 때 씀) 또는 null
     * 사진이 잘못됐으면 IllegalArgumentException(화면 문장), AI 서버 문제는 AiServerException
     */
    public List<Map<String, Object>> recognize(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("사진을 골라 주세요");
        String type = file.getContentType();
        if (type == null || !TYPES.contains(type)) throw new IllegalArgumentException("JPG, PNG, WEBP 사진만 올릴 수 있어요");
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("사진은 10MB 이하로 올려 주세요");

        Map<String, Object> res;
        try {
            String fn = file.getOriginalFilename() == null || file.getOriginalFilename().isBlank() ? "meal.jpg" : file.getOriginalFilename();
            res = ai.recognizeFood(file.getBytes(), fn, type, foodsJson());
        } catch (IOException e) {
            throw new AiServerException("사진을 읽지 못했어요", e);
        }

        List<Map<String, Object>> raw = items(res.get("foods"));
        Set<Integer> ids = new LinkedHashSet<>();
        for (Map<String, Object> m : raw) {
            addId(ids, m.get("food_id"));
            for (Map<String, Object> c : items(m.get("candidates"))) addId(ids, c.get("food_id"));
        }
        Map<Integer, FoodDb> byId = new HashMap<>();
        if (!ids.isEmpty()) for (FoodDb f : foodRepo.findAllById(ids)) byId.put(f.getFoodId(), f);   // AI가 준 번호가 DB에 진짜 있는지 한 번 더 확인

        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> m : raw) {
            String name = str(m.get("name"));
            Integer fid = toInt(m.get("food_id"));
            FoodDb hit = fid == null ? null : byId.get(fid);
            if (hit == null) {   // AI가 '오이 스틱'처럼 확정을 못 했어도, 모양 말을 뺀 이름이 음식 DB 이름과 같으면 바로 확정
                Integer nid = resolveByName(name);
                if (nid == null) nid = resolveByName(str(m.get("seen_name")));
                if (nid != null) hit = foodRepo.findById(nid).orElse(null);
            }
            List<Map<String, Object>> cands = new ArrayList<>();
            for (Map<String, Object> c : items(m.get("candidates"))) {
                Integer cid = toInt(c.get("food_id"));
                FoodDb f = cid == null ? null : byId.get(cid);
                if (f != null) cands.add(dbMap(f));
            }
            if (hit == null) {   // '생선구이'·'고기구이'처럼 사진만으로 종류를 못 정하는 말: 음식 DB의 구이 음식들을 후보로 펼침 (AI 후보가 먼저)
                Set<Object> have = new HashSet<>();
                for (Map<String, Object> c : cands) have.add(c.get("id"));
                for (FoodDb f : groupOf(name)) if (have.add(f.getFoodId())) cands.add(dbMap(f));
            }
            if (name.isBlank() && hit != null) name = hit.getFoodName();
            if (name.isBlank()) continue;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", name);
            item.put("match", hit == null ? null : dbMap(hit));
            item.put("cands", hit == null ? cands : List.of());
            String cat = str(m.get("category"));
            item.put("category", cat.isBlank() ? null : cat);
            out.add(item);
        }
        return out;
    }

    /**
     * AI 서버에 보낼 음식 DB 목록 JSON: [{"id":1,"name":"후라이드치킨","category":"치킨"}, ...]
     * 음식 번호(food_id)는 자동 증가라 SQL 파일 대신 food_db 테이블에서 바로 읽는다. 10분 동안 기억해 둠.
     */
    private String foodsJson() {
        long now = System.currentTimeMillis();
        String cached = catalogJson;
        if (cached != null && now - catalogAt < CATALOG_TTL_MS) return cached;
        ArrayNode arr = om.createArrayNode();
        Map<String, Integer> idx = new HashMap<>();
        for (FoodDbRepository.FoodBrief f : foodRepo.findAllBy()) {
            if (f.getFoodName() != null) idx.putIfAbsent(f.getFoodName().replaceAll("\\s+", ""), f.getFoodId());
            ObjectNode o = arr.addObject();
            o.put("id", f.getFoodId());
            o.put("name", f.getFoodName());
            if (f.getFoodCategory() != null) o.put("category", f.getFoodCategory());
        }
        String json = om.writeValueAsString(arr);
        nameIdx = idx;
        catalogJson = json;
        catalogAt = now;
        return json;
    }

    /**
     * 종류를 못 정하는 말 → 음식 DB 분류들. 이 말이 나오면 그 분류에서 이름에 '구이'가 들어간 음식을 후보로 보여 준다.
     * 생선·고기 종류를 늘리려면 음식 DB에 '○○구이'를 추가하면 자동으로 후보에 들어간다. 말이 더 필요하면 여기 한 줄 추가.
     */
    private static final Map<String, List<String>> GROUPS = Map.ofEntries(
            Map.entry("생선구이", List.of("생선/해산물")), Map.entry("구운생선", List.of("생선/해산물")),
            Map.entry("고기구이", List.of("소고기", "돼지고기", "고기요리")), Map.entry("구운고기", List.of("소고기", "돼지고기", "고기요리")),
            Map.entry("고기", List.of("소고기", "돼지고기", "고기요리")),
            Map.entry("닭구이", List.of("닭고기")), Map.entry("닭고기구이", List.of("닭고기")));
    private static final int GROUP_MAX = 12;

    private List<FoodDb> groupOf(String name) {
        List<String> cats = GROUPS.get(name == null ? "" : name.replaceAll("\\s+", ""));
        if (cats == null) return List.of();
        List<FoodDb> out = new ArrayList<>();
        for (String c : cats) {
            for (FoodDb f : foodRepo.findByFoodCategory(c)) {
                if (f.getFoodName() != null && f.getFoodName().contains("구이")) out.add(f);
            }
        }
        return out.size() > GROUP_MAX ? new ArrayList<>(out.subList(0, GROUP_MAX)) : out;
    }

    /** 이름 뒤에 붙어도 음식 자체는 같은 말 (오이 스틱 = 오이). 여기에 한 단어씩 추가 */
    private static final String[] SHAPE = {"스틱", "슬라이스", "조각", "토막", "큐브"};

    /** 이름이 음식 DB 이름과 똑같거나(띄어쓰기 무시), 모양 말(스틱 등)을 빼면 똑같을 때 그 음식 번호. 없으면 null */
    private Integer resolveByName(String name) {
        String k = name == null ? "" : name.replaceAll("\\s+", "");
        if (k.isEmpty()) return null;
        Integer id = nameIdx.get(k);
        if (id != null) return id;
        for (String sh : SHAPE) {
            if (k.endsWith(sh) && k.length() > sh.length()) {
                id = nameIdx.get(k.substring(0, k.length() - sh.length()));
                if (id != null) return id;
            }
        }
        return null;
    }

    /** food_db 1건 → 화면용 (RecordService.searchFoods 와 같은 모양: 1인분 기준) */
    private static Map<String, Object> dbMap(FoodDb f) {
        BigDecimal r = RecordService.perServing(f);
        BigDecimal g = f.getPortionSize() != null && f.getPortionSize().signum() > 0 ? f.getPortionSize() : f.getServingSizeG();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getFoodId());
        m.put("name", f.getFoodName());
        m.put("portion", g == null ? "" : g.stripTrailingZeros().toPlainString() + (f.getServingUnit() == null ? "g" : f.getServingUnit()));
        m.put("kcal", times(f.getCalories(), r));
        m.put("carb", times(f.getCarbs(), r));
        m.put("protein", times(f.getProtein(), r));
        m.put("fat", times(f.getFat(), r));
        m.put("avoid", Boolean.TRUE.equals(f.getAvoidForDietDrug()));
        return m;
    }

    // ================= 식약처 (음식 DB에 없을 때) =================

    /**
     * 식약처 식품영양성분DB 후보 최대 5개. 이름이 검색어와 가까운 순서, 같은 이름은 한 번만.
     * category(음식 DB 분류)를 알면 그 분류의 1회 제공량(중앙값) 기준으로, 모르면 식약처 기준량(보통 100g)을 1인분으로 환산해서 돌려준다.
     * 값(1인분 기준): name, maker(있으면), portion(예: "250g"), kcal, carb, protein, fat, baseG(식약처 기준량)
     */
    public List<Map<String, Object>> gov(String q, String category) {
        if (!govReady()) throw new IllegalStateException("식약처 영양 DB 찾기가 아직 준비 중이에요");
        String name = q == null ? "" : q.strip();
        if (name.isEmpty() || name.length() > 40) throw new IllegalArgumentException("음식 이름을 확인해 주세요");
        Portion portion = portionOf(category);
        // 바꿔 찾을 이름(공기밥→쌀밥 등)으로 먼저, 없으면 원래 이름으로
        String alt = searchName(name);
        if (!alt.equals(name)) {
            List<Map<String, Object>> r = govOnce(alt, portion);
            if (!r.isEmpty()) return r;
        }
        return govOnce(name, portion);
    }

    /** 음식 분류의 1회 제공량 = food_db에서 같은 분류 음식들의 portion_size 중앙값 (예: 면/파스타 250g, 국/찌개/탕은 그 분류 값) */
    private Portion portionOf(String category) {
        if (category == null || category.isBlank()) return new Portion(null, "g");
        return portions.computeIfAbsent(category.strip(), c -> {
            List<BigDecimal> v = new ArrayList<>();
            Map<String, Integer> units = new HashMap<>();
            for (FoodDb f : foodRepo.findByFoodCategory(c)) {
                if (f.getPortionSize() != null && f.getPortionSize().signum() > 0) v.add(f.getPortionSize());
                units.merge(f.getServingUnit() == null ? "g" : f.getServingUnit(), 1, Integer::sum);
            }
            if (v.isEmpty()) return new Portion(null, "g");
            Collections.sort(v);
            int n = v.size();
            BigDecimal med = n % 2 == 1 ? v.get(n / 2)
                    : v.get(n / 2 - 1).add(v.get(n / 2)).divide(BigDecimal.valueOf(2), 0, RoundingMode.HALF_UP);
            String unit = units.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("g");
            return new Portion(med.setScale(0, RoundingMode.HALF_UP), unit);
        });
    }

    private List<Map<String, Object>> govOnce(String name, Portion portion) {
        String url = GOV_URL + "?type=json&pageNo=1&numOfRows=30"   // 넉넉히 받아서 이름이 가까운 순으로 5개만 고름
                + "&serviceKey=" + URLEncoder.encode(foodKey, StandardCharsets.UTF_8)
                + "&FOOD_NM_KR=" + URLEncoder.encode(name, StandardCharsets.UTF_8);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(25)).GET().build();
        try {
            JsonNode body = om.readTree(send(req, "식약처")).path("body");
            JsonNode items = body.path("items");
            if (items.isObject()) items = items.path("item");   // 응답이 {items:{item:[..]}} 모양일 때
            Map<String, Map<String, Object>> byName = new LinkedHashMap<>();   // 같은 이름은 첫 번째만
            if (items.isArray()) for (JsonNode it : items) {
                Map<String, Object> m = new LinkedHashMap<>();
                String nm = it.path("FOOD_NM_KR").asString("");
                m.put("name", nm);
                String maker = it.path("MAKER_NM").asString("");
                m.put("maker", maker.isBlank() || "해당없음".equals(maker) ? "" : maker);
                m.put("baseG", grams(it.path("NUTRI_AMOUNT_SERV").asString(""), it.path("SERVING_SIZE").asString("")));
                // 식약처 항목 번호 (FoodNtrCpntDbInfo03 명세): AMT_NUM1 에너지 kcal, AMT_NUM3 단백질, AMT_NUM4 지방, AMT_NUM6 탄수화물 (g)
                m.put("kcal", dec(it.path("AMT_NUM1")));
                m.put("protein", dec(it.path("AMT_NUM3")));
                m.put("fat", dec(it.path("AMT_NUM4")));
                m.put("carb", dec(it.path("AMT_NUM6")));
                if (!nm.isBlank() && m.get("kcal") != null) byName.putIfAbsent(nm, m);
            }
            String key = name.replaceAll("\\s+", "");
            List<Map<String, Object>> sorted = new ArrayList<>(byName.values());
            sorted.sort(Comparator.comparingInt((Map<String, Object> m) -> rank(String.valueOf(m.get("name")), key))
                    .thenComparingInt(m -> String.valueOf(m.get("name")).length()));
            List<Map<String, Object>> out = new ArrayList<>();
            for (Map<String, Object> m : sorted) {
                out.add(toServing(m, portion));
                if (out.size() >= 5) break;
            }
            return out;
        } catch (AiServerException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new AiServerException("식약처 응답을 읽지 못했어요", e);
        }
    }

    /** 이름이 검색어와 같으면 0, 검색어로 시작하면 1, 들어 있으면 2, 그 밖 3 (띄어쓰기·밑줄 무시) */
    private static int rank(String foodName, String key) {
        String n = foodName.replaceAll("[\\s_]+", "");
        if (n.equals(key)) return 0;
        if (n.startsWith(key)) return 1;
        return n.contains(key) ? 2 : 3;
    }

    /** 식약처 기준량(baseG) 값 → 1인분 값. 분류의 1회 제공량을 알면 그 양으로, 모르면 기준량 그대로 */
    private static Map<String, Object> toServing(Map<String, Object> m, Portion p) {
        BigDecimal base = (BigDecimal) m.get("baseG");
        boolean known = p.grams() != null && base != null && base.signum() > 0;
        BigDecimal r = known ? p.grams().divide(base, 6, RoundingMode.HALF_UP) : BigDecimal.ONE;
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("name", m.get("name"));
        o.put("maker", m.get("maker"));
        o.put("portion", known ? p.grams().toPlainString() + p.unit()
                : (base == null ? "100" : base.stripTrailingZeros().toPlainString()) + "g");
        o.put("kcal", times((BigDecimal) m.get("kcal"), r));
        o.put("carb", times((BigDecimal) m.get("carb"), r));
        o.put("protein", times((BigDecimal) m.get("protein"), r));
        o.put("fat", times((BigDecimal) m.get("fat"), r));
        o.put("baseG", base);
        return o;
    }

    // ================= 작은 도우미 =================

    private String send(HttpRequest req, String who) {
        try {
            HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() != 200) throw new AiServerException(who + " HTTP " + r.statusCode());   // 키·주소는 메시지에 넣지 않음
            return r.body();
        } catch (IOException e) {
            throw new AiServerException(who + " 호출에 실패했어요", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiServerException(who + " 호출이 중단됐어요", e);
        }
    }

    /** AI 서버 응답의 목록 칸을 안전하게 꺼내기 (목록이 아니거나 항목이 객체가 아니면 건너뜀) */
    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> items(Object o) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (o instanceof List<?> list) for (Object x : list) if (x instanceof Map<?, ?> m) out.add((Map<String, Object>) m);
        return out;
    }

    private static void addId(Set<Integer> ids, Object o) {
        Integer i = toInt(o);
        if (i != null) ids.add(i);
    }

    private static Integer toInt(Object o) { return o instanceof Number n ? Integer.valueOf(n.intValue()) : null; }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o).strip(); }

    /** 값 × 배수, 소수 첫째 자리 */
    private static BigDecimal times(BigDecimal v, BigDecimal r) {
        return v == null ? null : v.multiply(r).setScale(1, RoundingMode.HALF_UP);
    }

    private static final Pattern NUM = Pattern.compile("(\\d+(?:\\.\\d+)?)");

    /** "100g", "100 g", "1회(200g)" → 숫자 g. 못 읽으면 100 */
    private static BigDecimal grams(String... s) {
        for (String v : s) {
            if (v == null || v.isBlank()) continue;
            Matcher g = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(g|ml|mL)").matcher(v);
            Matcher n = g.find() ? g : NUM.matcher(v);
            if (n == g || n.find()) {
                BigDecimal b = new BigDecimal(n.group(1));
                if (b.signum() > 0) return b.stripTrailingZeros();
            }
        }
        return new BigDecimal(100);
    }

    /** 숫자 칸 → 소수 1자리, 빈값·"-"는 null */
    private static BigDecimal dec(JsonNode n) {
        String s = n == null || n.isMissingNode() || n.isNull() ? "" : n.asString("").replace(",", "").trim();
        if (s.isEmpty() || "-".equals(s)) return null;
        try {
            return new BigDecimal(s).setScale(1, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
