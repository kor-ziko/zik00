# 개발 architecture

실행·종료, 관리자 연결 준비, 암호화 백업/격리 복구와 모바일 검증은 [운영 도구 안내](OPERATIONS_GUIDE.md)를 참고하세요. 최신 변경 사항·검증 결과·남은 외부 연결 조건은 [업데이트 내역](update.md)에 정리했습니다.

Layered Architecture

개요
MVC보다 한 단계 발전된, 실무에서 가장 널리 쓰이는 구조입니다. Back-end 도메인에서 가장 기본적인 구조입니다.

Controller: HTTP 요청/응답 처리
Service: 비즈니스 로직 담당
Repository: 데이터 접근 (DB, JPA 등)

com.example.demo
├── controller
├── service
├── repository
└── domain (또는 entity)
장점

책임이 명확하게 분리되어 유지보수 용이
테스트 코드 작성이 용이
규모 확장에 유리

단점

단순 CRUD 프로젝트에서는 계층이 과도할 수 있음 (계층은 많으나 Controller나 Service에서 역할이 단순 전달밖에 없는 상황 발생)
비즈니스 로직이 복잡해지면 service 계층이 비대해짐

https://ggobugi.tistory.com/269

# JPA

그냥 sql query문 안쓰고 get,set 함수로 db 저장, 조회를 할 수 있게 도와주는 친구다.

또한, prepare statement(그냥 쿼리문 미리 디버깅해놓는다는 거임) 그래서 sqli도 어느정도 방지가 된다.

# dto

그릇에 담고 옮겨주는 친구다. 그래서 받아도 되는 값만 받아서 사용하는 등 불필요한 정보를 제외하고 줄 수 있다. 

# MYSQL Version

8.0.46
https://dev.mysql.com/downloads/installer/

# MYSQL 설정

