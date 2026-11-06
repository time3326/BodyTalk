const slides=[
{eyebrow:'AI HEALTH COACHING',l1:'매일의 체성분 기록이',bold:'나만의 코칭',rest:'이 됩니다',body:'인바디 결과 화면과 식단 사진만 올리면, AI 코치가 근육은 지키고 체지방은 줄이는 하루 계획을 알려드려요.'},
{eyebrow:'MUSCLE FIRST',l1:'감량 중에도',bold:'근육은 지키고',rest:'',body:'골격근량 변화를 2주 평균으로 지켜보고, 줄어들 기미가 보이면 코치가 먼저 알려드려요.'},
{eyebrow:'MEAL SNAP',l1:'식단 사진 한 장으로',bold:'영양 분석',rest:' 끝',body:'한 장에 여러 음식이 있어도 음식별 칼로리와 단백질을 계산하고, 부족한 영양을 채울 메뉴를 추천해요.'}];
const imgs=document.querySelectorAll('.slide-img'),dots=document.querySelectorAll('.dot');
let idx=0,timer;
function show(i){idx=i;imgs.forEach((el,k)=>el.classList.toggle('on',k===i));dots.forEach((el,k)=>el.classList.toggle('on',k===i));
const s=slides[i];['eyebrow','l1','bold','rest','body'].forEach(k=>document.getElementById('s-'+k).textContent=s[k]);document.getElementById('s-num').textContent='0'+(i+1);}
dots.forEach((d,k)=>d.addEventListener('click',()=>{clearInterval(timer);show(k);}));
timer=setInterval(()=>show((idx+1)%3),5000);
