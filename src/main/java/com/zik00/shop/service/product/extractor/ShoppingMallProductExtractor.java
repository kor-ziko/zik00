package com.zik00.shop.service.product.extractor;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class ShoppingMallProductExtractor {

    ExtractedProductMetadata extract(Document document, String sourceUrl) {
        String host = host(sourceUrl);
        MallSelectors selectors = selectors(host);
        if (selectors == null) return ExtractedProductMetadata.empty();

        String name = firstText(document, selectors.nameSelectors());
        String brand = firstText(document, selectors.brandSelectors());
        if (brand.length() > 80) brand = "";
        String description = meta(document, "og:description");
        Long price = firstPositive(
                firstPrice(document, selectors.priceSelectors()),
                embeddedPrice(document, host, false)
        );
        Long originalPrice = firstPositive(
                firstPrice(document, selectors.originalPriceSelectors()),
                embeddedPrice(document, host, true)
        );
        List<String> images = images(document, selectors.imageSelectors());
        List<ExtractedProductOption> options = options(document);

        return new ExtractedProductMetadata(
                name, brand, description, price, originalPrice, host.endsWith("qoo10.jp")||host.endsWith("rakuten.co.jp")||host.endsWith("amazon.co.jp")?"JPY":"KRW", null, null,
                images.isEmpty() ? "" : images.getFirst(), images, options, List.of()
        );
    }

    boolean supports(String sourceUrl) {
        return selectors(host(sourceUrl)) != null;
    }

    private MallSelectors selectors(String host) {
        if (host.equals("qoo10.jp")||host.endsWith(".qoo10.jp")) return new MallSelectors(
                "#goods_name, #goods_name_header, .goods_name, h1, meta[property=og:title]",
                ".brand_name, .brand-name, [itemprop=brand]",
                "#goods_price, #price_real, .price_real, [itemprop=price], meta[property=product:price:amount]",
                ".price_original, .price_org, del", "meta[property=og:image], #goods_img, .goods_img img");
        if (host.equals("rakuten.co.jp")||host.endsWith(".rakuten.co.jp")) return new MallSelectors(
                "#item_name, .item_name, .normal_reserve_item_name, h1, meta[property=og:title]",
                "[itemprop=brand], .brand-name", "[itemprop=price], meta[property=product:price:amount], .price2, .price",
                ".original-price, del", "meta[property=og:image], .rakutenLimitedId_ImageMain1-3 img");
        if (host.equals("amazon.co.jp")||host.endsWith(".amazon.co.jp")) return new MallSelectors(
                "#productTitle, h1, meta[property=og:title]", "#bylineInfo, [itemprop=brand]",
                "#corePrice_feature_div .a-offscreen, #priceblock_ourprice, #priceblock_dealprice, [itemprop=price]",
                ".a-text-price .a-offscreen, del", "#landingImage, #imgBlkFront, meta[property=og:image]");
        if (host.endsWith("gmarket.co.kr")) {
            return new MallSelectors(
                    "#itemNm, meta[property=og:title], h1.itemtit",
                    "#brandName, .brand-name, [class*=brand]",
                    "#sellprc, input[name=sellprc], #item_price, .price_real, .price_innerwrap .price_real, [itemprop=price]",
                    "#org_price, .price_original, del",
                    "meta[property=og:image], .viewer img, .thumb-gallery img"
            );
        }
        if (host.endsWith("11st.co.kr")) {
            return new MallSelectors(
                    "meta[property=og:title], h1, .title, .c_product_info_title",
                    "[class*=brand], [class*=seller]",
                    "meta[property=product:price:amount], #finalDscPrc, .price, .c_product_price, [itemprop=price]",
                    ".price_original, .price_org, del",
                    "meta[property=og:image], [class*=gallery] img, [class*=thumb] img"
            );
        }
        if (host.endsWith("naver.com")) {
            return new MallSelectors(
                    "meta[property=og:title], h1, [class*=product_name], [class*=ProductName]",
                    "meta[property=product:brand], [data-testid*=brand], [class*=brandName], [class*=brand_name]",
                    "meta[property=product:price:amount], meta[property=og:price:amount], [itemprop=price], "
                            + "[class*=lowestPrice], [class*=sale_price], [class*=salePrice], [class*=price_num], "
                            + "[class*=priceValue], [data-testid*=price]",
                    "[class*=original_price], [class*=originalPrice], [class*=discount_price] del, del",
                    "meta[property=og:image], [class*=product] img, [class*=gallery] img"
            );
        }
        if (host.endsWith("coupang.com")) {
            return new MallSelectors(
                    "meta[property=og:title], h1.prod-buy-header__title, .prod-buy-header__title",
                    ".prod-brand-name, [class*=brand]",
                    "meta[property=product:price:amount], meta[property=og:price:amount], "
                            + ".prod-coupon-price .total-price, .prod-sale-price .total-price, .total-price, "
                            + "[class*=final-price], [class*=sale-price], [class*=price-value], "
                            + "[class*=priceValue], [data-testid*=price], [itemprop=price]",
                    ".origin-price, .base-price, [class*=original-price], [class*=originalPrice], del",
                    "meta[property=og:image], .prod-image__detail img, .prod-image__item img"
            );
        }
        return null;
    }

    private List<ExtractedProductOption> options(Document document) {
        Map<String, LinkedHashSet<String>> valuesByType = new LinkedHashMap<>();
        int sequence = 0;
        for (Element select : document.select("select")) {
            String type = optionType(select, ++sequence);
            for (Element option : select.select("option")) {
                String value = clean(option.text());
                if (option.hasAttr("disabled") || placeholder(value)) continue;
                valuesByType.computeIfAbsent(type, ignored -> new LinkedHashSet<>()).add(stripPrice(value));
            }
        }
        for (Element control : document.select("input[type=radio], [role=radio], [role=option]")) {
            String value = first(
                    control.attr("aria-label"),
                    control.id().isBlank() ? "" : text(document.selectFirst("label[for='" + control.id() + "']")),
                    text(control.closest("label")), control.attr("value"), control.text()
            );
            if (placeholder(value) || ignoredRadioValue(value) || value.length() > 80) continue;
            String type = radioOptionType(control, value);
            valuesByType.computeIfAbsent(type, ignored -> new LinkedHashSet<>()).add(stripPrice(value));
        }
        return valuesByType.entrySet().stream()
                .filter(entry -> !entry.getValue().isEmpty())
                .limit(5)
                .map(entry -> new ExtractedProductOption(entry.getKey(), entry.getValue().stream().limit(30).toList()))
                .toList();
    }

    private String optionType(Element control, int sequence) {
        String type = first(control.attr("data-option-name"), control.attr("title"), control.attr("aria-label"));
        if (type.isBlank() && !control.id().isBlank()) {
            type = text(control.ownerDocument().selectFirst("label[for='" + control.id() + "']"));
        }
        if (type.isBlank()) type = first(text(control.closest("fieldset") == null
                ? null : control.closest("fieldset").selectFirst("legend")), "상품 옵션 " + sequence);
        type = type.replaceAll("선택(?:하세요|해 주세요|하기)?|[:*]", "").strip();
        if (type.matches(".*(?:사이즈|SIZE|size).*")) return "사이즈";
        if (type.matches(".*(?:색상|컬러|COLOR|color).*")) return "색상";
        return type.isBlank() ? "상품 옵션 " + sequence : type;
    }

    private String radioOptionType(Element control, String value) {
        if (value.contains("보증") || value.equals("선택안함")) return "보증 서비스";
        String type = first(control.attr("data-option-name"), control.attr("title"));
        Element fieldset = control.closest("fieldset");
        if (type.isBlank() && fieldset != null) type = text(fieldset.selectFirst("legend"));
        if (type.isBlank()) {
            String name = clean(control.attr("name"));
            if (!name.isBlank() && name.length() <= 40 && !name.matches(".*[0-9a-fA-F]{12,}.*")) type = name;
        }
        type = type.replaceAll("선택(?:하세요|해 주세요|하기)?|[:*]", "").strip();
        if (type.matches(".*(?:사이즈|SIZE|size).*")) return "사이즈";
        if (type.matches(".*(?:색상|컬러|COLOR|color).*")) return "색상";
        return type.isBlank() ? "상품 옵션" : type;
    }

    private boolean ignoredRadioValue(String value) {
        String normalized = clean(value).toLowerCase(Locale.ROOT);
        return normalized.equals("전체") || normalized.matches("(?:포토|동영상|추천순|최신순|평점.*순)(?:\\(\\d+\\))?");
    }

    private Long firstPrice(Document document, String selectors) {
        for (Element element : document.select(selectors)) {
            String value = first(element.attr("content"), element.attr("value"), element.attr("data-price"), element.text());
            Long price = number(value);
            if (price != null && price > 0) return price;
        }
        return null;
    }

    private Long embeddedPrice(Document document, String host, boolean original) {
        List<String> keys;
        if (host.endsWith("coupang.com")) {
            keys = original
                    ? List.of("originalPrice", "originalSalePrice", "listPrice", "basePrice")
                    : List.of("finalPrice", "discountedPrice", "couponPrice", "salePrice", "priceValue", "productPrice");
        } else if (host.endsWith("naver.com")) {
            keys = original
                    ? List.of("originalPrice", "mobileLowPrice", "highPrice")
                    : List.of("discountedSalePrice", "salePrice", "lowPrice", "discountedPrice", "priceValue");
        } else {
            return null;
        }

        String scripts = document.select("script").stream()
                .map(Element::data)
                .filter(value -> value != null && !value.isBlank())
                .reduce("", (left, right) -> left + '\n' + right);
        for (String key : keys) {
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                    "(?:\\\"|\")" + java.util.regex.Pattern.quote(key)
                            + "(?:\\\"|\")\\s*:\\s*(?:\\\"|\")?([0-9][0-9,]{2,})(?:\\\"|\")?",
                    java.util.regex.Pattern.CASE_INSENSITIVE
            );
            java.util.regex.Matcher matcher = pattern.matcher(scripts);
            while (matcher.find()) {
                Long value = number(matcher.group(1));
                if (value != null && value >= 100 && value <= 1_000_000_000L) return value;
            }
        }
        return null;
    }

    private Long firstPositive(Long... values) {
        for (Long value : values) if (value != null && value > 0) return value;
        return null;
    }

    private String firstText(Document document, String selectors) {
        for (Element element : document.select(selectors)) {
            String value = first(element.attr("content"), element.attr("value"), element.text());
            if (!value.isBlank()) return value;
        }
        return "";
    }

    private List<String> images(Document document, String selectors) {
        LinkedHashSet<String> values = new LinkedHashSet<>();
        for (Element element : document.select(selectors)) {
            String value = first(element.attr("content"), element.attr("data-src"), element.attr("src"));
            if (!value.isBlank() && !value.startsWith("data:")) values.add(value);
        }
        return values.stream().limit(20).toList();
    }

    private String meta(Document document, String property) {
        Element element = document.selectFirst("meta[property='" + property + "'], meta[name='" + property + "']");
        return element == null ? "" : clean(element.attr("content"));
    }

    private String host(String sourceUrl) {
        try {
            String host = URI.create(sourceUrl).getHost();
            return host == null ? "" : host.toLowerCase(Locale.ROOT);
        } catch (Exception ignored) {
            return "";
        }
    }

    private Long number(String value) {
        if (value == null || value.isBlank()) return null;
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(?:₩|KRW)?\\s*([0-9][0-9,]*)\\s*(?:원|KRW)?", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(value);
        Long best = null;
        while (matcher.find()) {
            String digits = matcher.group(1).replace(",", "");
            if (digits.length() < 3) continue;
            try {
                long parsed = Long.parseLong(digits);
                if (best == null || parsed > best) best = parsed;
            } catch (NumberFormatException ignored) {
                // Continue with the next visible price candidate.
            }
        }
        return best;
    }

    private boolean placeholder(String value) {
        String normalized = clean(value).toLowerCase(Locale.ROOT);
        return normalized.isBlank() || normalized.equals("0")
                || normalized.matches(".*(?:선택.*(?:주세요|하세요)|옵션을? 선택|please select|choose).*" )
                || normalized.matches(".*(?:배송 국가|배송 지역|select country|shipping to).*" );
    }

    private String stripPrice(String value) {
        return clean(value).replaceFirst("\\s*/?\\s*\\+?\\s*[0-9][0-9,]*\\s*원.*$", "").strip();
    }

    private String first(String... values) {
        for (String value : values) if (value != null && !value.isBlank()) return clean(value);
        return "";
    }

    private String text(Element element) {
        return element == null ? "" : clean(element.text());
    }

    private String clean(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").strip();
    }

    private record MallSelectors(
            String nameSelectors,
            String brandSelectors,
            String priceSelectors,
            String originalPriceSelectors,
            String imageSelectors
    ) {}
}
