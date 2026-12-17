package com.zik00.shop.service.payment;

import java.util.Arrays;
import java.util.Optional;

public enum EximbayPaymentMethod {
    CARD("P000", "신용·체크카드", "Visa, Mastercard, JCB, AMEX 등"),
    PAYPAL("P001", "PayPal", "PayPal 계정으로 결제"),
    UNIONPAY("P002", "UnionPay", "UnionPay 계정 또는 카드로 결제"),
    ALIPAY_PLUS("P003", "Alipay+", "Alipay+ 지원 지갑으로 결제"),
    ECONTEXT("P006", "일본 편의점 결제", "일본 편의점 또는 인터넷뱅킹 결제"),
    NAVER_PAY("P015", "Naver Pay", "네이버페이 카드 또는 포인트 결제"),
    WECHAT_PC("P141", "WeChat Pay (PC)", "PC용 WeChat Pay"),
    WECHAT_MOBILE("P142", "WeChat Pay (Mobile)", "모바일용 WeChat Pay"),
    WECHAT_OA("P143", "WeChat Pay (OA)", "WeChat 공식 계정 결제"),
    WECHAT_MINI("P144", "WeChat Pay (Mini)", "WeChat 미니프로그램 결제"),
    ALIPAY_CN("P174", "Alipay China", "중국 Alipay 결제"),
    TRUEMONEY("P175", "TrueMoney", "TrueMoney 지갑으로 결제"),
    DANA("P176", "DANA", "DANA 지갑으로 결제"),
    ALIPAY_HK("P177", "AlipayHK", "홍콩 Alipay 결제"),
    TOUCH_N_GO("P178", "Touch 'n Go", "Touch 'n Go eWallet 결제"),
    GCASH("P179", "GCash", "GCash 지갑으로 결제"),
    KLARNA("P197", "Klarna", "Klarna 결제"),
    APPLE_PAY("P198", "Apple Pay", "Apple Pay에 등록된 카드로 결제"),
    SAMSUNG_PAY("P199", "Samsung Pay", "Samsung Pay로 결제"),
    KAKAO_PAY("P302", "Kakao Pay", "카카오페이로 결제"),
    TOSS("P303", "Toss", "토스로 결제"),
    PAYCO("P304", "PAYCO", "PAYCO로 결제"),
    OVERSEAS_VIRTUAL_ACCOUNT("P310", "해외 가상계좌", "해외 가상계좌 결제"),
    GRABPAY_MY("P350", "GrabPay (Malaysia)", "말레이시아 GrabPay 결제"),
    GRABPAY_SG("P351", "GrabPay (Singapore)", "싱가포르 GrabPay 결제"),
    SHOPEEPAY_TH("P352", "ShopeePay (Thailand)", "태국 ShopeePay 결제"),
    JKOPAY("P353", "JKOPAY", "대만 JKOPAY 결제"),
    PAYPAY("P354", "PayPay", "PayPay 앱 또는 계정으로 결제"),
    VISA("P101", "Visa", "해외 카드 브랜드 지정"),
    MASTERCARD("P102", "Mastercard", "해외 카드 브랜드 지정"),
    AMEX("P103", "American Express", "해외 카드 브랜드 지정"),
    JCB("P104", "JCB", "해외 카드 브랜드 지정"),
    DINERS("P106", "Diners Club", "해외 카드 브랜드 지정"),
    DISCOVER("P107", "Discover", "해외 카드 브랜드 지정"),
    MIR("P108", "Mir", "국가·카드망·계약 지원 여부 추가 확인"),
    UNIONPAY_CARD("P109", "UnionPay 카드", "해외 카드 브랜드 지정"),
    BC("P110", "BC카드", "국내 카드사 지정"),
    KB("P111", "KB국민카드", "국내 카드사 지정"),
    HANA("P112", "하나카드", "국내 카드사 지정"),
    SAMSUNG_CARD("P113", "삼성카드", "국내 카드사 지정"),
    SHINHAN("P114", "신한카드", "국내 카드사 지정"),
    HYUNDAI("P115", "현대카드", "국내 카드사 지정"),
    LOTTE("P116", "롯데카드", "국내 카드사 지정"),
    NH("P117", "NH농협카드", "국내 카드사 지정"),
    CITI("P119", "씨티카드", "국내 카드사 지정"),
    WOORI("P120", "우리카드", "국내 카드사 지정"),
    SUHYUP("P121", "수협카드", "국내 카드사 지정"),
    JEJU("P122", "제주카드", "국내 카드사 지정"),
    JB("P123", "전북카드", "국내 카드사 지정"),
    GWANGJU("P124", "광주카드", "국내 카드사 지정"),
    KAKAO_BANK("P125", "카카오뱅크 카드", "국내 카드사 지정"),
    K_BANK("P126", "케이뱅크 카드", "국내 카드사 지정"),
    MIRAE("P127", "미래에셋 카드", "국내 카드사 지정"),
    KONA("P128", "코나카드", "국내 카드사 지정"),
    TOSS_CARD("P129", "토스카드", "국내 카드사 지정"),
    CHAI("P130", "차이카드", "국내 카드사 지정"),
    BANKPAY("P301", "실시간 계좌이체", "Bankpay 계좌이체"),
    VIRTUAL_ACCOUNT("P305", "국내 가상계좌", "국내 가상계좌 입금"),
    NAVER_CARD("P307", "네이버페이 카드", "카드 결제"),
    NAVER_POINT("P308", "네이버페이 포인트", "포인트 결제"),
    ALIPAY_MINI("P195", "Alipay+ Mini", "미니프로그램·지원 지갑 및 국가 확인 필요"),
    APPLE_VISA("P091", "Apple Pay · Visa", "등록 카드 브랜드 지정"),
    APPLE_MASTER("P092", "Apple Pay · Mastercard", "등록 카드 브랜드 지정"),
    APPLE_AMEX("P093", "Apple Pay · AMEX", "등록 카드 브랜드 지정"),
    APPLE_JCB("P094", "Apple Pay · JCB", "등록 카드 브랜드 지정"),
    APPLE_UNION("P095", "Apple Pay · UnionPay", "등록 카드 브랜드 지정"),
    SAMSUNG_VISA("P096", "Samsung Pay · Visa", "등록 카드 브랜드 지정"),
    SAMSUNG_MASTER("P097", "Samsung Pay · Mastercard", "등록 카드 브랜드 지정"),
    SAMSUNG_AMEX("P098", "Samsung Pay · AMEX", "등록 카드 브랜드 지정"),
    UNIFIPAY("P300", "Unifipay", "국가·통화·계약 지원 여부 추가 확인");

