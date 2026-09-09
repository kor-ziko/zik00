package com.zik00.shop.service.product.url;

import com.zik00.shop.domain.search.DiscoveredProduct;
import com.zik00.shop.dto.product.ProductDetailResponse;
import com.zik00.shop.dto.product.ProductOptionResponse;
import com.zik00.shop.dto.product.url.ProductUrlResolveResponse;
import com.zik00.shop.service.product.extractor.ProductPageExtractor;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class ProductUrlImportService implements DisposableBean {
    private static final Duration REFRESH_COOLDOWN = Duration.ofMinutes(10);

    private final ProductPageExtractor productPageExtractor;
    private final UrlProductCatalog urlProductCatalog;
    private final ExecutorService refreshExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private final Set<String> refreshingProducts = ConcurrentHashMap.newKeySet();
    private final Map<String, Instant> nextRefreshAt = new ConcurrentHashMap<>();

    public ProductUrlImportService(
            ProductPageExtractor productPageExtractor,
            UrlProductCatalog urlProductCatalog
    ) {
        this.productPageExtractor = productPageExtractor;
        this.urlProductCatalog = urlProductCatalog;
    }

    public ProductUrlResolveResponse resolve(String rawUrl) {
        URI submittedUri = validateAndNormalize(rawUrl);
        URI uri = canonicalize(submittedUri);
        String sourceUrl = uri.toString();
        String productId = "URL-" + sha256(sourceUrl).substring(0, 20);
        Optional<ProductDetailResponse> currentDetail = urlProductCatalog.findDetail(productId)
                .filter(detail -> containsCompleteProductInformation(detail, uri.getHost()));
        if (currentDetail.isPresent()) {
            return new ProductUrlResolveResponse(productId);
        }
        Optional<ProductDetailResponse> backupDetail = currentDetail
                .or(() -> urlProductCatalog.findBackupDetail(productId)
                        .filter(detail -> containsCompleteProductInformation(detail, uri.getHost())))
                .or(() -> findLegacyDetail(submittedUri, uri, productId))
                .map(detail -> reidentify(detail, productId, sourceUrl));

        DiscoveredProduct product = new DiscoveredProduct(
                productId, uri.getHost(), "기타", "브랜드 정보 없음",
                0, null, "KRW", sourceUrl, "", null, 0,
                uri.getHost(), "", Map.of()
        );
        urlProductCatalog.saveProduct(product);

        if (backupDetail.isPresent()) {
            ProductDetailResponse cached = backupDetail.get();
            urlProductCatalog.saveDetail(cached);
            refreshInBackground(product, cached, uri.getHost());
            return new ProductUrlResolveResponse(productId);
        }

        ProductDetailResponse detail;
        try {
            detail = productPageExtractor.extract(product);
        } catch (RuntimeException exception) {
            if (backupDetail.isPresent()) {
                urlProductCatalog.saveDetail(backupDetail.get());
                return new ProductUrlResolveResponse(productId);
            }
            throw new IllegalStateException("상품 페이지 정보를 가져오지 못했습니다.", exception);
        }
        if (!containsCompleteProductInformation(detail, uri.getHost())) {
            if (backupDetail.isPresent()) {
                urlProductCatalog.saveDetail(backupDetail.get());
                return new ProductUrlResolveResponse(productId);
            }
            throw new IllegalStateException(
                    "이 URL의 상품 내용을 읽지 못했습니다. 원격 브라우저 설정 또는 사이트 접근 권한을 확인해 주세요."
            );
        }
        urlProductCatalog.saveDetail(detail);
        return new ProductUrlResolveResponse(productId);
    }

    private Optional<ProductDetailResponse> findLegacyDetail(URI submittedUri, URI canonicalUri, String currentProductId) {
        LinkedHashSet<String> sourceUrls = new LinkedHashSet<>();
        sourceUrls.add(submittedUri.toString());
        sourceUrls.add(legacyEncodedUrl(submittedUri));
        sourceUrls.add(legacyEncodedUrl(canonicalUri));
        for (String sourceUrl : sourceUrls) {
            String legacyProductId = "URL-" + sha256(sourceUrl).substring(0, 20);
            if (legacyProductId.equals(currentProductId)) continue;
            Optional<ProductDetailResponse> detail = urlProductCatalog.findDetail(legacyProductId)
                    .filter(value -> containsCompleteProductInformation(value, canonicalUri.getHost()))
                    .or(() -> urlProductCatalog.findBackupDetail(legacyProductId)
                            .filter(value -> containsCompleteProductInformation(value, canonicalUri.getHost())));
            if (detail.isPresent()) return detail;
        }
        return Optional.empty();
    }

    private String legacyEncodedUrl(URI uri) {
        try {
            return new URI(
                    uri.getScheme(), null, uri.getHost(), uri.getPort(), uri.getRawPath(), uri.getRawQuery(), null
            ).toString();
        } catch (Exception ignored) {
            return uri.toString();
        }
    }

    private ProductDetailResponse reidentify(ProductDetailResponse detail, String productId, String sourceUrl) {
        return new ProductDetailResponse(
                productId, sourceUrl, detail.name(), detail.category(), detail.price(), detail.originalPrice(),
                detail.image(), detail.images(), detail.brand(), detail.description(), detail.currency(),
                detail.domesticShippingFee(), detail.domesticShippingFeeEstimated(), detail.weightGrams(), detail.rating(),
                detail.reviewCount(), normalizeCachedOptions(detail.options()), detail.variants(), detail.tags()
        );
    }

    private List<ProductOptionResponse> normalizeCachedOptions(List<ProductOptionResponse> options) {
        if (options == null || options.isEmpty()) return List.of();
        Map<String, LinkedHashSet<String>> valuesByType = new LinkedHashMap<>();
        for (ProductOptionResponse option : options) {
            if (option == null || option.values() == null) continue;
            for (String rawValue : option.values()) {
                String value = rawValue == null ? "" : rawValue.strip();
                if (value.isBlank() || value.equals("전체")) continue;
                String type = option.optionType() == null ? "" : option.optionType().strip();
                if (value.contains("보증") || value.equals("선택안함")) type = "보증 서비스";
                else if (type.matches("상품 옵션(?: \\d+)?")) type = "상품 옵션";
                if (type.isBlank()) type = "상품 옵션";
                valuesByType.computeIfAbsent(type, ignored -> new LinkedHashSet<>()).add(value);
            }
        }
        return valuesByType.entrySet().stream()
                .filter(entry -> !entry.getValue().isEmpty())
                .map(entry -> new ProductOptionResponse(entry.getKey(), new ArrayList<>(entry.getValue())))
                .toList();
    }

    private void refreshInBackground(DiscoveredProduct product, ProductDetailResponse cached, String fallbackName) {
        Instant now = Instant.now();
        if (nextRefreshAt.getOrDefault(product.productId(), Instant.EPOCH).isAfter(now)
                || !refreshingProducts.add(product.productId())) return;
        nextRefreshAt.put(product.productId(), now.plus(REFRESH_COOLDOWN));
        refreshExecutor.submit(() -> {
            ProductDetailResponse best = cached;
            try {
                ProductDetailResponse refreshed = productPageExtractor.extract(product);
                if (containsProductInformation(refreshed, fallbackName)) {
                    urlProductCatalog.saveDetail(mergeDetails(best, refreshed));
                }
            } catch (RuntimeException ignored) {
                // The cached product remains available when the source temporarily blocks access.
            } finally {
                refreshingProducts.remove(product.productId());
            }
        });
    }

    private ProductDetailResponse mergeDetails(ProductDetailResponse cached, ProductDetailResponse refreshed) {
        return new ProductDetailResponse(
                refreshed.id(), refreshed.sourceUrl(), refreshed.name(), refreshed.category(),
                refreshed.price() > 0 ? refreshed.price() : cached.price(),
                refreshed.originalPrice() != null ? refreshed.originalPrice() : cached.originalPrice(),
                refreshed.image(), refreshed.images(), refreshed.brand(), refreshed.description(),
                refreshed.currency() == null || refreshed.currency().isBlank() ? cached.currency() : refreshed.currency(),
                refreshed.domesticShippingFee(), refreshed.domesticShippingFeeEstimated(),
                refreshed.weightGrams() != null ? refreshed.weightGrams() : cached.weightGrams(), refreshed.rating(),
                refreshed.reviewCount(), normalizeCachedOptions(refreshed.options()), refreshed.variants(), refreshed.tags()
        );
    }

    private URI validateAndNormalize(String value) {
        try {
            URI uri = URI.create(value == null ? "" : value.strip());
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!("http".equals(scheme) || "https".equals(scheme)) || uri.getHost() == null
                    || uri.getUserInfo() != null || (uri.getPort() != -1 && uri.getPort() != 80 && uri.getPort() != 443)) {
                throw new IllegalArgumentException("http 또는 https 상품 URL을 입력해 주세요.");
            }
            for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                        || address.isSiteLocalAddress() || address.isMulticastAddress()) {
                    throw new IllegalArgumentException("내부 네트워크 주소는 사용할 수 없습니다.");
                }
            }
            String path = uri.getRawPath() == null || uri.getRawPath().isBlank() ? "/" : uri.getRawPath();
            String authority = uri.getHost().toLowerCase(Locale.ROOT)
                    + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
            return URI.create(scheme + "://" + authority + path
                    + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery()));
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("확인할 수 없는 상품 URL입니다.", exception);
        }
    }

    private boolean containsProductInformation(ProductDetailResponse detail, String fallbackName) {
        String name = detail.name() == null ? "" : detail.name().strip();
        String normalizedName = name.toLowerCase(Locale.ROOT);
        boolean blocked = normalizedName.contains("access denied") || normalizedName.contains("forbidden")
                || normalizedName.contains("captcha") || normalizedName.contains("접근이 거부")
                || normalizedName.contains("에러페이지") || normalizedName.contains("시스템오류")
                || normalizedName.contains("시스템 오류") || normalizedName.contains("일시적인 오류")
                || normalizedName.contains("system error") || normalizedName.contains("error page");
        boolean hasRealName = !name.isBlank() && !name.equalsIgnoreCase(fallbackName);
        boolean hasDescription = detail.description() != null && !detail.description().isBlank();
        return !blocked && (detail.price() > 0 || hasRealName || hasDescription);
    }

    private URI canonicalize(URI uri) {
        String rawQuery = uri.getRawQuery();
        if (rawQuery == null || rawQuery.isBlank()) return uri;
        List<String> retained = new ArrayList<>();
        for (String parameter : rawQuery.split("&")) {
            String rawName = parameter.contains("=") ? parameter.substring(0, parameter.indexOf('=')) : parameter;
            String name = rawName.toLowerCase(Locale.ROOT);
            if (name.startsWith("utm_") || name.equals("fbclid") || name.equals("sourcetype")
                    || name.equals("searchid") || name.equals("clickeventid") || name.equals("napm")) continue;
            retained.add(parameter);
        }
        String query = String.join("&", retained);
        String authority = uri.getHost().toLowerCase(Locale.ROOT)
                + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
        return URI.create(uri.getScheme() + "://" + authority + uri.getRawPath()
                + (query.isBlank() ? "" : "?" + query));
    }

    private boolean containsCompleteProductInformation(ProductDetailResponse detail, String fallbackName) {
        boolean hasImage = detail.image() != null && !detail.image().isBlank()
                || detail.images() != null && !detail.images().isEmpty();
        return detail.price() > 0 && hasImage && containsProductInformation(detail, fallbackName);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("상품 URL 식별자를 만들 수 없습니다.", exception);
        }
    }

    @Override
    public void destroy() {
        refreshExecutor.close();
    }
}
