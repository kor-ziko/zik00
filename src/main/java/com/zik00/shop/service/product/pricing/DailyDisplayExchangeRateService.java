package com.zik00.shop.service.product.pricing;

import com.zik00.shop.dto.product.pricing.DisplayExchangeRatesResponse;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

@Service
public class DailyDisplayExchangeRateService {
    private static final Logger log = LoggerFactory.getLogger(DailyDisplayExchangeRateService.class);
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.integrations.ConnectedServiceSettings connected;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.security.SafeWebReader safeReader;
    private final String initialUrl;private volatile String lastUrl;
    private String sourceUrl(){return connected==null?initialUrl:connected.value("ecbUrl",initialUrl);}
    private final RestClient restClient;
    private volatile Snapshot snapshot;

    public DailyDisplayExchangeRateService(
            @Value("${shop.exchange.ecb-url:https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml}") String ecbUrl
    ) {
        this.initialUrl=ecbUrl;this.lastUrl=ecbUrl;
        this.restClient = RestClient.builder().baseUrl(ecbUrl).build();
    }

    public DisplayExchangeRatesResponse ratesFor(String targetCurrency) {
        String target = targetCurrency == null ? "JPY" : targetCurrency.trim().toUpperCase();
        Snapshot current = snapshot;
        if (!java.util.Objects.equals(lastUrl,sourceUrl()) || current == null || current.date().isBefore(LocalDate.now().minusDays(4))) current = refreshNow();
        BigDecimal targetPerEuro = current.perEuro().get(target);
        if (targetPerEuro == null) throw new IllegalArgumentException("지원하지 않는 표시 통화입니다.");
        Map<String, BigDecimal> rates = new LinkedHashMap<>();
        for (String source : new String[]{"KRW", "JPY"}) {
            BigDecimal sourcePerEuro = current.perEuro().get(source);
            rates.put(source, targetPerEuro.divide(sourcePerEuro, 10, RoundingMode.HALF_UP));
        }
        return new DisplayExchangeRatesResponse(target, current.date(), rates);
    }

    @Scheduled(initialDelayString = "${shop.exchange.initial-refresh-delay:PT20S}", fixedDelayString = "${shop.exchange.refresh-interval:PT24H}")
    public void refreshDaily() {
        try { refreshNow(); }
        catch (RuntimeException exception) { log.warn("화면 표시 환율 갱신에 실패했습니다: {}", exception.getMessage()); }
    }

    private synchronized Snapshot refreshNow() {
        try {
            String url=sourceUrl();lastUrl=url;
            String xml = safeReader==null?restClient.get().uri(url).retrieve().body(String.class):new String(safeReader.read(url,2000000,"application/xml,text/xml"),java.nio.charset.StandardCharsets.UTF_8);
            Snapshot refreshed = parse(xml);
            snapshot = refreshed;
            return refreshed;
        } catch (Exception exception) {
            if (snapshot != null) return snapshot;
            throw new IllegalStateException("표시 환율을 불러오지 못했습니다.", exception);
        }
    }

    Snapshot parse(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        Map<String, BigDecimal> rates = new LinkedHashMap<>();
        rates.put("EUR", BigDecimal.ONE);
        LocalDate date = null;
        var cubes = document.getElementsByTagName("Cube");
        for (int index = 0; index < cubes.getLength(); index++) {
            Element cube = (Element) cubes.item(index);
            if (cube.hasAttribute("time")) date = LocalDate.parse(cube.getAttribute("time"));
            if (cube.hasAttribute("currency") && cube.hasAttribute("rate")) {
                rates.put(cube.getAttribute("currency"), new BigDecimal(cube.getAttribute("rate")));
            }
        }
        if (date == null || !rates.containsKey("JPY") || !rates.containsKey("KRW")) {
            throw new IllegalArgumentException("ECB 환율 응답에 필수 통화가 없습니다.");
        }
        return new Snapshot(date, Map.copyOf(rates));
    }

    record Snapshot(LocalDate date, Map<String, BigDecimal> perEuro) {
    }
}
