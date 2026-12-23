# study_room

공부 기록 블로그 Study Room의 백엔드 API 서버입니다.
지금은 정적 파일로 되어 있는 글을 DB로 옮기고, 로그인·검색·글 관리 기능을 제공하는 것이 목표입니다.

> 진행 상태: 글 조회 API, 관리자 로그인(JWT), 글·카테고리 관리 API, 기존 글 이전 기능, 기본 화면(사용자·관리자)까지 만들었습니다. 아직 로컬에서만 실행합니다.

## 기술 스택

| 구분 | 선택 | 이유 |
|---|---|---|
| 언어 | Java 21 | LTS 버전이고 채용 공고에서 가장 많이 쓰입니다. |
| 프레임워크 | Spring Boot 3 | 인증, 데이터 접근, 테스트를 한 생태계에서 다룰 수 있습니다. |
| DB | MySQL 8 | 수업에서 사용하고 있고, SQLD 학습 내용을 실제 스키마 설계에 적용하기 위해 선택했습니다. |
| 빌드 | Gradle | Spring Boot 기본 설정이고 설정 파일이 짧습니다. |
| 로컬 환경 | Docker Compose | 명령어 한 줄로 같은 DB 환경을 만들 수 있습니다. |

기술 선택 이유는 구현하면서 대안과 비교한 내용을 이 표에 계속 보완합니다.

## 폴더 구조

```
study_room
├── backend     # Spring Boot API 서버, MySQL(Docker Compose), 테스트
├── frontend    # 사용자 화면(index.html), 관리자 화면(admin.html) - 정적 파일
├── notes       # 공부 노트(마크다운). 데모 화면에 보이는 글
├── menus       # 노트 카테고리 이름과 순서
└── scripts     # 노트로 데모용 글 데이터를 만드는 스크립트
```

프론트는 정적 파일이라 서버와 따로 실행하고, API 주소는 `frontend/config.js` 한 곳에서 바꿉니다.

## 서버 없이 보기 (데모)

