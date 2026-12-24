// 오른쪽 아래 챗봇 창 ("노트쌤").
// 서버의 POST /api/chat 에 질문을 보내고, 받은 답과 추천 노트를 말풍선으로 보여준다.
// 이 파일 하나만 불러오면 버튼과 창이 알아서 만들어진다.
(function () {
  const API = window.API_BASE;
  const NAME = '노트쌤'; // 챗봇 이름

  // 로봇 얼굴 아이콘 (흰색 그림, 눈과 화면 안쪽은 버튼의 초록색이 비친다)
  const ROBOT_ICON = `<svg viewBox="150 135 312 283" fill="#fff">
    <circle cx="306" cy="161" r="16.5"/>
    <path d="M302 174h8l4 24h-16z"/>
    <path d="M270 208c8-9 20-13 36-13s28 4 36 13z"/>
    <path d="M190 264c-20 0-29 14-29 42s9 41 29 41zM422 264c20 0 29 14 29 42s-9 41-29 41z"/>
    <path fill-rule="evenodd" d="M306 205c91 0 126 26 126 101s-35 102-126 102-126-27-126-102 35-101 126-101zM306 235c-76 0-97 17-97 71s21 71 97 71 97-17 97-71-21-71-97-71z"/>
    <rect x="251" y="287" width="25" height="38" rx="12.5"/>
    <rect x="336" y="287" width="25" height="38" rx="12.5"/>
  </svg>`;

  // ── 1) 화면 뼈대 만들기 ─────────────────────────────
  const button = el('button', { id: 'chat-toggle', type: 'button', title: NAME, 'aria-label': '챗봇 열기' },
    el('span', { className: 'chat-toggle-icon', 'aria-hidden': 'true', innerHTML: ROBOT_ICON }));
  // 버튼 옆 말풍선. 챗봇이 있다는 걸 알려주고, 창을 한 번 열면 사라진다
  const invite = el('button', { id: 'chat-invite', type: 'button' }, '궁금한 걸 물어봐, 내가 알려줄게!');
  const messages = el('div', { id: 'chat-messages', 'aria-live': 'polite' });
  const input = el('input', { id: 'chat-input', type: 'text', maxLength: 200, placeholder: '궁금한 개념을 입력하세요', autocomplete: 'off' });
  const sendButton = el('button', { id: 'chat-send', type: 'submit' }, '보내기');
  const closeButton = el('button', { id: 'chat-close', type: 'button', 'aria-label': '챗봇 닫기' }, '×');
  const form = el('form', { id: 'chat-form' }, input, sendButton);
  const panel = el(
    'section',
    { id: 'chat-panel', hidden: true, 'aria-label': NAME },
    el('header', {}, el('strong', {}, NAME), closeButton),
    messages,
    form
  );
  document.body.append(invite, button, panel);

  // ── 2) 열기 / 닫기 ──────────────────────────────────
  let started = false;

  function openPanel() {
    panel.hidden = false;
    invite.hidden = true;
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
  invite.onclick = openPanel;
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
    const row = addBotBubble('안녕하세요, ' + NAME + '이에요! 이 블로그의 노트에서 답을 찾아 알려드려요. 궁금한 개념을 입력해 보세요.');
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
