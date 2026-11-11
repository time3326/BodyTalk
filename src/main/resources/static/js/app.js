// 바디톡 내부 화면 공통 동작 (화면 시연용)
(function () {
  // 토스트
  const toast = document.createElement('div');
  toast.className = 'toast'; toast.setAttribute('role', 'status');
  document.body.appendChild(toast);
  let tm;
  window.showToast = function (msg) {
    toast.textContent = msg; toast.classList.add('show');
    clearTimeout(tm); tm = setTimeout(() => toast.classList.remove('show'), 2600);
  };
  const q = new URLSearchParams(location.search).get('msg');
  if (q) setTimeout(() => showToast(q), 200);

  document.addEventListener('click', function (e) {
    const t = e.target.closest('[data-toast]');
    if (t) { e.preventDefault(); showToast(t.dataset.toast); }

    // 한 그룹 안에서 하나만 선택 (.seg, [data-single])
    const one = e.target.closest('.seg button, [data-single] > .pick, [data-single] > .chip');
    if (one) {
      [...one.parentElement.children].forEach(el => el.classList.toggle('on', el === one));
      if (one.dataset.show) {
        const grp = one.parentElement.dataset.single;
        document.querySelectorAll('[data-panel-of="' + grp + '"]').forEach(p => {
          p.hidden = p.dataset.panel !== one.dataset.show;
        });
      }
    }
    // 여러 개 선택 가능한 칩
    const multi = e.target.closest('[data-multi] > .chip');
    if (multi) multi.classList.toggle('on');

    // 지우기 버튼: 줄 삭제
    const rm = e.target.closest('[data-remove]');
    if (rm) { const row = rm.closest(rm.dataset.remove); if (row) row.remove(); }

    // 숫자 증감
    const st = e.target.closest('.stepper button');
    if (st) {
      const box = st.parentElement, span = box.querySelector('span');
      // 범위·단위는 칸마다 data-min/data-max/data-unit (없으면 0~7회: 생활 패턴 운동 횟수)
      const min = box.dataset.min ? +box.dataset.min : 0, max = box.dataset.max ? +box.dataset.max : 7;
      const unit = box.dataset.unit || '회';
      const n = Math.max(min, Math.min(max, parseInt(span.textContent) + (st.dataset.d === '+' ? 1 : -1)));
      span.textContent = n + unit;
      if (box.dataset.max) {   // 끝에 닿으면 버튼을 흐리게
        box.querySelector('[data-d="-"]').disabled = n <= min;
        box.querySelector('[data-d="+"]').disabled = n >= max;
      }
    }
  });

  // 글자 수 세기
  document.querySelectorAll('textarea[data-count]').forEach(ta => {
    const out = document.getElementById(ta.dataset.count);
    const up = () => out.textContent = ta.value.length.toLocaleString() + ' / 2,000자';
    ta.addEventListener('input', up); up();
  });
})();

// 표의 줄 전체를 링크처럼
document.addEventListener('click', function (e) {
  const tr = e.target.closest('tr[data-href]');
  if (tr) location.href = tr.dataset.href;
});

// 선택 그룹에 data-name이 있으면, 고른 값을 같은 이름의 hidden input에 넣어 폼으로 보낸다.
// 값은 버튼의 data-v, 없으면 글자.
document.addEventListener('click', function (e) {
  const btn = e.target.closest('[data-name] > button');
  if (!btn) return;
  const grp = btn.parentElement, form = grp.closest('form');
  if (!form) return;
  let inp = form.querySelector('input[type=hidden][name="' + grp.dataset.name + '"]');
  if (!inp) { inp = document.createElement('input'); inp.type = 'hidden'; inp.name = grp.dataset.name; form.appendChild(inp); }
  inp.value = btn.dataset.v || btn.textContent.trim();
});
// 숫자 증감 값도 hidden input으로
document.addEventListener('click', function (e) {
  const st = e.target.closest('.stepper[data-name] button');
  if (!st) return;
  const box = st.parentElement, form = box.closest('form');
  setTimeout(() => {
    let inp = form.querySelector('input[name="' + box.dataset.name + '"]');
    if (!inp) { inp = document.createElement('input'); inp.type = 'hidden'; inp.name = box.dataset.name; form.appendChild(inp); }
    inp.value = parseInt(box.querySelector('span').textContent);
  });
});
