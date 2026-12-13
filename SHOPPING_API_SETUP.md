# 국내 쇼핑 API 설정

관리자 `환경설정 → API 연동`에서 아래 10개 쇼핑몰을 설정합니다. 아직 승인·인증 정보가 없으면 비활성 초안으로 저장할 수 있습니다. **연결 활성화 시 실제 상품 조회 응답의 형식까지 검증하며, 키를 저장했다는 이유만으로 연결 성공을 표시하지 않습니다.**

## 업체별 준비 사항

| 쇼핑몰 | 구현 방식 | 나중에 준비할 항목 |
| --- | --- | --- |
| 11번가 | 공식 상품검색 XML API | [OPEN API](https://openapi.11st.co.kr/openapi/OpenApiGuide.tmall) 이용 신청·상품검색 승인·API Key |
| 크림 | 제휴 JSON 명세 등록 | [KREAM](https://partner-biz.kream.co.kr/)에 데이터 제휴 API 제공 여부 및 상품 조회 권한 확인, 공식 명세·인증 정보 |
| SSG | 제휴 JSON 명세 등록 | [SSG API](https://eapi.ssgadm.com/info/apiGuide.ssg) 계약·이용 승인, 최신 버전의 조회 API와 인증 정보 |
| 번개장터 | 공식 파트너 API·JWT 생성 | [파트너 계약·계정 설정](https://api.bgzt.guide/), Access Key·Secret Key 및 발급 명세의 HS256/HS512 서명 알고리즘 |
| 카카오톡딜 | 제휴 JSON 명세 등록 | [카카오쇼핑](https://kakaobusiness.gitbook.io/main/tool/talkstore/store-info) 연동사 승인, 상품 조회 권한·API 인증 정보·명세 |
| 중고나라 | 제휴 JSON 명세 등록 | 업체에 제휴 API 제공 여부·권한 확인, 공식 조회 명세·인증 정보 |
| 롯데온 | 제휴 JSON 명세 등록 | API 승인·인증 정보·발급 시 요구되는 허용 IP, 공식 조회 명세 |
| 올리브영 | 제휴 JSON 명세 등록 | [협력사·외부 연동](https://partnership.oliveyoung.co.kr/) 승인, 공식 상품 조회 명세·인증 정보 |
| ktown4u | 제휴 JSON 명세 등록 | 업체에 제휴 API 제공 여부·권한 확인, 공식 조회 명세·인증 정보 |
| 롯데몰(롯데홈쇼핑) | 제휴 JSON 명세 등록 | [롯데홈쇼핑 파트너](https://partners.lotteimall.com/) 승인, 공식 API 명세·조회 권한·인증 정보. 롯데온과 별도 설정 |

일반 소비자 로그인 계정, 카카오 로그인 키, 판매자 상품등록 권한은 전체 상품검색 권한과 다릅니다. 공개 명세를 확인하지 못한 업체에는 임의의 비공개 웹사이트 API를 연결하지 않았습니다.

## 공식 방식으로 연결되는 API

- 11번가: HTTPS 상품검색 API를 호출하고 XML 응답을 원화 상품 데이터로 변환합니다. 인증 오류 XML이나 로그인 HTML은 성공으로 인정하지 않습니다.
- 번개장터: 요청 시점에 JWT를 생성해 상품 검색 API를 호출합니다. `nextCursor`가 있으면 다음 페이지 조회에 사용합니다. [공식 인증 안내](https://api.bgzt.guide/doc-662202), [공식 상품검색 명세](https://api.bgzt.guide/api-10622550)를 기준으로 구현했습니다.

## 제휴 JSON 명세를 등록하는 경우

공식 계약 후 발급받은 **상품 조회용** API에 맞춰 다음 조건을 등록합니다.

1. 상품 조회 HTTPS 주소와 GET 또는 POST_JSON 요청 방식
2. 발급된 인증 정보와 명세상의 헤더·조회 파라미터·요청 본문
3. JSON Pointer 형식의 목록·상품 ID·상품명·원화 정수 판매가·상품 URL 경로
4. 필요한 경우 이미지·전체 건수·성공 코드 경로 및 성공 값

헤더·파라미터·본문의 문자열에 `{apiKey}`, `{accessToken}`, `{clientId}`, `{clientSecret}`, `{partnerCode}`, `{query}`, `{page}`, `{pageSize}`를 사용할 수 있습니다. 이 값과 인증 정보는 암호화해 저장합니다. 인증키가 포함된 쿼리는 화면에 표시되는 API 주소에 넣지 말고 암호화되는 조회 파라미터에 등록합니다.

OAuth 2.0 Client Credentials를 사용하는 API는 토큰 발급 주소, Client ID·Secret, BODY/BASIC 인증 방식과 필요한 scope를 입력하면 상품 조회 전에 토큰을 발급받습니다. 요청마다 갱신해 만료된 토큰을 계속 사용하지 않습니다.

다음은 **입력 형식 설명용 예시이며 특정 쇼핑몰의 실제 명세가 아닙니다.**

```json
{ "Authorization": "Bearer {accessToken}" }
```

```json
{ "q": "{query}", "page": "{page}", "size": "{pageSize}" }
```

응답이 `{"data":{"items":[{"id":"123","name":"상품","price":12000,"url":"https://..."}]}}` 형식이라면 목록은 `/data/items`, 개별 항목은 `/id`, `/name`, `/price`, `/url`로 등록합니다. 최상위 배열은 목록 경로 `/`로 지정합니다.

**이 방식은 GET/JSON POST, 사용자 지정 헤더·파라미터, 정적 키·토큰, OAuth Client Credentials를 지원합니다. 업체 고유의 추가 서명·암호화·XML/SOAP 프로토콜은 해당 공식 명세 확보 후 전용 어댑터 구현이 필요합니다.** 아직 발급되지 않은 인증 정보로 실서비스 연결을 검증한 것은 아닙니다.

## 확인 API

- `GET /api/admin/settings-management/shopping-api-integrations`: 업체 10개와 필요한 입력 조건
- `PUT /api/admin/settings-management/shopping-api-integrations/{provider}`: 암호화 저장, 활성화 요청 시 실조회 검증
- `GET /api/admin/settings-management/shopping-api-integrations/{provider}/search?q=검색어&page=1&pageSize=10`: 활성 API 상품 조회. 번개장터의 다음 페이지는 `cursor` 전달
- `GET /api/admin/agency-management/warehouse/carriers`: 주문상품 택배사 목록
- `PATCH /api/admin/agency-management/warehouse/orders/{id}/references`: `localTrackingNumber`, `externalOrderNumber`, `carrier`, `version` 동시 저장

모든 API에 관리자 세션·허용 출처 검증을 적용하며 저장 요청에는 CSRF 토큰이 필요합니다. 상품 조회는 외부 주문·결제를 실행하지 않습니다.
