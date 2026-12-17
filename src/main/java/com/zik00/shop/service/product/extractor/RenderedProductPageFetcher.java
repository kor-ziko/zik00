package com.zik00.shop.service.product.extractor;

import java.util.Optional;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

/** Optional server-side rendering of supported public product pages; never purchases. */
@Component
public class RenderedProductPageFetcher {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.integrations.IntegrationProperties settings;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.integrations.ProviderHttpClient http;
    public RenderedProductPageFetcher() { }
    public RenderedProductPageFetcher(boolean ignored) { }
    public Optional<Document> fetch(String sourceUrl) {
        if(settings==null||!settings.renderingConfigured()||http==null)return Optional.empty();
        try {
            com.zik00.shop.service.discovery.ShopRegion.of(sourceUrl);
            com.zik00.shop.service.security.SafeWebReader.validate(sourceUrl);
            String endpoint=settings.getBrowserlessUrl()+"?token="+java.net.URLEncoder.encode(settings.getBrowserlessToken(),java.nio.charset.StandardCharsets.UTF_8);
            String html=http.call(endpoint,java.util.Map.of(),java.util.Map.of("url",sourceUrl,"gotoOptions",java.util.Map.of("waitUntil","networkidle2","timeout",15000)),settings.getDailyRequestLimit());
            return Optional.of(org.jsoup.Jsoup.parse(html,sourceUrl));
        }catch(RuntimeException unavailable){return Optional.empty();}
    }
}
