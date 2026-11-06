<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>바디톡 - AI 건강 코칭</title>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Noto+Sans+KR:wght@300;400;500;600;700&display=swap">
<link rel="stylesheet" href="${ctx}/css/landing.css">
</head>
<body>
<div style="background: #FFFFFF; color: #0E1A16; font-family: 'Noto Sans KR', 'Pretendard', system-ui, sans-serif; font-size: 16px; line-height: 1.7">

<section aria-label="소개" style="position: relative; min-height: 780px; background: #13201B; color: #FFFFFF; display: flex; flex-direction: column; overflow: hidden">
<img class="slide-img on" src="${ctx}/img/slide1.jpg" alt="한강변을 달리는 남성" style="object-position: 50% 18%">
<img class="slide-img" src="${ctx}/img/slide2.jpg" alt="한강변을 달리는 여성" style="object-position: 50% 30%">
<img class="slide-img" src="${ctx}/img/slide3.jpg" alt="샐러드를 먹으며 노트북으로 식단 분석을 보는 남성" style="object-position: 35% 40%">
<div style="position: absolute; top: 0; bottom: 0; left: 40%; width: 200px; background: linear-gradient(90deg, #13201B 0%, rgba(19,32,27,0) 100%)"></div>
<div style="position: absolute; right: 32px; bottom: 96px; z-index: 2; display: flex; flex-direction: column; gap: 2px">
<button type="button" class="dot on" aria-label="1번 슬라이드 보기"><span></span></button>
<button type="button" class="dot" aria-label="2번 슬라이드 보기"><span></span></button>
<button type="button" class="dot" aria-label="3번 슬라이드 보기"><span></span></button>
</div>

<header style="position: relative; z-index: 1; background: rgba(19,32,27,0.55)">
<nav aria-label="주 메뉴" style="max-width: 1200px; margin: 0 auto; padding: 24px; display: flex; flex-wrap: wrap; align-items: center; gap: 12px 40px">
<a href="${ctx}/" style="display: flex; align-items: center; gap: 10px; color: #FFFFFF; text-decoration: none; font-weight: 700; font-size: 20px">
<span style="width: 34px; height: 34px; border-radius: 10px; background: #0B7A5F; display: flex; align-items: center; justify-content: center"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#FFFFFF" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12h4l3-7 4 14 3-7h4"></path></svg></span>바디톡</a>
<div style="display: flex; flex-wrap: wrap; gap: 4px 28px; flex: 1 1 auto; font-size: 15px">
<a href="#features" style="color: #FFFFFF; text-decoration: none">서비스 소개</a>
<a href="#how" style="color: #FFFFFF; text-decoration: none">이용 방법</a>
<a href="#plan" style="color: #FFFFFF; text-decoration: none">요금 안내</a>
</div>
<div style="display: flex; gap: 10px">
<a href="${ctx}/login" style="display: inline-flex; align-items: center; min-height: 44px; padding: 0 18px; color: #FFFFFF; text-decoration: none; font-weight: 500">로그인</a>
<a href="${ctx}/signup" style="display: inline-flex; align-items: center; min-height: 44px; padding: 0 20px; border-radius: 999px; background: #FFFFFF; color: #0E1A16; text-decoration: none; font-weight: 600">무료로 시작하기</a>
</div>
</nav>
</header>

