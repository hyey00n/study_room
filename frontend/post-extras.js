// 글 화면에 붙는 부가 기능 두 가지. (이전 블로그에 있던 기능을 그대로 옮겼어요)
//   1) addGlossaryTips  : 글 속 용어에 마우스를 올리면 뜻풀이 말풍선이 나와요
//   2) setupSolutions   : "내 풀이" 칸을 "일단 돌아감 / 돌려보셈" 탭과 코드 실행기로 바꿔요
// 글 본문(.post-body)을 그린 다음에 두 함수를 차례로 불러 주세요.
window.PostExtras = (function () {
  // ─────────────────────────────────────────────────────
  // 1) 용어 툴팁
  // ─────────────────────────────────────────────────────
  // glossary: { "JWT": "뜻풀이", ... }  글 하나에서 같은 용어는 처음 한 번만 표시해요.
  function addGlossaryTips(body, glossary) {
    // 긴 용어부터 찾아야 "refresh token"이 "token"보다 먼저 잡혀요.
    const terms = Object.keys(glossary).sort((a, b) => b.length - a.length);
    if (!terms.length) return;

    const escaped = terms.map((t) => t.replace(/[^A-Za-z0-9가-힣\s]/g, (c) => '\\' + c));
    const pattern = new RegExp('(?<![A-Za-z0-9_])(' + escaped.join('|') + ')(?![A-Za-z0-9_])', 'g');

    // 본문의 글자(텍스트 노드)를 전부 모은다
    const textNodes = [];
    const walker = document.createTreeWalker(body, NodeFilter.SHOW_TEXT);
    while (walker.nextNode()) textNodes.push(walker.currentNode);

    const alreadyShown = {};
    for (const node of textNodes) {
      // 코드, 링크, 제목 안의 글자는 건드리지 않는다
      if (node.parentNode.closest('pre,code,a,h1,h2,h3,h4,.tip,svg')) continue;

      const text = node.nodeValue;
      const pieces = document.createDocumentFragment();
      let lastEnd = 0;
      let found = false;
      let match;
      pattern.lastIndex = 0;
      while ((match = pattern.exec(text))) {
        const term = match[1];
        if (alreadyShown[term]) continue;
        alreadyShown[term] = true;
        found = true;

        pieces.append(text.slice(lastEnd, match.index));
        const tip = document.createElement('span');
        tip.className = 'tip';
        tip.tabIndex = 0;
        tip.setAttribute('data-tip', glossary[term]);
        tip.textContent = term;
        pieces.append(tip);
        lastEnd = match.index + term.length;
      }
      if (found) {
        pieces.append(text.slice(lastEnd));
        node.parentNode.replaceChild(pieces, node);
      }
    }
  }

  // ─────────────────────────────────────────────────────
  // 2) "내 풀이" 탭 + 코드 실행기
  // ─────────────────────────────────────────────────────

  // 코드를 브라우저 안에서 안전하게 돌리기 위한 "일꾼(Worker)" 프로그램 (문자열로 들고 있다가 실행해요)
  // - 파이썬은 Pyodide(브라우저용 파이썬)로, 자바스크립트는 일꾼 안에서 eval 로 돌려요.
  const PYTHON_WORKER = [
    'importScripts("https://cdn.jsdelivr.net/pyodide/v0.26.4/full/pyodide.js");',
    'var py=null,cur=0;',
    'loadPyodide().then(function(p){py=p;p.setStdout({batched:function(s){postMessage({t:"log",id:cur,s:s});}});p.setStderr({batched:function(s){postMessage({t:"err",id:cur,s:s});}});postMessage({t:"ready"});}).catch(function(x){postMessage({t:"fail",s:String(x)});});',
    'onmessage=async function(e){var m=e.data;cur=m.id;try{await py.loadPackagesFromImports(m.code);var g=py.globals.get("dict")();await py.runPythonAsync(m.code,{globals:g});g.destroy();}catch(x){postMessage({t:"err",id:m.id,s:String(x.message||x)});}postMessage({t:"done",id:m.id});};',
  ].join('\n');

  const JS_WORKER = [
    'function f(v){if(typeof v==="string")return v;if(v===undefined)return "undefined";if(typeof v==="function")return "[함수]";if(typeof v==="number"||typeof v==="boolean")return String(v);try{var s=JSON.stringify(v);return s===undefined?String(v):s;}catch(e){return String(v);}}',
    'function log(){postMessage({t:"log",s:[].map.call(arguments,f).join(" ")});}',
    'console.log=console.info=log;',
    'console.warn=console.error=function(){postMessage({t:"err",s:[].map.call(arguments,f).join(" ")});};',
    'console.table=function(v){log(v);};',
    'self.alert=function(m){log("[alert] "+m);};',
    'onmessage=function(e){try{(0,eval)(e.data);}catch(x){postMessage({t:"err",s:x.name+": "+x.message});}postMessage({t:"done"});};',
  ].join('\n');

  function makeWorker(source) {
    const url = URL.createObjectURL(new Blob([source], { type: 'text/javascript' }));
    const worker = new Worker(url);
    URL.revokeObjectURL(url);
    return worker;
  }

  // 파이썬 일꾼은 불러오는 데 몇 초 걸려서, 한 번 만들면 계속 재사용해요.
  const python = { worker: null, ready: false, waiting: null, lastId: 0, current: 0, callbacks: {} };

  function sendToPython(job) {
    python.current = job.id;
    const callback = python.callbacks[job.id];
    if (callback) callback({ t: 'start' });
    python.worker.postMessage(job);
  }

  function runPython(code, callback) {
    if (!python.worker) {
      python.ready = false;
      python.worker = makeWorker(PYTHON_WORKER);
      python.worker.onmessage = (e) => {
        const msg = e.data;
        if (msg.t === 'ready') {
          python.ready = true;
          if (python.waiting) {
            const job = python.waiting;
            python.waiting = null;
            sendToPython(job);
          }
          return;
        }
        if (msg.t === 'fail') {
          for (const id in python.callbacks) python.callbacks[id]({ t: 'err', s: '파이썬을 불러오지 못했어요: ' + msg.s });
          return;
        }
        const cb = python.callbacks[msg.id];
        if (cb) cb(msg);
      };
      python.worker.onerror = (e) => {
        const cb = python.callbacks[python.current];
        if (cb) cb({ t: 'err', s: e.message || '실행 오류' });
      };
    }
    python.lastId++;
    const job = { id: python.lastId, code: code };
    python.callbacks[job.id] = callback;
    if (python.ready) sendToPython(job);
    else python.waiting = job;
  }

  function stopPython() {
    if (python.worker) python.worker.terminate();
    python.worker = null;
    python.ready = false;
    python.waiting = null;
  }

  // 코드 입력칸 + 실행 버튼 + 결과칸 한 세트를 만든다.
  //   options.editable : true 면 방문자가 직접 쓰는 칸(내용을 브라우저에 자동 저장), false 면 읽기 전용
  function makeRunner(options) {
    const canRun = options.runnable && (options.editable || options.code !== '');
    const box = document.createElement('div');
    box.className = 'runner';
    box.innerHTML =
      '<textarea class="runner-code" spellcheck="false"' + (options.editable ? '' : ' readonly') + '></textarea>' +
      '<div class="runner-bar">' +
      (canRun ? '<button type="button" class="run">▶ 실행</button><span class="hint">Ctrl + Enter</span>' : '') +
      '<span class="save-state">' + (options.editable ? '자동 저장' : '') + '</span></div>' +
      (canRun ? '<pre class="runner-out"></pre>' : '');

    const textarea = box.querySelector('.runner-code');
    const output = box.querySelector('.runner-out');
    const saveState = box.querySelector('.save-state');

    // 저장된 내용 불러오기 (방문자 칸만)
    let savedCode = null;
    let savedOutput = null;
    if (options.editable) {
      try {
        savedCode = localStorage.getItem(options.key);
        savedOutput = localStorage.getItem(options.outKey);
      } catch (e) {}
      try {
        if (navigator.storage && navigator.storage.persist) navigator.storage.persist();
      } catch (e) {}
    }
    textarea.placeholder = options.placeholder || '';
    textarea.value = options.editable ? (savedCode !== null ? savedCode : '') : options.code;

    function fitHeight() {
      textarea.rows = Math.max(options.editable ? 6 : 3, textarea.value.split('\n').length + 1);
    }
    fitHeight();

    // ── 자동 저장 ──
    let saveTimer = null;
    function saveNow() {
      clearTimeout(saveTimer);
      saveTimer = null;
      try {
        localStorage.setItem(options.key, textarea.value);
        const now = new Date();
        const pad = (n) => (n < 10 ? '0' : '') + n;
        saveState.textContent = '저장됨 ' + pad(now.getHours()) + ':' + pad(now.getMinutes());
        saveState.className = 'save-state ok';
      } catch (e) {
        saveState.textContent = '저장 실패 — 브라우저 저장소를 확인하세요';
        saveState.className = 'save-state bad';
      }
    }
    if (options.editable && savedCode !== null) {
      saveState.textContent = '저장된 내용을 불러왔어요';
      saveState.className = 'save-state ok';
    }

    // ── 결과칸 ──
    function saveOutput() {
      if (!options.editable || !output) return;
      try {
        localStorage.setItem(options.outKey, JSON.stringify([].map.call(output.children, (d) => [d.className, d.textContent])));
      } catch (e) {}
    }
    function addLine(text, className) {
      const line = document.createElement('div');
      if (className) line.className = className;
      line.textContent = text;
      output.appendChild(line);
      saveOutput();
    }
    function showText(text) {
      output.textContent = '';
      if (!text) {
        output.textContent = '결과가 여기에 나와요';
        return;
      }
      for (const row of text.split('\n')) {
        const line = document.createElement('div');
        line.textContent = row;
        output.appendChild(line);
      }
    }
    if (output) {
      let restored = false;
      if (options.editable && savedOutput) {
        try {
          const rows = JSON.parse(savedOutput);
          for (const [className, text] of rows) {
            const line = document.createElement('div');
            if (className) line.className = className;
            line.textContent = text;
            output.appendChild(line);
          }
          restored = rows.length > 0;
        } catch (e) {}
      }
      if (!restored) {
        if (options.editable) output.textContent = '결과가 여기에 나와요';
        else showText(options.expectedOutput);
      }
    }

    // ── 실행 ──
    let jsWorker = null;
    let timeoutTimer = null;
    let killTimer = null;

    function runJavaScript() {
      if (jsWorker) jsWorker.terminate();
      clearTimeout(timeoutTimer);
      clearTimeout(killTimer);
      output.textContent = '';
      const worker = makeWorker(JS_WORKER);
      jsWorker = worker;
      worker.onmessage = (e) => {
        const msg = e.data;
        if (msg.t === 'done') {
          clearTimeout(timeoutTimer);
          if (!output.childNodes.length) addLine('(출력 없음)', 'muted');
          killTimer = setTimeout(() => worker.terminate(), 1000);
          return;
        }
        addLine(msg.s, msg.t === 'err' ? 'err' : '');
      };
      worker.onerror = (e) => addLine(e.message || '실행 오류', 'err');
      timeoutTimer = setTimeout(() => {
        worker.terminate();
        addLine('시간 초과 (3초) — 무한 반복이 아닌지 확인해 보세요', 'err');
      }, 3000);
      worker.postMessage(textarea.value);
    }

    function runPythonCode() {
      clearTimeout(timeoutTimer);
      output.textContent = '';
      let printedSomething = false;
      let missingLibrary = false;
      if (!python.ready) addLine('파이썬을 불러오는 중이에요 (처음 한 번만 몇 초 걸려요)...', 'muted');

      // 'start' 가 바로 올 수 있으므로, 이 타이머는 실행을 요청하기 전에 걸어야 해요.
      timeoutTimer = setTimeout(() => {
        stopPython();
        addLine('파이썬을 불러오지 못했어요. 새로고침 후 다시 시도해 보세요', 'err');
      }, 60000);

      runPython(textarea.value, (msg) => {
        if (msg.t === 'start') {
          output.textContent = '';
          clearTimeout(timeoutTimer);
          timeoutTimer = setTimeout(() => {
            stopPython();
            addLine('시간 초과 (10초) — 무한 반복이 아닌지 확인해 보세요', 'err');
          }, 10000);
          return;
        }
        if (msg.t === 'done') {
          clearTimeout(timeoutTimer);
          if (missingLibrary) {
            addLine('이 라이브러리는 브라우저 파이썬에 없어요. 내 컴퓨터에서 실행해 보세요. (API 키가 필요한 문제도 여기서는 실행되지 않아요)', 'muted');
          } else if (!printedSomething) {
            addLine('(출력 없음)', 'muted');
          }
          return;
        }
        let text = msg.s || '';
        if (msg.t === 'err') {
          const at = text.indexOf('File "<exec>"');
          if (at > -1) text = 'Traceback (most recent call last):\n  ' + text.slice(at);
          if (/No module named|ModuleNotFoundError/.test(text)) missingLibrary = true;
        }
        printedSomething = true;
        addLine(text, msg.t === 'err' ? 'err' : '');
      });
    }

    function run() {
      if (options.isPython) runPythonCode();
      else runJavaScript();
    }
    const runButton = box.querySelector('.run');
    if (runButton) runButton.onclick = run;

    if (options.editable) {
      textarea.addEventListener('input', () => {
        fitHeight();
        saveState.textContent = '저장 중...';
        saveState.className = 'save-state';
        clearTimeout(saveTimer);
        saveTimer = setTimeout(saveNow, 300);
      });
      textarea.addEventListener('blur', () => { if (saveTimer) saveNow(); });
      window.addEventListener('pagehide', () => { if (saveTimer) saveNow(); });
      document.addEventListener('visibilitychange', () => { if (document.hidden && saveTimer) saveNow(); });
    }

    textarea.addEventListener('keydown', (e) => {
      // Ctrl(또는 Cmd) + Enter 로 실행
      if (canRun && (e.ctrlKey || e.metaKey) && e.key === 'Enter') {
        e.preventDefault();
        run();
        return;
      }
      // Tab 키는 칸 이동 대신 공백 4칸
      if (options.editable && e.key === 'Tab') {
        e.preventDefault();
        const at = textarea.selectionStart;
        textarea.value = textarea.value.slice(0, at) + '    ' + textarea.value.slice(textarea.selectionEnd);
        textarea.selectionStart = textarea.selectionEnd = at + 4;
        textarea.dispatchEvent(new Event('input'));
      }
    });
    return box;
  }

  // 코드 블록(<pre>)의 언어 이름. 예: language-python → "python"
  function languageOf(pre) {
    const code = pre.querySelector('code');
    const match = ((code && code.className) || pre.className || '').match(/language-([\w-]+)/);
    return match ? match[1] : 'text';
  }

  // 브라우저만으로 코드가 돌아가는 카테고리.
  // 나머지(웹 API, AI, 소켓 등)는 서버·API 키·설치한 라이브러리가 있어야 해서 코드만 보여준다.
  const RUNNABLE_CATEGORIES = ['파이썬', '파이썬 객체지향', '자바스크립트'];

  // 방문자가 "돌려보셈" 칸에 써 둔 글이 있는지
  function hasDraft(key) {
    try {
      return Boolean((localStorage.getItem(key) || '').trim());
    } catch (e) {
      return false;
    }
  }

  function pendingNote(text) {
    const note = document.createElement('p');
    note.className = 'pending';
    note.textContent = text;
    return note;
  }

  // 글 본문에서 "내 풀이" 제목을 찾아 탭 화면으로 바꾼다. 실행할 수 없는 코드는 탭 없이 코드와 결과만 둔다.
  //   keyBase  : 브라우저 저장소에 방문자의 코드를 저장할 때 쓰는 글 구분 이름 (예: "post12")
  //   category : 글의 카테고리 이름. 실행할 수 있는 글인지 정할 때 쓴다
  function setupSolutions(body, keyBase, category) {
    const headings = [...body.querySelectorAll('h2,h3')].filter((h) => h.textContent.trim() === '내 풀이');

    headings.forEach((heading, index) => {
      const codeBlock = heading.nextElementSibling;
      if (!codeBlock || codeBlock.tagName !== 'PRE') return;

      const language = languageOf(codeBlock);
      const isPython = language === 'python' || language === 'py';
      const runnable = RUNNABLE_CATEGORIES.includes(category) && (isPython || language === 'javascript' || language === 'js');
      const suffix = index ? '#' + index : '';
      // 실행이 안 돼도 예전에 써 둔 글이 있으면 다시 볼 수 있게 탭을 남긴다
      const showTabs = runnable || hasDraft('run:' + keyBase + suffix);
      const code = (codeBlock.textContent || '').replace(/\s+$/, '');
      // "# 여기에 직접 먼저 풀어보기" 처럼 아직 풀지 않은 빈 칸인지
      const notSolvedYet = /^(#|\/\/)\s*여기에/.test(code);

      // 코드 블록 바로 뒤에 실행 결과 블록이 있으면 "예상 결과"로 쓰고 본문에서는 뺀다
      let expectedOutput = null;
      const maybeResult = codeBlock.nextElementSibling;
      if (maybeResult && maybeResult.tagName === 'PRE' && showTabs) {
        expectedOutput = (maybeResult.textContent || '').replace(/\s+$/, '');
        maybeResult.remove();
      }

      // 그 뒤의 "답안" 부분은 화면에서 숨긴다 (먼저 직접 풀어보라는 뜻)
      const answerHeading = (showTabs || !maybeResult || maybeResult.tagName !== 'PRE' ? codeBlock : maybeResult).nextElementSibling;
      const hiddenNodes = [];
      let hasAnswer = false;
      if (answerHeading && /^H[2-4]$/.test(answerHeading.tagName) && /^답안/.test(answerHeading.textContent.trim())) {
        hasAnswer = true;
        let node = answerHeading.nextElementSibling;
        while (node && !/^H[1-4]$/.test(node.tagName)) {
          hiddenNodes.push(node);
          node = node.nextElementSibling;
        }
      }

      if (!showTabs) {
        hiddenNodes.forEach((n) => n.remove());
        if (hasAnswer) answerHeading.remove();
        if (notSolvedYet) codeBlock.replaceWith(pendingNote('아직 안 풀었어요 (에러 나는 중).'));
        return;
      }

      // 탭 화면 만들기
      const wrap = document.createElement('div');
      wrap.className = 'solve';
      wrap.innerHTML =
        '<div class="solve-tabs" role="tablist">' +
        '<button type="button" data-t="mine">일단 돌아감</button>' +
        '<button type="button" data-t="try">돌려보셈</button></div>' +
        '<div class="solve-pane" data-p="mine" hidden></div>' +
        '<div class="solve-pane" data-p="try" hidden></div>';
      heading.parentNode.insertBefore(wrap, heading);
      const mineTab = wrap.querySelector('[data-p="mine"]');
      const tryTab = wrap.querySelector('[data-p="try"]');

      if (notSolvedYet) {
        mineTab.appendChild(pendingNote('아직 안 풀었어요 (에러 나는 중). "돌려보셈" 탭에서 먼저 풀어 볼 수 있어요.'));
      } else {
        mineTab.appendChild(makeRunner({ editable: false, code, runnable, isPython, expectedOutput }));
      }

      tryTab.appendChild(
        makeRunner({
          editable: true,
          code: '',
          runnable,
          isPython,
          key: 'run:' + keyBase + suffix,
          outKey: 'out:' + keyBase + suffix,
          placeholder: '여기에 직접 풀어보세요 (주석도 자유롭게 써도 돼요)',
        })
      );

      // 원래 있던 제목·코드·답안은 탭 화면이 대신하므로 지운다
      hiddenNodes.forEach((n) => n.remove());
      if (hasAnswer) answerHeading.remove();
      codeBlock.remove();
      heading.remove();

      // 탭 전환
      const buttons = [...wrap.querySelectorAll('.solve-tabs button')];
      const panes = [...wrap.querySelectorAll('.solve-pane')];
      function showTab(name) {
        buttons.forEach((b) => b.classList.toggle('on', b.dataset.t === name));
        panes.forEach((p) => { p.hidden = p.dataset.p !== name; });
      }
      buttons.forEach((b) => { b.onclick = () => showTab(b.dataset.t); });
      showTab('mine');
    });
  }

  return { addGlossaryTips, setupSolutions };
})();
