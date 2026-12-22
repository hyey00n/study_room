# syntaxerror-api

공부 기록 블로그 [SyntaxError](https://hyey00n.github.io/study-room/)의 백엔드 API 서버입니다.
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
syntaxerror-api
├── backend     # Spring Boot API 서버, MySQL(Docker Compose), 테스트
└── frontend    # 사용자 화면(index.html), 관리자 화면(admin.html) - 정적 파일
```

프론트는 정적 파일이라 서버와 따로 실행하고, API 주소는 `frontend/config.js` 한 곳에서 바꿉니다.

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

- 사용자 화면: http://localhost:5500/  (글 목록, 카테고리, 본문 보기)
- 관리자 화면: http://localhost:5500/admin.html  (로그인 후 글 작성·수정·삭제, 카테고리 추가)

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
| GET | /api/categories | 카테고리 목록 | 불필요 |
| POST | /api/admin/login | 로그인, 토큰 발급 | 불필요 |
| POST/PUT/DELETE | /api/admin/posts | 글 작성·수정·삭제 | 필요 |
| POST | /api/admin/categories | 카테고리 추가 | 필요 |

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
backend/src/main/java/com/syntaxerror/api
├── SyntaxerrorApiApplication.java
├── CorsConfig.java # 프론트 주소에서 오는 요청 허용
├── health          # 서버·DB 상태 확인 API
├── post            # 글·카테고리·태그 조회와 관리 로직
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
- [ ] 3단계: 규칙 기반 "내 노트 도우미" 검색 챗봇
- [ ] (선택) 회원 전용 댓글

## 보안 메모

- DB 비밀번호 같은 값은 `.env`에만 두고 저장소에 올리지 않습니다. `.env`는 `.gitignore`에 포함되어 있습니다.
- 관리자 화면은 로그인 토큰(JWT, 2시간)이 있어야 글을 바꿀 수 있습니다. 배포 전에 로그인 시도 횟수 제한을 추가할 예정입니다.
- Docker Compose의 DB 포트는 `127.0.0.1`에만 열려 있어 로컬에서만 접근할 수 있습니다.
