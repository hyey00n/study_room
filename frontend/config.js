// API 서버 주소. 배포할 때 실제 서버 주소로 바꾼다.
window.API_BASE = 'http://localhost:8080';
// 글 아래에 표시할 작성자(GitHub 아이디). 프로필 사진도 여기서 가져온다.
window.SITE_AUTHOR = 'hyey00n';
// 데모 모드: GitHub Pages(github.io)에서 열면 서버 없이 data/notes.json 으로 보여준다.
// 내 컴퓨터에서 확인하려면 주소 뒤에 ?demo 를 붙인다.
window.DEMO_MODE = location.hostname.endsWith('github.io') || location.search.includes('demo');