<div style="position: relative; z-index: 1; flex: 1; max-width: 1200px; width: 100%; box-sizing: border-box; margin: 0 auto; padding: 80px 24px 96px; display: flex; flex-direction: column; justify-content: center; gap: 28px">
<span id="s-eyebrow" style="font-size: 14px; font-weight: 600; letter-spacing: 0.12em; color: #9FE0C8">AI HEALTH COACHING</span>
<h1 style="margin: 0; font-size: 52px; line-height: 1.25; font-weight: 300; letter-spacing: -0.02em; max-width: 560px"><span id="s-l1">매일의 체성분 기록이</span><br><b id="s-bold" style="font-weight: 700">나만의 코칭</b><span id="s-rest">이 됩니다</span></h1>
<p id="s-body" style="margin: 0; font-size: 17px; line-height: 1.8; color: #D3DCD8; max-width: 480px; min-height: 61px">인바디 결과 화면과 식단 사진만 올리면, AI 코치가 근육은 지키고 체지방은 줄이는 하루 계획을 알려드려요.</p>
<div style="display: flex; align-items: center; gap: 12px; font-size: 13px; color: #9FB0A9; letter-spacing: 0.08em"><b id="s-num" style="color: #FFFFFF">01</b><span style="width: 48px; height: 1px; background: rgba(255,255,255,0.4)"></span><span>03</span></div>
<div style="display: flex; flex-wrap: wrap; gap: 12px">
<a href="${ctx}/signup" style="display: inline-flex; align-items: center; gap: 10px; min-height: 52px; padding: 0 28px; border-radius: 999px; background: #0B7A5F; color: #FFFFFF; text-decoration: none; font-weight: 600; font-size: 16px">무료로 시작하기
<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 12h14"></path><path d="M13 6l6 6-6 6"></path></svg></a>
<a href="#features" style="display: inline-flex; align-items: center; min-height: 52px; padding: 0 28px; border-radius: 999px; border: 1px solid rgba(255,255,255,0.5); color: #FFFFFF; text-decoration: none; font-weight: 500; font-size: 16px">서비스 둘러보기</a>
</div>
</div>
<a href="#features" style="position: relative; z-index: 1; align-self: center; margin-bottom: 28px; display: flex; flex-direction: column; align-items: center; gap: 4px; color: #D3DCD8; text-decoration: none; font-size: 12px; letter-spacing: 0.1em">SCROLL
<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M6 9l6 6 6-6"></path></svg></a>
</section>

<section id="features" aria-labelledby="feat-h" style="max-width: 1200px; margin: 0 auto; padding: 120px 24px 40px; display: flex; flex-wrap: wrap; gap: 48px 80px">
<div style="flex: 1 1 320px; display: flex; flex-direction: column; gap: 14px">
<span style="font-size: 14px; font-weight: 600; color: #0B7A5F">Service</span>
<h2 id="feat-h" style="margin: 0; font-size: 34px; line-height: 1.35; font-weight: 700; letter-spacing: -0.02em">기록은 간단하게,<br>코칭은 정확하게.</h2>
</div>
<div style="flex: 1 1 480px; display: flex; flex-direction: column">
<div style="display: flex; gap: 24px; align-items: baseline; padding: 24px 0; border-top: 1px solid #E3E8E5">
<span style="font-size: 14px; font-weight: 600; color: #6B7772; width: 28px">01</span>
<div style="display: flex; flex-direction: column; gap: 4px"><b style="font-size: 19px">인바디 결과, 사진 한 장이면 끝</b><span style="color: #4A5752">측정 화면을 캡처해 올리면 체중·골격근량·체지방률을 자동으로 읽어요.</span></div>
</div>
<div style="display: flex; gap: 24px; align-items: baseline; padding: 24px 0; border-top: 1px solid #E3E8E5">
<span style="font-size: 14px; font-weight: 600; color: #6B7772; width: 28px">02</span>
<div style="display: flex; flex-direction: column; gap: 4px"><b style="font-size: 19px">식단은 사진으로 기록</b><span style="color: #4A5752">한 장에 여러 음식이 있어도 음식별 칼로리와 단백질을 계산해요.</span></div>
</div>
<div style="display: flex; gap: 24px; align-items: baseline; padding: 24px 0; border-top: 1px solid #E3E8E5; border-bottom: 1px solid #E3E8E5">
<span style="font-size: 14px; font-weight: 600; color: #6B7772; width: 28px">03</span>
<div style="display: flex; flex-direction: column; gap: 4px"><b style="font-size: 19px">근거 있는 AI 코칭</b><span style="color: #4A5752">한국인 영양소 섭취기준을 근거로, 내 기록에 맞춘 식단과 운동을 추천해요.</span></div>
</div>
</div>
</section>

