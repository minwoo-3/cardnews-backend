# 에듀메이커스 카드뉴스 — 백엔드 (Spring Boot)

기존 Next.js API 라우트를 **Spring Boot 3.2 / Java 17 / Gradle(Groovy)** 로 포팅한 백엔드.
인증은 **Spring Security + 자체 JWT** (기존 Supabase 인증 대체), 회원/토큰은 **JPA** 로 자체 DB 관리.

## 요구사항
- **JDK 17** (필수). 설치 확인: `java -version`
  - macOS: `brew install openjdk@17` 후 안내대로 PATH 설정, 또는 [Temurin 17](https://adoptium.net) 설치
- Gradle 은 설치 불필요 — 포함된 `./gradlew` 가 자동으로 받아옴

## 실행
```bash
# 1) 환경변수 준비
cp .env.example .env      # 값 채우기 (OPENAI_API_KEY, NAVER_*, APP_JWT_SECRET 등)
set -a; source .env; set +a

# 2) 개발 실행
./gradlew bootRun         # http://localhost:8080

# 3) 빌드 / 실행 jar
./gradlew bootJar
java -jar build/libs/cardnews-backend-0.1.0.jar
```
> Windows 는 `gradlew.bat bootRun`.

기동 시 관리자 계정이 자동 생성됨 (`APP_ADMIN_EMAIL` / `APP_ADMIN_PASSWORD`, 기본 `admin@edmakers.kr` / `admin1234` — **즉시 변경 권장**).

## DB
- 개발 기본: **H2 파일 DB** (`./data/cardnews.mv.db`, 설치 불필요). 콘솔: http://localhost:8080/h2-console
- 운영: `.env` 의 `SPRING_DATASOURCE_*` 를 PostgreSQL 로 교체 (드라이버 포함됨)

## API
| Method | Path | 인증 | 설명 |
|---|---|---|---|
| POST | `/api/auth/signup` | 공개 | 회원가입 (status=pending) |
| POST | `/api/auth/signin` | 공개 | 로그인 → `{ token, profile }` |
| GET | `/api/auth/profile` | JWT | 내 프로필 |
| POST | `/api/generate-text` | JWT(토큰1) | 카드뉴스 생성 |
| POST | `/api/generate-blog` | JWT(토큰1) | 블로그 글 생성 |
| POST | `/api/generate-image` | JWT(토큰1) | 표지/삽화 이미지 |
| POST | `/api/refine-image-prompt` | JWT | 표지 프롬프트 다듬기 |
| POST | `/api/keywords` | JWT | 네이버 키워드도구 |
| POST | `/api/keyword-seeds` | JWT | 주제→시드 키워드 |
| POST | `/api/trend` | JWT | 데이터랩 트렌드 |
| GET | `/api/admin/users` | ADMIN | 회원 목록 |
| PATCH | `/api/admin/update-user` | ADMIN | 승인/거절·토큰 수정 |
| GET | `/api/health` | 공개 | 헬스체크 |

모든 보호 엔드포인트는 `Authorization: Bearer <jwt>` 헤더 필요.
응답 에러는 `{ "error": "메시지" }` 형식 (프론트 호환).

## 인증 흐름 (프론트 연동)
1. `POST /api/auth/signin` → `token` 저장 (localStorage)
2. 이후 모든 요청에 `Authorization: Bearer <token>`
3. 회원가입 직후엔 `pending` → 관리자가 `/api/admin/update-user` 로 `approved` + `tokenLimit` 부여해야 로그인 가능

## 구조
```
src/main/java/kr/edmakers/cardnews/
  CardnewsApplication.java
  config/      SecurityConfig, GlobalExceptionHandler, AdminBootstrap, HealthController
  security/    JwtUtil, JwtAuthFilter, CurrentUser
  domain/      Profile (회원 엔티티)
  repository/  ProfileRepository
  auth/        AuthController, AuthDtos
  admin/       AdminController
  generate/    GenerateController, Prompts (시스템프롬프트·스키마·few-shot)
  keyword/     KeywordController
  service/     OpenAiService, NaverAdService, NaverDatalabService,
               KeywordScoring, TokenService, RateLimiter
src/main/resources/application.yml
```
