# syntaxerror-api

공부 기록 블로그 [SyntaxError](https://hyey00n.github.io/study-room/)의 백엔드 API 서버입니다.
지금은 정적 파일로 되어 있는 글을 DB로 옮기고, 로그인·검색·글 관리 기능을 제공하는 것이 목표입니다.

> 진행 상태: 프로젝트 초기 세팅 단계입니다. 서버가 실행되고 DB에 연결되는 것까지 확인할 수 있습니다.

## 기술 스택

| 구분 | 선택 | 이유 |
|---|---|---|
| 언어 | Java 21 | LTS 버전이고 채용 공고에서 가장 많이 쓰입니다. |
| 프레임워크 | Spring Boot 3 | 인증, 데이터 접근, 테스트를 한 생태계에서 다룰 수 있습니다. |
| DB | MySQL 8 | 수업에서 사용하고 있고, SQLD 학습 내용을 실제 스키마 설계에 적용하기 위해 선택했습니다. |
| 빌드 | Gradle | Spring Boot 기본 설정이고 설정 파일이 짧습니다. |
| 로컬 환경 | Docker Compose | 명령어 한 줄로 같은 DB 환경을 만들 수 있습니다. |

기술 선택 이유는 구현하면서 대안과 비교한 내용을 이 표에 계속 보완합니다.

## 로컬에서 실행하기

필요한 것: JDK 21, Docker

```bash
# 1. 환경변수 파일 만들기
cp .env.example .env
#    .env 를 열어 DB_PASSWORD, DB_ROOT_PASSWORD 를 원하는 값으로 바꿉니다.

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

## 테스트

```bash
./gradlew test
```

`/health` 테스트는 DB 없이 실행됩니다.

## 폴더 구조

```
src/main/java/com/syntaxerror/api
├── SyntaxerrorApiApplication.java
└── health          # 서버·DB 상태 확인 API
src/main/resources
└── application.yml # 접속 정보는 환경변수로 받습니다.
```

## 로드맵

- [ ] 1단계: 글·카테고리·태그 테이블 설계, 글 CRUD API, 관리자 로그인(JWT)
- [ ] 1단계: 기존 블로그 글을 DB로 옮기는 마이그레이션
- [ ] 1단계: 실서버 배포
- [ ] 2단계: 검색, 태그 필터, 페이지네이션
- [ ] 3단계: 규칙 기반 "내 노트 도우미" 검색 챗봇
- [ ] (선택) 회원 전용 댓글

## 보안 메모

- DB 비밀번호 같은 값은 `.env`에만 두고 저장소에 올리지 않습니다. `.env`는 `.gitignore`에 포함되어 있습니다.
- Docker Compose의 DB 포트는 `127.0.0.1`에만 열려 있어 로컬에서만 접근할 수 있습니다.