datasource:
url: ${SPRING_DATASOURCE_URL:jdbc:mysql://localhost:3306/shop?serverTimezone=Asia/Seoul&characterEncoding=UTF-8}
username: ${SPRING_DATASOURCE_USERNAME:root}
password: ${SPRING_DATASOURCE_PASSWORD:1q2w3e}

이거 너희들 서버에 맞춰서 바꿔 줘야함.

# 관리자 페이지 아이디 비번
admin / admin1234!

로컬 관리자 페이지: http://127.0.0.1:5173/admin/login
사용자 사이트와 관리자 세션 쿠키가 섞이지 않도록 관리자 페이지는 127.0.0.1 주소를 사용한다.

# OAuth 관련
google OAuth 설정 방법
https://goldenrabbit.co.kr/articles/o4WsLGIBrgPikDI5ZA8M

kakao OAuth 설정 방법
https://built.tistory.com/147

LINE OAuth 설정 방법


.gitignore을 통해서 업로드 안되게 해놓았으므로 .env파일을 생성해서 아래 포멧을 넣고 각 data를 넣어주면 된다. 포멧은 아래 작성햊둠

# redis 설정
설치 방법 wsl에다가 하는거
https://chooobb.tistory.com/33

Spring Boot 실행 전에 Redis가 `localhost:6379`에서 실행 중이어야 한다.

```
properties
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_DATABASE=0
# 운영 환경에서 인증을 사용하는 경우에만 설정
REDIS_PASSWORD=
```

확인 명령은 `redis-cli ping`이며 `PONG`이 반환되어야 한다. Refresh Token 원문은 HttpOnly 쿠키에만 저장한다. Redis는 Refresh Token 해시, Token Family, 사용 완료 토큰과 Access Token `jti` 블랙리스트를 TTL과 함께 관리한다.

# KOREA FIND 검색·구매 요청

고객 화면은 홈 / 찜(상품·검색 기록) / 주문 / 마이페이지의 네 메뉴를 제공합니다. 기본 언어는 일본어이며 메뉴에서 한국어로 변경할 수 있습니다.

외부 AI·검색·페이지 렌더링·배송 조회를 선택적으로 연결할 수 있습니다. 사용자가 제출한 공개 상품 URL과 외부 검색 후보를 읽고, 실패한 URL에 한해 20분 동안 고객 직접 입력을 허용합니다. 자동구매·자동 입찰은 제공하지 않습니다. 변경 사항과 남은 조건은 [업데이트 내역](update.md)을 참고하세요.

키와 권한이 설정되면 OpenAI로 일본어 의미·이미지 브랜드/모델/OCR를 분석하고 한국 상품 검색 후보를 표시합니다. 11번가·네이버 쇼핑·Brave 및 제휴 GET/JSON 검색 설정을 제공하며 업체별 명세와 실제 이용 가능 여부를 확인해야 합니다. 일본 쇼핑몰 검색 API는 제공하지 않습니다. 동일 상품·옵션·수량·비용 검증 전에는 절약 금액을 표시하지 않습니다. 비교 근거는 관리자가 등록하며 가격·옵션·환율 변경 시 재검증합니다.

직접 입력 상품과 이미지는 작성자만 조회할 수 있습니다. 장바구니 등록 시 가격·옵션을 서버 상품 정보로 검증합니다. 실제 결제는 기존 결제 검증 경로를 사용하며 자동구매 기능은 없습니다.

PRODUCT_DETAIL_CACHE_TTL=P1D / PRODUCT_DETAIL_BACKUP_CACHE_TTL=P90D

# Cloudflare Quick Tunnel

Quick Tunnel의 임시 주소에서 백엔드 API를 호출하려면 다음 출처 패턴을 설정하고 백엔드를 다시 시작한다.

```properties
SHOP_ALLOWED_ORIGIN_PATTERNS=https://*.trycloudflare.com
```

# 해외 결제 설정

클라이언트 주문서는 엑심베이 JavaScript SDK 결제를 사용하며 결제 통화는 JPY이다. 결제 결과는 브라우저 응답만 신뢰하지 않고 엑심베이 결제 검증 API로 확인한 뒤 주문을 저장한다.

```properties
EXIMBAY_ENABLED=true
EXIMBAY_MODE=test
EXIMBAY_MID=YOUR_EXIMBAY_MID
EXIMBAY_API_KEY=YOUR_EXIMBAY_API_KEY

# 공개 테스트 MID에서는 P000만 사용하고, 운영 계약 후 승인된 결제수단을 추가한다.
# P000=카드, P001=PayPal, P198=Apple Pay, P354=PayPay
EXIMBAY_PAYMENT_METHODS=P000

# 개발 중에만 성공/실패 시뮬레이션 버튼을 표시한다. 운영 배포 전 반드시 false로 변경한다.
EXIMBAY_TEST_SIMULATION_ENABLED=true

# 외부에서 HTTPS로 접근 가능한 백엔드 주소. localhost는 사용할 수 없다.
EXIMBAY_CALLBACK_BASE_URL=https://api.example.com

# 결제 후 돌아갈 클라이언트 주소
EXIMBAY_CLIENT_BASE_URL=https://www.example.com

# 한국 원화를 일본 엔으로 바꾸는 운영 적용환율. 비우면 세관 고시환율로 자동 계산한다.
PAYMENT_KRW_TO_JPY_RATE=

# 자동 운영환율에 적용할 환율 변동 보호계수. 1.03은 3%를 더 적용한다.
PAYMENT_AUTOMATIC_RATE_MARKUP=1.03

# 일본 관세청 자료 확인 주기. 운영 환경에서는 최소 하루 한 번 확인한다.
JAPAN_CUSTOMS_REFRESH_INTERVAL=PT24H

# 앱 시작 후 첫 관세청 자료 확인까지 기다리는 시간
JAPAN_CUSTOMS_INITIAL_REFRESH_DELAY=PT1M

# 일본 세관 환율 자료를 처음 받기 전 임시 원화→엔화 환율
JAPAN_CUSTOMS_KRW_TO_JPY_RATE=

# 구매대행 수수료율. 예: 5%는 0.05
SHOP_AGENCY_FEE_RATE=0

# 원본 페이지에서 국내 배송비를 확인하지 못했을 때 적용할 예상값(원)
SHOP_DEFAULT_DOMESTIC_SHIPPING_FEE_KRW=3000
```

위 MID와 API 키는 엑심베이가 공개한 테스트용 값이며 실제 금액은 결제되지 않는다. 운영 전환 시 `EXIMBAY_MODE=live`로 바꾸고 계약 후 받은 MID와 `live_` API 키를 넣는다. `EXIMBAY_CALLBACK_BASE_URL`의 `/api/payment/eximbay/status`와 `/api/payment/eximbay/return` 경로는 엑심베이 서버에서 HTTPS로 접근 가능해야 한다. 원화 상품은 `PAYMENT_KRW_TO_JPY_RATE`를 이용해 상품 단가부터 엔화로 올림 환산하며, 필수 설정이 없으면 실제 결제를 시작하지 않는다.

상품 상세의 운영환율은 `PAYMENT_KRW_TO_JPY_RATE`가 있으면 그 값을 우선 사용한다. 비어 있으면 매일 확인한 일본 세관 고시환율에 `PAYMENT_AUTOMATIC_RATE_MARKUP`을 적용해 자동 계산한다. 최신 환율 자료는 Redis와 `japan_customs_snapshots` 테이블에 저장하고 공식 사이트 확인에 실패하면 마지막 정상 자료를 유지한다.

국내 배송비는 원본 페이지의 구조화 데이터와 배송 문구에서 가져오며, 확인하지 못하면 `SHOP_DEFAULT_DOMESTIC_SHIPPING_FEE_KRW`를 예상값으로 적용한다. 국제배송비는 상품명과 카테고리의 예상 중량 및 우체국 EMS 일본 공개요금으로 범위를 계산하고 그 중간값을 최초 결제에 포함한다. 일본 수입 관세와 소비세는 서비스 결제 금액에 포함하지 않으며 수취인이 통관 또는 배송 과정에서 별도로 납부한다. 입고 후 확정된 국제배송비 차액은 추가 청구하거나 환불한다.

# .env 파일 format
```
# Google Cloud Console OAuth 2.0 Client credentials
GOOGLE_CLIENT_ID=YOUR_GOOGLE_CLIENT_ID
GOOGLE_CLIENT_SECRET=YOUR_GOOGLE_CLIENT_SECRET

# OAuth KAKAO
KAKAO_CLIENT_ID=YOUR_KAKAO_CLIENT_ID
KAKAO_CLIENT_SECRET=YOUR_KAKAO_CLIENT_SECRET
KAKAO_REDIRECT_URI=http://localhost:8080/login/oauth2/code/kakao

# OAuth LINE
LINE_CHANNEL_ID=YOUR_LINE_CHANNEL_ID
LINE_CHANNEL_SECRET=YOUR_LINE_CHANNEL_SECRET
LINE_REDIRECT_URI=http://localhost:8080/login/oauth2/code/line

# Spring datasource
SPRING_DATASOURCE_USERNAME=root
SPRING_DATASOURCE_PASSWORD=YOUR_SPRING_DATASOURCE_PASSWORD

# JWT RS256 key pair (PKCS#8 private key / X.509 public key)-> dev용 일단 고정해서 사용
JWT_PRIVATE_KEY=YOUR_JWT_PRIVATE_KEY
JWT_PUBLIC_KEY=YOUR_JWT_PUBLIC_KEY

# Redis refresh token store
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_DATABASE=0

# data aes-256-gcm -> dev용 일단 고정해서 사용
PII_ENCRYPTION_KEYS=v1:YOUR_BASE64_32_BYTE_KEY
PII_CURRENT_KEY_VERSION=v1
PII_MIGRATE_PLAINTEXT_ON_STARTUP=trues

# 회원가입 완료 메일 (Gmail은 계정 비밀번호가 아닌 앱 비밀번호 사용)

```
