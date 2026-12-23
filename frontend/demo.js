// 데모 모드: 서버 없이 frontend/data/notes.json 만으로 화면과 챗봇을 돌린다. (GitHub Pages 용)
// 서버(API)가 하는 일 중 "읽기"만 흉내 낸다. 하트는 index.html 에서 브라우저에 저장하고, 관리자 기능은 데모에 없다.
(function () {
  let dataPromise = null;
  function load() {
    if (!dataPromise) dataPromise = fetch('data/notes.json').then((r) => r.json());
    return dataPromise;
  }

  // 글 목록에 보여줄 요약 모양 (본문은 뺀다)
  const summary = (p) => ({ id: p.id, title: p.title, category: p.category, writtenOn: p.writtenOn, published: true });
  const newestFirst = (a, b) => b.writtenOn.localeCompare(a.writtenOn) || b.id - a.id;

  // API 주소를 흉내 낸다: /api/categories, /api/posts?..., /api/posts/숫자
  window.demoApi = async function (path) {
    const { categories, posts } = await load();
    const url = new URL(path, 'http://demo');
    if (url.pathname === '/api/categories') return categories;

    const detail = url.pathname.match(/^\/api\/posts\/(\d+)$/);
    if (detail) {
      const post = posts.find((p) => p.id === Number(detail[1]));
      if (!post) throw new Error(404);
      return Object.assign({ published: true }, post);
    }

    if (url.pathname === '/api/posts') {
      const categoryName = (categories.find((c) => c.id === Number(url.searchParams.get('categoryId'))) || {}).name;
      const list = posts.filter((p) => !url.searchParams.has('categoryId') || p.category === categoryName).sort(newestFirst);
      const size = Number(url.searchParams.get('size')) || 10;
      const page = Number(url.searchParams.get('page')) || 0;
      return {
        content: list.slice(page * size, (page + 1) * size).map(summary),
        page, size,
        totalElements: list.length,
        totalPages: Math.ceil(list.length / size),
      };
    }
    throw new Error(404);
  };

  // ── 챗봇: 서버의 규칙 검색(KeywordExtractor + NoteSearcher)과 같은 방식 ──
  const STOP_WORDS = new Set(['뭐', '뭐야', '뭐지', '뭐예요', '뭐에요', '뭔가요', '뭐가', '무엇', '무엇인가요', '무슨', '어떤', '어떻게', '왜',
    '알려줘', '알려줘요', '알려주세요', '알려', '설명', '설명해', '설명해줘', '설명해주세요', '보여줘', '보여주세요', '찾아줘', '찾아주세요',
    '정리', '정리해줘', '노트', '글', '관련', '대해', '대해서', '대한', '좀', '해줘', '해주세요', '있어', '있나요', '있어요', '차이', '차이점',
    '그리고', '그럼', '혹시', '궁금해', '궁금해요', '질문', '내용', 'what', 'is', 'are', 'the', 'how', 'to', 'explain', 'about', 'tell',
    'me', 'show', 'and', 'of', 'in', 'a', 'an']);
  // 긴 조사부터 확인해야 "이랑"이 "랑"보다 먼저 떼어진다
  const PARTICLES = ['이에요', '에서는', '이라는', '이라고', '인가요', '에서', '으로', '한테', '까지', '부터', '이란', '이랑', '이야', '이고', '이며',
    '에는', '에요', '예요', '라는', '인가', '란', '랑', '과', '와', '은', '는', '이', '가', '을', '를', '의', '도', '만', '에', '로', '야', '요']
    .sort((a, b) => b.length - a.length);

  function extractKeywords(message) {
    const keywords = [];
    for (const match of message.toLowerCase().matchAll(/[가-힣]+|[a-z0-9+#.]+/g)) {
      let word = match[0].replace(/^\.+|\.+$/g, '');
      const isKorean = /^[가-힣]/.test(word);
      if (isKorean && !STOP_WORDS.has(word)) {
        const particle = PARTICLES.find((p) => word.endsWith(p) && word.length - p.length >= 2);
        if (particle) word = word.slice(0, -particle.length);
      }
      if (word.length >= 2 && !STOP_WORDS.has(word) && !keywords.includes(word)) keywords.push(word);
    }
    return keywords;
  }

  // 점수: 제목 +10, 태그 +6, 카테고리 +4, 본문은 나온 횟수(최대 5)
  function score(post, keywords) {
    const title = post.title.toLowerCase();
    const category = post.category.toLowerCase();
    const content = post.content.toLowerCase();
    let total = 0;
    for (const k of keywords) {
      if (title.includes(k)) total += 10;
      if (post.tags.some((t) => t.toLowerCase().includes(k))) total += 6;
      if (category.includes(k)) total += 4;
      total += Math.min(content.split(k).length - 1, 5);
    }
    return total;
  }

  // 본문에서 검색 단어가 처음 나오는 곳 근처를 잘라 미리보기로 쓴다
  function snippet(post, keywords) {
    const text = post.content
      .replace(/\{%.*?%\}/g, ' ').replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
      .replace(/-{3,}/g, ' ').replace(/[`#*>|_]+/g, ' ').replace(/\s+/g, ' ').trim();
    const lower = text.toLowerCase();
    const found = keywords.map((k) => lower.indexOf(k)).filter((i) => i >= 0).sort((a, b) => a - b)[0];
    const start = found === undefined ? 0 : Math.max(0, found - 30);
    const end = Math.min(text.length, start + 100);
    return (start > 0 ? '…' : '') + text.slice(start, end).trim() + (end < text.length ? '…' : '');
  }

  window.demoChat = async function (message) {
    const { categories, posts } = await load();
    const text = message.trim().toLowerCase();
    const help = '이런 주제의 노트가 있어요: ' + categories.slice(0, 8).map((c) => c.name).join(', ') + '\n궁금한 단어를 입력하면 관련 노트를 찾아드려요.';
    if (['고마워', '고맙', '감사', '땡큐', 'thanks'].some((w) => text.includes(w))) return { reply: '도움이 됐다니 다행이에요! 또 궁금한 게 있으면 물어보세요.', results: [] };
    if (['도움말', '사용법', '뭐 할 수', '무엇을 할 수', '뭘 할 수', 'help', '카테고리', '주제', '목록'].some((w) => text.includes(w))) return { reply: help, results: [] };
    const letters = text.replace(/[^a-z0-9가-힣ㄱ-ㅎ]/g, '');
    if (['hi', 'hello', 'hey'].includes(letters) || (letters.length <= 10 && ['안녕', '반가', 'ㅎㅇ', '하이', '헬로'].some((w) => letters.startsWith(w)))) {
      return { reply: '안녕하세요! 저는 이 블로그의 노트에서 답을 찾아주는 도우미예요. 궁금한 개념을 입력해 보세요. 예: 해시가 뭐야? / JWT 알려줘', results: [] };
    }
    const keywords = extractKeywords(message);
    if (keywords.length === 0) return { reply: '검색할 단어를 찾지 못했어요. 궁금한 개념을 단어로 적어 주세요. 예: 세션, 해시, 소켓', results: [] };
    const hits = posts.map((p) => ({ post: p, score: score(p, keywords) })).filter((h) => h.score > 0)
      .sort((a, b) => b.score - a.score || b.post.writtenOn.localeCompare(a.post.writtenOn)).slice(0, 5);
    if (hits.length === 0) return { reply: "'" + keywords.join(', ') + "' 와 관련된 노트를 찾지 못했어요.\n" + help, results: [] };
    return {
      reply: "'" + keywords.join(', ') + "' 와 관련된 노트를 " + hits.length + '개 찾았어요. 관련 있는 순서예요. (데모에서는 AI 설명 없이 노트만 찾아줘요)',
      results: hits.map((h) => ({ id: h.post.id, title: h.post.title, category: h.post.category, snippet: snippet(h.post, keywords) })),
    };
  };
})();
