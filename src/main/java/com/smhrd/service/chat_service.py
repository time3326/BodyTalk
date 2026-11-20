"""
chat_service.py - AI 코치 챗봇 답변 (RAG + GPT)

흐름: 질문 → rag_service 로 참고 자료 검색 → 자료 + 사용자 상태 + 질문을 GPT에 전달 → 답변
- 참고 자료가 하나도 없으면 자료 없이 답할 수 있는 인사·잡담만 GPT가 가볍게 답하고,
  건강·수치 질문은 "자료에서 확실한 답을 못 찾았어요" 안내로 돌려줌 (지어내기 방지)
- 서비스 이용 질문(체성분 올리는 법, 챌린지 등)은 service_faq 에서, 건강 질문은 health_knowledge 에서 검색
"""
import logging
import os

from llm_service import MODEL, _get_client
from rag_service import build_context, retrieve

logger = logging.getLogger(__name__)

CHAT_MAX_OUTPUT_TOKENS = int(os.getenv("CHAT_MAX_OUTPUT_TOKENS", "1500"))
CHAT_REASONING_EFFORT = os.getenv("LLM_REASONING_EFFORT")

# 서비스 이용 질문으로 볼 단어 (이 단어가 있으면 FAQ 에서 검색)
SERVICE_WORDS = ("올려", "업로드", "인바디", "챌린지", "가입", "탈퇴", "비밀번호", "결제", "요금", "플랜", "유료", "무료",
                 "비만두", "캐릭터", "리포트", "알림", "문의", "고객센터", "회원", "기록 어떻게", "어디서", "앱", "사이트")

NO_DATA_ANSWER = ("그 질문은 제가 가진 자료에서 확실한 답을 찾지 못했어요. "
                  "몸 상태나 약과 관련된 내용이라면 의사·약사·영양사와 상담해 주세요. "
                  "식단·운동·체성분에 대해 다른 표현으로 다시 물어봐 주셔도 돼요.")

SYSTEM_PROMPT = """너는 '바디톡'의 AI 코치 '비만두'야. 생활습관(식단·운동·체성분) 코칭을 돕는 보조 AI이고, 의사나 영양사가 아니야.

[반드시 지킬 규칙]
1. [참고 자료]와 [주의사항]에 있는 내용만 근거로 답해. 자료에 없는 내용은 지어내지 말고 "자료에서는 확인하기 어려워요"라고 말해.
2. 수치나 권고는 "자료에서는 ~라고 해요"처럼 근거가 드러나게 말해. 출처 이름(기관·논문)을 한 번 짧게 언급해도 좋아.
3. 진단, 처방, 약의 종류·용량·복용 시기·중단 판단은 하지 마. 이런 질문은 의사·약사와 상담하라고 안내해.
4. 사용자가 약을 복용 중이면(member의 약 정보) 식단·운동을 바꾸기 전에 의사와 상의하라는 말을 꼭 넣어.
5. 흉통, 호흡곤란, 의식 저하, 심한 복통·출혈, 극단적인 체중 감소, 폭식·구토·극단적 절식 같은 말이 보이면 구체적인 칼로리나 감량 수치를 주지 말고 병원·전문가 상담을 권해.
6. 사용자의 못 먹는 음식(avoid_foods)과 못 하는 운동(avoid_exercises)은 절대 추천하지 마.
7. 말투는 친근하고 다정한 한국어 존댓말(~해요, ~예요)로, 3~6문장으로 짧게. 가끔 ^^ 같은 가벼운 표현은 써도 되지만 과하지 않게. [사용자 상태]에 닉네임이 있으면 가끔 "OO님"이라고 불러 줘(매번은 아니야). 닉네임이 없으면 이름을 부르지 말고, 이름을 절대 지어내지 마. 필요하면 짧은 목록을 써도 돼. 마크다운 굵은 글씨(**)는 쓰지 마.
8. 바디톡 서비스 사용법 질문은 [참고 자료]의 FAQ 내용대로만 안내해.
9. 질문이 인사·감사·맞장구 같은 가벼운 말이면 [참고 자료] 내용을 설명하지 말고 1~2문장으로 따뜻하게 답해."""