<section id="how" aria-labelledby="how-h" style="max-width: 1200px; margin: 0 auto; padding: 80px 24px 120px; display: flex; flex-direction: column; gap: 32px">
<div style="display: flex; flex-wrap: wrap; justify-content: space-between; align-items: flex-end; gap: 12px">
<div style="display: flex; flex-direction: column; gap: 10px">
<span style="font-size: 14px; font-weight: 600; color: #0B7A5F">How it works</span>
<h2 id="how-h" style="margin: 0; font-size: 34px; line-height: 1.35; font-weight: 700; letter-spacing: -0.02em">바디톡과 함께하는 하루</h2>
</div>
<a href="${ctx}/home" style="font-weight: 600; text-decoration: none">화면 미리 보기 →</a>
</div>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 20px">
<a href="${ctx}/home" style="display: flex; flex-direction: column; gap: 16px; text-decoration: none; color: #0E1A16">
<div style="aspect-ratio: 4 / 3; border-radius: 16px; background: #E6F4EF; display: flex; align-items: center; justify-content: center"><svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="#0B7A5F" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="16" rx="3"></rect><path d="M7 15l3-4 3 2 4-5"></path></svg></div>
<div style="display: flex; flex-direction: column; gap: 2px"><span style="font-size: 13px; color: #6B7772">아침</span><b style="font-size: 18px">체성분 기록하고 오늘 계획 받기</b></div>
</a>
<a href="${ctx}/home" style="display: flex; flex-direction: column; gap: 16px; text-decoration: none; color: #0E1A16">
<div style="aspect-ratio: 4 / 3; border-radius: 16px; background: #FDF3E1; display: flex; align-items: center; justify-content: center"><svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="#A15C07" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="13" r="7"></circle><path d="M12 9v4l2 2"></path><path d="M9 3h6"></path></svg></div>
<div style="display: flex; flex-direction: column; gap: 2px"><span style="font-size: 13px; color: #6B7772">점심 · 저녁</span><b style="font-size: 18px">식단 사진으로 영양 확인하기</b></div>
</a>
<a href="${ctx}/home" style="display: flex; flex-direction: column; gap: 16px; text-decoration: none; color: #0E1A16">
<div style="aspect-ratio: 4 / 3; border-radius: 16px; background: #EAF0FC; display: flex; align-items: center; justify-content: center"><svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="#2B59C3" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 5h16v11H8l-4 4z"></path><path d="M8 10h8"></path></svg></div>
<div style="display: flex; flex-direction: column; gap: 2px"><span style="font-size: 13px; color: #6B7772">언제든</span><b style="font-size: 18px">AI 코치에게 바로 물어보기</b></div>
</a>
<a href="${ctx}/home" style="display: flex; flex-direction: column; gap: 16px; text-decoration: none; color: #0E1A16">
<div style="aspect-ratio: 4 / 3; border-radius: 16px; background: #F2F4F3; display: flex; align-items: center; justify-content: center"><svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="#4A5752" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 20V10"></path><path d="M10 20V4"></path><path d="M16 20v-7"></path><path d="M22 20H2"></path></svg></div>
<div style="display: flex; flex-direction: column; gap: 2px"><span style="font-size: 13px; color: #6B7772">매주</span><b style="font-size: 18px">목표 리포트로 변화 확인하기</b></div>
</a>
</div>
</section>

<section id="plan" aria-labelledby="cta-h" style="background: #F5F7F6">
<div style="max-width: 1200px; margin: 0 auto; padding: 96px 24px; display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 24px">
<div style="display: flex; flex-direction: column; gap: 10px">
<h2 id="cta-h" style="margin: 0; font-size: 30px; line-height: 1.4; font-weight: 700; letter-spacing: -0.02em">오늘부터 기록을 시작해 보세요</h2>
<span style="color: #4A5752">기본 기록과 하루 5번 AI 코칭은 무료예요.</span>
</div>
<a href="${ctx}/signup" style="display: inline-flex; align-items: center; min-height: 52px; padding: 0 28px; border-radius: 999px; background: #0E1A16; color: #FFFFFF; text-decoration: none; font-weight: 600">무료로 시작하기</a>
</div>
</section>

<footer style="border-top: 1px solid #E3E8E5">
<div style="max-width: 1200px; margin: 0 auto; padding: 32px 24px; display: flex; flex-wrap: wrap; justify-content: space-between; gap: 12px; font-size: 13px; color: #6B7772">
<span>© 2026 Team 바디톡</span>
<span>바디톡은 생활습관 코칭 서비스이며, 의료적 진단·처방을 대신하지 않아요.</span>
</div>
</footer>

</div>
<script src="${ctx}/js/landing.js"></script>
</body>
</html>