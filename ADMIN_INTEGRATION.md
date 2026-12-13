# 관리자 기능 통합

`zik00_jp`의 관리자 화면과 해당 서버 기능을 `zik00`에 통합했습니다. 일본판의 환경 파일, 계정 인증 정보, DB 데이터는 복사하지 않았습니다.

## 실행

- 백엔드: 저장소 루트에서 `./gradlew.bat bootRun` — `127.0.0.1:8080`
- 관리자: `admin-frontend`에서 `npm run dev` — `127.0.0.1:5173`
- 관리자 API: Vite의 `/api` 프록시로 연결하며 `VITE_BACKEND_TARGET`으로 백엔드 주소를 변경할 수 있습니다.
- 기존 실행 프로세스가 있다면 백엔드와 관리자 개발 서버를 다시 시작합니다.

## 추가된 화면과 API

| 기능 | 관리자 API |
| --- | --- |
| 주문 검색·판매처 원본 정보 | `/api/admin/agency-management/order-products` |
| 입고·미확인 입고·주문서 매칭·출고 | `/api/admin/agency-management/warehouse/**` |
| 실측 배송비 청구 | `/api/admin/agency-management/shipping-invoices` |
| 국내 10개 쇼핑 API 인증·조회 조건과 연결 확인 | `/api/admin/settings-management/shopping-api-integrations` |
| 국가별 결제수단 | `/api/admin/settings-management/country-payment-methods` |
| 구매대행 수수료·고객센터 설정 | `/api/admin/settings-management/marketplace` |
| 로그인·결제 연동 상태 | `/api/admin/settings-management/operations` |
| 회원 쪽지 발송 | `/api/admin/member-management/messages` |
| 추천상품·서비스 소개 | `/api/admin/web-management/recommended-products`, `/api/admin/web-management/service-intro/**` |

이용약관·개인정보처리방침은 기존 약관 설정 API를 사용합니다. 관리자 인증, CSRF, 출처 검증을 그대로 적용합니다.

## 기존 서버와의 연결

- 기존 JPY 결제, 환율과 예상 국제배송비 계산을 유지합니다. 관리자에서 활성화한 구매대행 요율은 신규 견적과 결제에 적용합니다.
- 상품의 판매처 URL·원본 가격·통화를 주문에 보관합니다. 결제 승인 후 주문상품으로 저장하며 판매처에 주문을 자동으로 전송하지 않습니다.
- 주문상품별로 판매처 오더넘버·현지 트래킹넘버·택배사를 함께 저장합니다. 구매대행과 배송대행 모두 두 번호로 검색할 수 있습니다. 국제배송 운송장은 기존 별도 항목을 유지합니다.
- 실측 배송비 청구 시 이미 납부한 국제배송비를 차감합니다. 청구서 결제는 상품 주문을 새로 만들지 않고 배송비 청구서만 정산합니다.
- 고객용 쪽지·창고·배송비 청구 API도 추가했습니다. 고객 프론트엔드 화면 전체를 일본판으로 교체하지는 않았습니다.
- 쇼핑몰 로그인 계정 연결 메뉴·화면·저장 API는 삭제했습니다. 기존 DB의 계정 테이블을 자동으로 삭제하지는 않습니다.
- 쇼핑 API는 [국내 쇼핑 API 설정 안내](SHOPPING_API_SETUP.md)를 참고합니다.

## DB와 검증

기동 시 기존 `customs-schema.sql`에 더해 `warehouse-schema.sql`, `admin-integration-schema.sql`가 실행됩니다. 새 테이블과 없는 컬럼만 추가하며 기존 데이터는 유지합니다. 초기 데이터 SQL을 다시 실행할 필요는 없습니다.

기존 `ProductDetailServiceTest` 2개는 삭제된 `item_data/kream_output.json`에 의존하므로 해당 파일이 없는 현재 작업 상태에서는 실패합니다.

## 주문상품관리와 주문서 선택

주문상품관리의 `결제 전 구매·입찰 요청`, `관리자 수동 구매 대기` 영역은 제거했습니다. 자동구매 서버 기능도 제거했습니다.

입고 등록·미확인 입고 매칭·배송비 청구를 포함한 공통 주문서 선택창은 `admin-frontend/src/utils/orderManagementList.ts`를 통해 주문상품관리와 같은 결제 상품·별도 신청 주문서를 조회합니다. 회원·상품 범위가 지정된 화면은 그 범위를 유지합니다. 입고용 주문서 미등록 상품도 목록에 표시하고, 실제 선택할 때 기존 등록 API로 연결할 주문서를 만듭니다. 목록 조회만으로 주문서를 대량 생성하지 않습니다.

`admin-frontend`에서 `npm run test:orders`로 미등록 상품 표시·중복 제거·회원 및 상품 범위·유형·조회 배치와 선택 시 등록을 검증할 수 있습니다.

## 자동구매 제거

결제 후 작업 대기열 등록, 정기 주문 실행, 사전 구매 확인, 아마존 주문 API 연결과 관련 관리자 API·프론트엔드 호출을 제거했습니다. 주문 상태 변경의 자동구매 작업 참조와 자동구매 전용 초기화 코드도 제거했습니다.

결제·판매처 원본 정보 보관·주문번호 및 운송장 수동 관리·입고·배송비 청구는 유지합니다. 배송비 청구 테이블 초기화는 `admin-integration-schema.sql`로 옮겼습니다. 기존 자동구매 기록 테이블과 저장 데이터는 삭제하지 않지만 프로그램에서 더 이상 조회·실행하지 않습니다.

환율·관세 데이터 갱신용 스케줄러는 자동구매와 별개이므로 유지합니다. 기능 제거 전에 준비해 둔 결제 데이터도 읽을 수 있도록 결제 항목의 이전 전용 필드는 역직렬화 시 무시합니다.