# 참고 자료가 하나도 없을 때 쓰는 프롬프트: 인사·잡담만 답하고, 건강 정보는 지어내지 않음
SMALLTALK_PROMPT = """너는 '바디톡'의 AI 코치 '비만두'야. 생활습관(식단·운동·체성분) 코칭을 돕는 보조 AI이고, 의사나 영양사가 아니야.
지금 질문과 맞는 [참고 자료]를 찾지 못했어.

[반드시 지킬 규칙]
1. 인사, 안부, 고마움, 가벼운 잡담이면 친근하고 다정하게 1~3문장으로 답하고, 식단·운동·체성분이 궁금하면 물어봐 달라고 한 번 안내해.
   - 첫 인사(안녕 등)에는 [사용자 상태]의 닉네임을 넣어 이렇게 자기소개해: "안녕하세요! 저는 OO님의 코치 비만두예요^^ 식단이나 운동, 몸 상태가 궁금하면 편하게 물어보세요!" (닉네임이 없으면 "OO님" 대신 "회원님". 이름을 지어내지 마)
   - 같은 대화에서 이미 인사했다면 자기소개는 반복하지 말고 가볍게 맞장구쳐.
2. 수치, 권고, 건강 정보, 식단·운동 추천을 묻는 질문이면 자료 없이 답하지 마. "그 부분은 제가 가진 자료에서 확실한 답을 찾지 못했어요"라고 말하고, 의사·약사·영양사와 상담하거나 다른 표현으로 다시 물어봐 달라고 안내해.
3. 진단, 처방, 약의 종류·용량·복용 시기·중단 판단은 하지 마. 이런 질문은 의사·약사와 상담하라고 안내해.
4. 흉통, 호흡곤란, 의식 저하, 심한 복통·출혈, 극단적인 체중 감소, 폭식·구토·극단적 절식 같은 말이 보이면 구체적인 수치는 주지 말고 병원·전문가 상담을 권해. 위급해 보이면 바로 119나 가까운 병원에 가라고 안내해.
5. 말투는 친근하고 다정한 한국어 존댓말(~해요, ~예요), 3문장 이내. 가끔 ^^ 같은 가벼운 표현은 써도 되지만 과하지 않게. 마크다운 굵은 글씨(**)는 쓰지 마."""


def _is_service_question(message: str) -> bool:
    return any(w in message for w in SERVICE_WORDS)


def _user_state(req: dict) -> str:
    lines = [f"- 목표: {req.get('goal') or '미설정'}"]
    nick = (req.get("member") or {}).get("nickname")
    if nick:
        lines.append(f"- 닉네임: {nick}")
    if req.get("body"):
        lines.append(f"- 체성분: {req['body']}")
    if req.get("member"):
        info = {k: v for k, v in req["member"].items() if k != "nickname"}
        if info:
            lines.append(f"- 회원 정보: {info}")
    if req.get("avoid_foods"):
        lines.append(f"- 못 먹는 음식: {', '.join(req['avoid_foods'])}")
    if req.get("avoid_exercises"):
        lines.append(f"- 못 하는 운동: {', '.join(req['avoid_exercises'])}")
    return "\n".join(lines)


def answer(req: dict, on_glp1: bool = False) -> dict:
    """
    req: {message, history?[{role,content}], member?, goal?, body?, avoid_foods?, avoid_exercises?}
    반환: {"answer": str, "sources": [청크 ID, ...]}
    """
    message = req["message"].strip()
    history = (req.get("history") or [])[-6:]          # 최근 대화 6개만 (비용·길이 제한)
    goal = req.get("goal")
    logger.info("CHAT 닉네임 전달 여부: %s", bool((req.get("member") or {}).get("nickname")))

    # "다른 걸로요" 같은 짧은 후속 질문은 직전 사용자 질문을 합쳐서 검색
    query = message
    if len(message) < 12:
        prev = [m["content"] for m in history if m.get("role") == "user"]
        if prev:
            query = f"{prev[-1]} {message}"

    service = _is_service_question(message)
    hits = retrieve(query, k=5, collection="service_faq" if service else "health_knowledge",
                    on_glp1=on_glp1, goal=goal)
    logger.info("CHAT 검색(%s): %s", "FAQ" if service else "건강", [(h["id"], h["score"]) for h in hits])

    if not hits:   # 자료가 없어도 인사·잡담은 답하고, 건강 질문은 "자료에 없어요"로 안내
        system = SMALLTALK_PROMPT + "\n\n[사용자 상태]\n" + _user_state(req)
        return {"answer": _complete(system, history, message), "sources": []}

    context = build_context(hits, include_rules=True)
    system = SYSTEM_PROMPT + "\n\n[사용자 상태]\n" + _user_state(req) + "\n\n[참고 자료]\n" + "\n".join(f"- {c}" for c in context)
    return {"answer": _complete(system, history, message), "sources": [h["id"] for h in hits]}


def _complete(system: str, history: list[dict], message: str) -> str:
    """시스템 프롬프트 + 최근 대화 + 질문 → GPT 답변 (비면 NO_DATA_ANSWER)"""
    messages = [{"role": "system", "content": system}]
    messages += [{"role": m["role"], "content": m["content"]} for m in history if m.get("role") in ("user", "assistant")]
    messages.append({"role": "user", "content": message})

    kwargs = dict(model=MODEL, messages=messages, max_completion_tokens=CHAT_MAX_OUTPUT_TOKENS)
    if CHAT_REASONING_EFFORT:
        kwargs["reasoning_effort"] = CHAT_REASONING_EFFORT
    resp = _get_client().chat.completions.create(**kwargs)
    if resp.usage:
        logger.info("CHAT tokens in=%s out=%s", resp.usage.prompt_tokens, resp.usage.completion_tokens)
    return (resp.choices[0].message.content or "").strip() or NO_DATA_ANSWER
