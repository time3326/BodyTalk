package com.smhrd.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 챌린지 한마디 금지어 검사. 저장하기 전에 걸러서, 걸리면 저장하지 않는다.
 *  - 욕설 / 연락처(전화번호·카톡·오픈채팅) / 링크 / 약 이름
 *  - 띄어쓰기·특수문자를 빼고 비교 ("마 운 자 로", "위.고.비"도 걸림)
 *  - 결과는 화면에 그대로 보여 줄 줄: "약 이름) 마운자로 사용 불가" (욕설은 가려서 "욕설) 씨* 사용 불가")
 * 단어를 늘리려면 아래 목록에 넣으면 된다. 화면의 '사용 못하는 단어 보기'는 detail.jsp에 적혀 있음.
 */
public final class BannedWords {

    private BannedWords() {}

    /** 욕설 (화면에는 가려서 보여 줌) */
    private static final List<String> SWEAR = List.of(
        "씨발", "씨바", "씨팔", "ㅅㅂ", "ㅆㅂ", "병신", "ㅂㅅ", "개새끼", "개새", "개색", "좆", "존나", "졸라", "ㅈㄴ",
        "지랄", "ㅈㄹ", "미친놈", "미친년", "닥쳐", "엿먹", "fuck", "shit");

    /** 약 이름 (다이어트·GLP-1 약) */
    public static final List<String> DRUG = List.of(
        "마운자로", "위고비", "삭센다", "오젬픽", "젭바운드", "큐시미아",
        "mounjaro", "wegovy", "saxenda", "ozempic", "zepbound", "qsymia");

    /** 연락처로 쓰는 말 */
    private static final List<String> CONTACT_WORDS = List.of("카톡", "카카오톡", "오픈채팅", "오픈톡", "텔레그램", "라인아이디");

    /** 전화번호: 010-1234-5678, 010 1234 5678, 01012345678 */
    private static final Pattern PHONE = Pattern.compile("0\\d{1,2}[\\s.\\-]?\\d{3,4}[\\s.\\-]?\\d{4}");

    /** 링크: http, www, 도메인 (.com .kr .net ...) */
    private static final Pattern LINK = Pattern.compile(
        "(https?://\\S+|www\\.\\S+|[a-z0-9\\-]+\\.(com|net|kr|co|io|me|ly|org|link|shop)\\b\\S*)",
        Pattern.CASE_INSENSITIVE);

    /** 걸린 항목마다 한 줄. 아무것도 없으면 빈 목록 */
    public static List<String> check(String text) {
        Set<String> out = new LinkedHashSet<>();
        if (text == null || text.isBlank()) return new ArrayList<>(out);
        String plain = normalize(text);

        for (String w : SWEAR)  if (plain.contains(w)) out.add("욕설) " + mask(w) + " 사용 불가");

        Matcher m = PHONE.matcher(text);
        while (m.find()) out.add("연락처) " + m.group().strip() + " 사용 불가");
        if (out.stream().noneMatch(s -> s.startsWith("연락처)"))) {   // 숫자 사이에 다른 글자를 끼운 경우
            Matcher d = Pattern.compile("01\\d{8,9}").matcher(text.replaceAll("[^0-9]", ""));
            if (d.find()) out.add("연락처) 전화번호 사용 불가");
        }
        for (String w : CONTACT_WORDS) if (plain.contains(w)) out.add("연락처) " + w + " 사용 불가");

        Matcher l = LINK.matcher(text);
        while (l.find()) out.add("링크) " + l.group() + " 사용 불가");

        for (String w : DRUG)   if (plain.contains(w)) out.add("약 이름) " + w + " 사용 불가");
        return new ArrayList<>(out);
    }

    /** 소문자 + 한글·영문·숫자·자모만 남김 */
    private static String normalize(String s) {
        return s.toLowerCase().replaceAll("[^0-9a-z가-힣ㄱ-ㅎㅏ-ㅣ]", "");
    }

    /** 씨발 → 씨* */
    private static String mask(String w) {
        return w.charAt(0) + "*".repeat(w.length() - 1);
    }
}
