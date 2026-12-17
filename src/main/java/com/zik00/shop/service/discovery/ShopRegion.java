package com.zik00.shop.service.discovery;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

public record ShopRegion(String country, String mall, String currency) {
    private static final Map<String,String> KR = new LinkedHashMap<>(Map.ofEntries(
            Map.entry("store.kakao.com","카카오톡딜"), Map.entry("shopping.kakao.com","카카오톡딜"), Map.entry("musinsa.com","MUSINSA"), Map.entry("11st.co.kr","11번가"), Map.entry("kream.co.kr","KREAM"),
            Map.entry("ssg.com","SSG"), Map.entry("bunjang.co.kr","번개장터"), Map.entry("joongna.com","중고나라"),
            Map.entry("lotteon.com","롯데온"), Map.entry("oliveyoung.co.kr","OLIVE YOUNG"), Map.entry("ktown4u.com","ktown4u"),
            Map.entry("lotteimall.com","롯데홈쇼핑"), Map.entry("naver.com","NAVER"), Map.entry("coupang.com","Coupang"), Map.entry("gmarket.co.kr","Gmarket")));
    private static final Map<String,String> JP = Map.of("qoo10.jp","Qoo10", "rakuten.co.jp","Rakuten", "amazon.co.jp","Amazon Japan");
    public static ShopRegion of(String source) {
        URI uri;
        try { uri = URI.create(source.strip()); } catch (Exception invalid) { throw new IllegalArgumentException("有効な商品URLを入力してください。 / 올바른 상품 URL을 입력해 주세요."); }
        if (uri.getHost() == null || uri.getUserInfo() != null || !java.util.Set.of("http","https").contains(uri.getScheme())) throw new IllegalArgumentException("商品URLを確認してください。 / 상품 URL을 확인해 주세요.");
        if (uri.getPort()!=-1 && uri.getPort()!=80 && uri.getPort()!=443) throw new IllegalArgumentException("公開ショップの商品URLを入力してください。");
        String host = uri.getHost().toLowerCase(java.util.Locale.ROOT);
        for (var pair : KR.entrySet()) if (host.equals(pair.getKey()) || host.endsWith("."+pair.getKey())) return new ShopRegion("KR",pair.getValue(),"KRW");
        for (var pair : JP.entrySet()) if (host.equals(pair.getKey()) || host.endsWith("."+pair.getKey())) return new ShopRegion("JP",pair.getValue(),"JPY");
        throw new IllegalArgumentException("対応する韓国・日本のショップURLを入力してください。 / 지원하는 한국·일본 쇼핑몰의 상품 URL을 입력해 주세요.");
    }
}