    private final String code;
    private final String label;
    private final String description;

    EximbayPaymentMethod(String code, String label, String description) {
        this.code = code;
        this.label = label;
        this.description = description;
    }

    public String code() { return code; }
    public String label() { return label; }
    public String description() { return description; }

    /** Country associations are catalogue organization, never proof of merchant approval. */
    public java.util.Set<String> countries() {
        if (code.matches("P1(?:1[0-79]|2[0-9]|30)") || java.util.Set.of("P015","P301","P302","P303","P304","P305","P307","P308").contains(code)) return java.util.Set.of("KR");
        return switch (code) {
            case "P006", "P354" -> java.util.Set.of("JP");
            case "P141", "P142", "P143", "P144", "P174" -> java.util.Set.of("CN");
            case "P175", "P352" -> java.util.Set.of("TH");
            case "P176" -> java.util.Set.of("ID");
            case "P177" -> java.util.Set.of("HK");
            case "P178", "P350" -> java.util.Set.of("MY");
            case "P179" -> java.util.Set.of("PH");
            case "P351" -> java.util.Set.of("SG");
            case "P353" -> java.util.Set.of("TW");
            case "P108" -> java.util.Set.of("RU");
            default -> java.util.Set.of();
        };
    }

    public boolean availableForCountry(String country) {
        return countries().isEmpty() || countries().contains(country.toUpperCase(java.util.Locale.ROOT));
    }

    public String category() {
        if (java.util.Set.of("P003","P195","P197","P300","P310").contains(code)) return "국가·통화 추가 확인";
        if (!countries().isEmpty()) return "국가별 결제수단";
        return "공통 카드·해외 결제";
    }

    public static Optional<EximbayPaymentMethod> fromCode(String code) {
        if (code == null) return Optional.empty();
        return Arrays.stream(values()).filter(method -> method.code.equalsIgnoreCase(code.strip())).findFirst();
    }
}
