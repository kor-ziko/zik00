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
    PAYPAY("P354", "PayPay", "PayPay 앱 또는 계정으로 결제");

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

    public static Optional<EximbayPaymentMethod> fromCode(String code) {
        if (code == null) return Optional.empty();
        return Arrays.stream(values()).filter(method -> method.code.equalsIgnoreCase(code.strip())).findFirst();
    }
}
