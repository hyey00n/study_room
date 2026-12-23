// 오른쪽 아래 챗봇 창 ("내 노트 도우미").
// 서버의 POST /api/chat 에 질문을 보내고, 받은 답과 추천 노트를 말풍선으로 보여준다.
// 이 파일 하나만 불러오면 버튼과 창이 알아서 만들어진다.
(function () {
  const API = window.API_BASE;

  // ── 1) 화면 뼈대 만들기 ─────────────────────────────
  const button = el('button', { id: 'chat-toggle', type: 'button', title: '내 노트 도우미', 'aria-label': '챗봇 열기' },
    el('span', { className: 'chat-toggle-icon', 'aria-hidden': 'true' }, '🐥'));
  const messages = el('div', { id: 'chat-messages', 'aria-live': 'polite' });
  const input = el('input', { id: 'chat-input', type: 'text', maxLength: 200, placeholder: '궁금한 개념을 입력하세요', autocomplete: 'off' });
  const sendButton = el('button', { id: 'chat-send', type: 'submit' }, '보내기');
  const closeButton = el('button', { id: 'chat-close', type: 'button', 'aria-label': '챗봇 닫기' }, '×');
  const form = el('form', { id: 'chat-form' }, input, sendButton);
  const panel = el(
    'section',
    { id: 'chat-panel', hidden: true, 'aria-label': '내 노트 도우미' },
    el('header', {}, el('strong', {}, '내 노트 도우미'), closeButton),
    messages,
    form
  );
  document.body.append(button, panel);

  // ── 2) 열기 / 닫기 ──────────────────────────────────
  let started = false;

  function openPanel() {
    panel.hidden = false;
    button.classList.add('open');
    if (!started) {
      started = true;
      showWelcome();
    }
    input.focus();
  }

  function closePanel() {
    panel.hidden = true;
    button.classList.remove('open');
  }

  button.onclick = () => (panel.hidden ? openPanel() : closePanel());
  closeButton.onclick = closePanel;
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && !panel.hidden) closePanel();
  });

  // ── 3) 질문 보내기 ──────────────────────────────────
  let waiting = false; // 답을 기다리는 동안 중복 전송 방지

  form.addEventListener('submit', (e) => {
    e.preventDefault();
    // 한글 입력 중(글자 조합 중)에 누른 Enter 는 무시한다
    if (e.isComposing) return;
    ask(input.value);
  });

  async function ask(text) {
    text = text.trim();
    if (!text || waiting) return;
    input.value = '';
    addUserBubble(text);
    waiting = true;
    const typing = addBotBubble('…');
    try {
      let data;
      if (window.DEMO_MODE) {
        data = await window.demoChat(text);
      } else {
        const res = await fetch(API + '/api/chat', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ message: text }),
        });
        if (!res.ok) throw new Error(res.status);
        data = await res.json();
      }
      typing.remove();
      addBotBubble(data.reply, data.results);
    } catch (err) {
      typing.remove();
      addBotBubble('서버에 연결하지 못했어요. 서버가 켜져 있는지 확인해 주세요.');
    } finally {
      waiting = false;
      input.focus();
    }
  }

  // ── 4) 말풍선 그리기 ────────────────────────────────
  function addUserBubble(text) {
    messages.append(el('div', { className: 'chat-row user' }, el('div', { className: 'chat-bubble' }, text)));
    scrollDown();
  }

  // results(추천 노트)가 있으면 말풍선 아래에 링크 카드로 보여준다.
  function addBotBubble(text, results) {
    const bubble = el('div', { className: 'chat-bubble' }, text);
    for (const r of results || []) {
      bubble.append(
        el(
          'a',
          { className: 'chat-result', href: '#/post/' + r.id },
          el('span', { className: 'chat-result-cat' }, r.category),
          el('span', { className: 'chat-result-title' }, r.title),
          el('span', { className: 'chat-result-snippet' }, r.snippet)
        )
      );
    }
    const row = el('div', { className: 'chat-row bot' }, bubble);
    messages.append(row);
    scrollDown();
    return row;
  }

  // 처음 열었을 때: 인사 + 눌러서 바로 물어볼 수 있는 버튼들
  async function showWelcome() {
    const row = addBotBubble('안녕하세요! 내 노트에서 답을 찾아드려요. 궁금한 개념을 입력해 보세요.');
    const chips = el('div', { className: 'chat-chips' });
    chips.append(chip('도움말'));
    try {
      const categories = window.DEMO_MODE
        ? await window.demoApi('/api/categories')
        : await (await fetch(API + '/api/categories')).json();
      for (const c of categories.slice(0, 4)) chips.append(chip(c.name));
    } catch (err) {
      // 카테고리를 못 불러와도 챗봇은 쓸 수 있다
    }
    row.append(chips);
    scrollDown();
  }

  function chip(label) {
    return el('button', { type: 'button', className: 'chat-chip', onclick: () => ask(label) }, label);
  }

  function scrollDown() {
    messages.scrollTop = messages.scrollHeight;
  }

  // ── 도우미: 요소 만들기 (el('태그', {속성}, 자식...)) ──
  function el(tag, props, ...children) {
    const node = document.createElement(tag);
    for (const [key, value] of Object.entries(props || {})) {
      if (key.startsWith('aria-') || key === 'title') node.setAttribute(key, value);
      else node[key] = value;
    }
    node.append(...children);
    return node;
  }
})();