[https://hyey00n.github.io/study_room/](https://hyey00n.github.io/study_room/)

글 목록·카테고리·글 읽기와 규칙 기반 챗봇(키워드로 노트 찾기)을 서버 없이 볼 수 있습니다.
`notes/` 의 마크다운이 배포할 때 `frontend/data/notes.json` 으로 자동 변환되고, 주소가 `github.io` 일 때 자동으로 데모 모드가 됩니다.
좋아요, 관리자 기능, AI 설명은 API 서버가 있어야 동작해서 데모에서는 빠져 있습니다.

내 컴퓨터에서 데모 모드를 확인하려면 `frontend` 폴더에서 `python3 -m http.server 5500` 을 실행하고
`http://localhost:5500/?demo` 로 접속합니다. 글 데이터는 아래 명령으로 만듭니다. (만들어진 파일은 저장소에 올리지 않습니다)

```
python3 scripts/build_demo_data.py .
```

## 로컬에서 실행하기

필요한 것: JDK 21, Docker, python3(프론트 화면을 띄우는 용도)

```bash
# 1. 백엔드 폴더로 이동해서 환경변수 파일 만들기
cd backend
cp .env.example .env
#    .env 를 열어 비밀번호 값들을 원하는 값으로 바꿉니다.

# 2. MySQL 실행
docker compose up -d

# 3. 서버 실행 (.env 의 값을 환경변수로 불러온 뒤 실행)
set -a; source .env; set +a
./gradlew bootRun
```

서버가 뜨면 확인합니다.

```bash
curl http://localhost:8080/health
# {"status":"UP","db":"UP"}
```

DB에 연결하지 못하면 HTTP 503과 `{"status":"DOWN","db":"DOWN"}`을 반환합니다.

다른 터미널에서 프론트 화면을 띄웁니다.

```bash
cd frontend
python3 -m http.server 5500
```

## 화면과 관리자

- 사용자 화면: http://localhost:5500/  (글 목록, 카테고리, 본문, 익명 하트, "내 풀이" 실행기, 용어 툴팁, 오른쪽 아래 챗봇)
- 관리자 화면: http://localhost:5500/admin.html  (로그인 후 글 작성·수정·삭제, 카테고리 추가, 글마다 공개/비공개 체크)

글마다 **공개 / 비공개**를 정할 수 있습니다. 비공개 글은 관리자 화면에서만 보이고,
사용자 화면·검색·챗봇·하트·카테고리 목록에는 나오지 않습니다. (서버에서 걸러냅니다)

화면의 주소(포트)는 서버의 `CORS_ALLOWED_ORIGINS` 설정에 있는 값만 API를 부를 수 있습니다.
관리자 로그인에는 `backend/.env`의 세 값이 필요합니다. 값이 없으면 관리자 기능만 꺼진 채로 서버가 시작됩니다.

```
ADMIN_USERNAME=admin
ADMIN_PASSWORD=...      # 서버가 시작할 때 bcrypt 해시로 바꿔 메모리에만 둡니다
JWT_SECRET=...          # 32자 이상. openssl rand -base64 48 로 만들 수 있습니다
```

| 메서드 | 경로 | 설명 | 로그인 |
|---|---|---|---|
| GET | /api/posts | 글 목록(페이지, categoryId 필터) | 불필요 |
| GET | /api/posts/{id} | 글 상세(본문, 태그) | 불필요 |
| GET | /api/categories | 카테고리 목록(공개 글이 있는 것만) | 불필요 |
| POST | /api/chat | 챗봇: 질문 → 답과 추천 노트 | 불필요 |
| GET | /api/posts/{id}/likes?visitorId= | 하트 개수와 내가 눌렀는지 | 불필요 |
| PUT/DELETE | /api/posts/{id}/like?visitorId= | 하트 누르기·취소 (익명) | 불필요 |
| POST | /api/admin/login | 로그인, 토큰 발급 | 불필요 |
| GET | /api/admin/posts, /api/admin/posts/{id}, /api/admin/categories | 비공개 글 포함 조회 | 필요 |
| POST/PUT/DELETE | /api/admin/posts | 글 작성·수정·삭제 (`published`로 공개 여부) | 필요 |
| POST | /api/admin/categories | 카테고리 추가 | 필요 |

챗봇은 노트를 **규칙으로 찾습니다.** 질문에서 핵심 단어를 뽑아(`KeywordExtractor`) 공개 글에
점수를 매겨(`NoteSearcher`: 제목 10점, 태그 6점, 카테고리 4점, 본문 최대 5점) 관련 있는 순서로 추천합니다.
하트는 로그인 없이 브라우저가 만든 임의의 번호로 "한 사람 한 하트"를 구분합니다.

### 챗봇 AI 설명 (선택)

`backend/.env`에 `AI_API_KEY`(OpenAI 키)를 넣으면, 찾은 노트를 바탕으로 AI가 쉽게 풀어 설명해 줍니다.
키가 비어 있으면 AI 없이 노트 목록만 보여주고, 비용도 들지 않습니다.

- 노트 전체가 아니라 **질문과 관련 있는 조각(청크, 500자 이하) 최대 3개씩, 노트 최대 3개**만 보냅니다. (`NoteChunker`)
- 같은 질문에 비슷한 답이 나오도록 `temperature`를 0.2로 낮췄고, 답 길이는 500토큰으로 제한합니다. (`application.yml`)
- 모델은 작은 모델(`gpt-4o-mini`)이 기본이고, `.env`의 `AI_MODEL`로 바꿀 수 있습니다.
- 비용을 지키려고 하루 사용 횟수를 제한합니다. 방문자(IP)당 20번, 전체 200번이 기본값입니다. (`AiUsageLimiter`)
- AI 호출이 실패하거나(키·잔액·모델 이름 문제) 횟수를 넘기면 자동으로 노트 목록 답변으로 돌아갑니다. 실패 원인은 서버 로그에 한 줄로 남습니다.

## 기존 글 옮기기

[study-room](https://github.com/hyey00n/study-room)의 마크다운 글을 DB로 옮깁니다.
이미 DB에 있는 글은 건드리지 않아서, 관리자 화면에서 고친 내용이 보존됩니다.

```bash
# backend 폴더에서 실행합니다.
./gradlew bootRun --args='--spring.profiles.active=import --spring.main.web-application-type=none --import.path=/경로/study-room'
# 마크다운 내용으로 덮어쓰려면 --import.overwrite=true 를 추가합니다.
```

## 테스트

```bash
cd backend
./gradlew test
```

`/health` 테스트는 DB 없이 실행됩니다.

## 백엔드 내부 구조

```
backend/src/main/java/com/studyroom/api
├── StudyRoomApplication.java
├── CorsConfig.java # 프론트 주소에서 오는 요청 허용
├── health          # 서버·DB 상태 확인 API
├── post            # 글·카테고리·태그 조회와 관리 로직 (공개/비공개 포함)
├── like            # 익명 하트
├── chat            # 챗봇 (단어 뽑기, 점수 검색, 답변 규칙)
│   └── ai          # 챗봇 AI 설명 (노트 조각 고르기, AI 호출, 하루 사용 횟수 제한)
├── admin           # 관리자 로그인(JWT)과 글 관리 API
└── importer        # 마크다운 글을 DB로 옮기는 기능
backend/src/main/resources
├── application.yml # 접속 정보는 환경변수로 받습니다.
└── db/migration    # Flyway 테이블 정의
```

## 로드맵

- [x] 1단계: 글·카테고리·태그 테이블 설계, 글 CRUD API, 관리자 로그인(JWT)
- [x] 1단계: 기존 블로그 글을 DB로 옮기는 마이그레이션
- [ ] 1단계: 실서버 배포
- [ ] 2단계: 검색, 태그 필터, 페이지네이션
- [x] 3단계: 규칙 기반 "내 노트 도우미" 검색 챗봇 (오른쪽 아래 창)
- [x] 챗봇 AI 설명(선택, 키가 있을 때만), 하루 사용 횟수 제한
- [x] 익명 하트, 글별 공개/비공개
- [ ] (선택) 회원 전용 댓글

## 보안 메모

- AI 키도 `.env`에만 둡니다. 화면(프론트) 코드에는 절대 넣지 않고, 브라우저는 서버(`/api/chat`)만 부릅니다.
- DB 비밀번호 같은 값은 `.env`에만 두고 저장소에 올리지 않습니다. `.env`는 `.gitignore`에 포함되어 있습니다.
- 관리자 API는 로그인 토큰(JWT, 2시간)이 있어야 쓸 수 있고, 토큰 없이 부르면 401로 거절됩니다.
- 비밀번호 무작위 대입을 막으려고, 한 IP에서 10분 안에 5번 틀리면 로그인을 막습니다(429). 성공하면 횟수가 지워집니다.
- 하트 도배를 막으려고, 한 IP에서 하트 누르기·취소를 1분에 30번까지만 받습니다(429).
- 위 횟수 제한은 서버 메모리에 저장해서 서버를 껐다 켜면 초기화됩니다. 서버가 여러 대로 늘어나면 Redis 같은 공용 저장소로 옮겨야 합니다.
- 배포할 때는 사용자 화면(`index.html`)만 서버에 올리고, `admin.html`은 내 컴퓨터에서만 엽니다.
- Docker Compose의 DB 포트는 `127.0.0.1`에만 열려 있어 로컬에서만 접근할 수 있습니다.
