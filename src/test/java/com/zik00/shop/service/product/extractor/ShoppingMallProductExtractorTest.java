package com.zik00.shop.service.product.extractor;

import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ShoppingMallProductExtractorTest {

    private final ShoppingMallProductExtractor extractor = new ShoppingMallProductExtractor();

    @Test
    void extractsGmarketPriceAndOptionsFromRenderedMarkup() {
        var document = Jsoup.parse("""
                <html><head>
                  <meta property="og:title" content="G마켓 운동화">
                  <meta property="og:image" content="https://image.example/gmarket.jpg">
                </head><body>
                  <input id="itemNm" value="G마켓 운동화">
                  <input id="sellprc" value="56,900">
                  <label for="size">사이즈</label>
                  <select id="size"><option>옵션을 선택하세요</option><option>235</option><option>240 / +3,000원</option></select>
                </body></html>
                """, "https://item.gmarket.co.kr/Item?goodscode=123");

        ExtractedProductMetadata result = extractor.extract(document, document.baseUri());

        assertThat(result.name()).isEqualTo("G마켓 운동화");
        assertThat(result.price()).isEqualTo(56_900L);
        assertThat(result.options()).singleElement().satisfies(option -> {
            assertThat(option.optionType()).isEqualTo("사이즈");
            assertThat(option.values()).containsExactly("235", "240");
        });
    }

    @Test
    void extractsNaverAndCoupangProductMetadataWhenPageIsAccessible() {
        var naver = Jsoup.parse("""
                <meta property="og:title" content="네이버 상품">
                <meta property="product:price:amount" content="129000">
                <meta property="og:image" content="https://image.example/naver.jpg">
                """, "https://smartstore.naver.com/store/products/1");
        var coupang = Jsoup.parse("""
                <meta property="og:title" content="쿠팡 상품">
                <div class="prod-sale-price"><strong class="total-price">68,000원</strong></div>
                <meta property="og:image" content="https://image.example/coupang.jpg">
                """, "https://www.coupang.com/vp/products/1");

        assertThat(extractor.extract(naver, naver.baseUri()).price()).isEqualTo(129_000L);
        assertThat(extractor.extract(coupang, coupang.baseUri()).price()).isEqualTo(68_000L);
    }

    @Test
    void ignoresNaverLayoutTextThatOnlyLooksLikeABrandField() {
        var naver = Jsoup.parse("""
                <meta property="og:title" content="네이버 상품">
                <meta property="product:price:amount" content="129000">
                <meta property="og:image" content="https://image.example/naver.jpg">
                <div class="brandStoreLayout">로그인 내정보 알림 전체상품 상품정보 리뷰 판매자정보 추천상품</div>
                """, "https://brand.naver.com/store/products/1");

        assertThat(extractor.extract(naver, naver.baseUri()).brand()).isBlank();
    }

    @Test
    void extractsPricesFromCoupangAndNaverEmbeddedState() {
        var coupang = Jsoup.parse("""
                <meta property="og:title" content="쿠팡 내장 데이터 상품">
                <meta property="og:image" content="https://image.example/coupang-state.jpg">
                <script>window.__PRODUCT__ = {"salePrice":56900,"originalPrice":75500};</script>
                """, "https://www.coupang.com/vp/products/2");
        var naver = Jsoup.parse("""
                <meta property="og:title" content="네이버 내장 데이터 상품">
                <meta property="og:image" content="https://image.example/naver-state.jpg">
                <script>window.__STATE__ = {\"discountedSalePrice\":\"129000\",\"originalPrice\":\"149000\"};</script>
                """, "https://smartstore.naver.com/store/products/2");

        ExtractedProductMetadata coupangResult = extractor.extract(coupang, coupang.baseUri());
        ExtractedProductMetadata naverResult = extractor.extract(naver, naver.baseUri());

        assertThat(coupangResult.price()).isEqualTo(56_900L);
        assertThat(coupangResult.originalPrice()).isEqualTo(75_500L);
        assertThat(naverResult.price()).isEqualTo(129_000L);
        assertThat(naverResult.originalPrice()).isEqualTo(149_000L);
    }

    @Test
    void groupsCoupangWarrantyRadioItemsIntoOneOption() {
        var coupang = Jsoup.parse("""
                <meta property="og:title" content="쿠팡 김치냉장고">
                <meta property="product:price:amount" content="389000">
                <label><input type="radio" aria-label="전체">전체</label>
                <label><input type="radio" aria-label="선택안함">선택안함</label>
                <label><input type="radio" aria-label="무상보증연장 3년 30만원 한도">무상보증연장 3년 30만원 한도</label>
                <label><input type="radio" aria-label="무상보증연장 3년 50만원 한도">무상보증연장 3년 50만원 한도</label>
                """, "https://www.coupang.com/vp/products/9050908482");

        ExtractedProductMetadata result = extractor.extract(coupang, coupang.baseUri());

        assertThat(result.options()).singleElement().satisfies(option -> {
            assertThat(option.optionType()).isEqualTo("보증 서비스");
            assertThat(option.values()).containsExactly(
                    "선택안함", "무상보증연장 3년 30만원 한도", "무상보증연장 3년 50만원 한도"
            );
        });
    }
}
