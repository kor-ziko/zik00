package com.zik00.admin.domain.settings_management.api_integration;

import java.util.List;

public enum ShoppingApiProvider {
    ELEVEN_ST("11번가", "https://openapi.11st.co.kr/openapi/OpenApiGuide.tmall", "OPENAPI_11ST",
            "11번가 OPEN API에서 상품검색 서비스 이용 신청과 API Key 발급이 필요합니다. 승인된 키로 상품검색 API를 호출합니다."),
    KREAM("크림", "https://partner-biz.kream.co.kr/", "PARTNER_JSON",
            "제휴 API 제공 여부와 상품 데이터 이용 권한을 KREAM에 확인해야 합니다. 일반 로그인 계정은 API 인증 정보가 아닙니다."),
    SSG("SSG", "https://eapi.ssgadm.com/info/apiGuide.ssg", "PARTNER_JSON",
            "SSG 계약 및 API 이용 승인이 필요합니다. 승인받은 최신 API 명세와 상품 조회 권한을 기준으로 등록하세요. 판매자 상품관리 API가 전체 상품검색을 제공하는 것은 아닙니다."),
    BUNJANG("번개장터", "https://api.bgzt.guide/", "BUNJANG_JWT",
            "글로벌 파트너 계약과 계정 발급 후 Access Key·Secret Key 및 서명 알고리즘을 등록합니다. 서버에서 요청마다 JWT를 생성합니다."),
    KAKAO_DEAL("카카오톡딜", "https://kakaobusiness.gitbook.io/main/tool/talkstore/store-info", "PARTNER_JSON",
            "카카오쇼핑 제휴 연동 승인과 해당 상품 조회 권한·명세가 필요합니다. 카카오 로그인 또는 카카오디벨로퍼스 REST 키만으로 톡딜 상품 API를 사용할 수는 없습니다."),
    JOONGNA("중고나라", "https://web.joongna.com/", "PARTNER_JSON",
            "중고나라의 제휴 승인과 제공 가능한 상품 API의 명세를 먼저 확인하세요. 공개 상품검색 API 명세는 확인되지 않아 임의의 내부 API 주소를 기본값으로 사용하지 않습니다."),
    LOTTE_ON("롯데온", "https://openapi.lotteon.com/", "PARTNER_JSON",
            "롯데온 API 이용 승인과 인증 정보, 허용 IP 등 발급 조건을 확인하세요. 계약한 API 버전의 요청·응답 항목을 등록합니다."),
    OLIVE_YOUNG("올리브영", "https://partnership.oliveyoung.co.kr/", "PARTNER_JSON",
            "협력사·외부 연동 승인 및 상품 조회 API 명세가 필요합니다. 협력사 로그인 정보만으로 상품 데이터 연동이 완료되는 것은 아닙니다."),
    KTOWN4U("ktown4u", "https://www.ktown4u.com/", "PARTNER_JSON",
            "ktown4u에 제휴 상품 API 제공 여부와 권한을 문의하고 공식 명세를 확보하세요. 공개된 상품검색 API 명세는 확인되지 않았습니다."),
    LOTTE_HOME_SHOPPING("롯데몰(롯데홈쇼핑)", "https://partners.lotteimall.com/", "PARTNER_JSON",
            "롯데홈쇼핑 제휴 승인과 API 이용 정보·조회 권한이 필요합니다. 롯데온과 별도 연동이며 승인받은 API의 항목을 등록하세요.");

    private final String label;
    private final String applicationUrl;
    private final String mode;
    private final String description;

    ShoppingApiProvider(String label, String applicationUrl, String mode, String description) {
        this.label = label;
        this.applicationUrl = applicationUrl;
        this.mode = mode;
        this.description = description;
    }

    public String label() { return label; }
    public String applicationUrl() { return applicationUrl; }
    public String connectionMode() { return mode; }
    public String description() { return description; }
    public boolean supported() { return true; }
    public String authenticationType() {
        return switch (mode) {
            case "OPENAPI_11ST" -> "공식 상품검색 API · API Key";
            case "BUNJANG_JWT" -> "공식 파트너 API · JWT";
            default -> "제휴 승인·명세 등록 필요 · JSON API";
        };
    }

    public List<CredentialField> credentialFields() {
        if (this == ELEVEN_ST) return List.of(field("apiKey", "API Key", true, true, "상품검색 서비스에 승인된 API Key"));
        if (this == BUNJANG) return List.of(
                field("accessKey", "Access Key", true, true, "파트너 Access Key"),
                field("secretKey", "Secret Key", true, true, "파트너 Secret Key"),
                field("jwtAlgorithm", "JWT 서명 알고리즘", false, true, "발급 명세 기준 HS256 또는 HS512"));
        return List.of(
                field("endpoint", "상품 조회 API 주소", false, true, "공식 제휴 API의 https 주소"),
                field("apiKey", "API Key", true, false, "발급받은 경우 입력"),
                field("accessToken", "Access Token", true, false, "발급받은 경우 입력"),
                field("clientId", "Client ID", true, false, "발급받은 경우 입력"),
                field("clientSecret", "Client Secret", true, false, "발급받은 경우 입력"),
                field("partnerCode", "업체·제휴 코드", false, false, "발급받은 경우 입력"),
                field("tokenEndpoint", "OAuth 토큰 발급 주소", false, false, "Client Credentials 방식인 경우 https 주소"),
                field("tokenAuthMethod", "OAuth 인증 방식", false, false, "BODY 또는 BASIC · 기본 BODY"),
                field("scope", "OAuth Scope", false, false, "공식 명세의 scope · 필요한 경우 입력"),
                field("requestMethod", "상품 조회 요청 방식", false, false, "GET 또는 POST_JSON · 기본 GET"),
                field("headers", "인증·요청 헤더 (JSON)", true, false, "예: {\"Authorization\":\"Bearer {accessToken}\"}"),
                field("queryParameters", "조회 파라미터 (JSON)", true, false, "예: {\"q\":\"{query}\",\"page\":\"{page}\"}"),
                field("requestBody", "조회 요청 본문 (JSON)", true, false, "POST_JSON일 때 명세에 맞는 JSON"),
                field("itemsPath", "상품 목록 경로 (JSON Pointer)", false, true, "예: /data/items · 최상위 배열은 /"),
                field("idPath", "상품 ID 경로", false, true, "예: /id"),
                field("namePath", "상품명 경로", false, true, "예: /name"),
                field("pricePath", "판매가 경로", false, true, "예: /price · 원화 정수"),
                field("urlPath", "상품 URL 경로", false, true, "예: /url"),
                field("imagePath", "이미지 URL 경로", false, false, "예: /imageUrl"),
                field("totalPath", "전체 상품수 경로", false, false, "예: /total"),
                field("successPath", "성공 코드 경로", false, false, "예: /code · 성공 코드가 있는 API는 등록"),
                field("successValue", "성공 코드 값", false, false, "예: 0000"));
    }

    private static CredentialField field(String key, String label, boolean secret, boolean required, String placeholder) {
        return new CredentialField(key, label, secret, required, placeholder);
    }
    public record CredentialField(String key, String label, boolean secret, boolean required, String placeholder) { }
}
