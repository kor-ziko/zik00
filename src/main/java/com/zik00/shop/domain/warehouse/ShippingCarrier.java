package com.zik00.shop.domain.warehouse;

public enum ShippingCarrier {
    CJ("CJ대한통운"), HANJIN("한진택배"), LOTTE("롯데택배"), KOREA_POST("우체국택배"),
    LOGEN("로젠택배"), KYUNG_DONG("경동택배"), DAE_SHIN("대신택배"),
    CU("CU 편의점택배"), GS("GS 편의점택배"), EMS("EMS"), DHL("DHL"),
    FEDEX("FedEx"), UPS("UPS"), YAMATO("야마토운수"), SAGAWA("사가와"),
    JAPAN_POST("일본우편"), OTHER("기타");

    private final String label;
    ShippingCarrier(String label) { this.label = label; }
    public String label() { return label; }
}
