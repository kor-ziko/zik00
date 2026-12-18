package com.zik00.shop.service.localization;

import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Display recommendations only. Region is never an authentication or delivery authorization. */
@Component
public class LoginRegionPolicy {
    private final Map<String,Set<String>> regions;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.integrations.RuntimeIntegrationSettings runtime;
    public LoginRegionPolicy(@Value("${shop.auth.login.regions.google:*}") String google,
            @Value("${shop.auth.login.regions.kakao:KR}") String kakao,
            @Value("${shop.auth.login.regions.naver:KR}") String naver,
            @Value("${shop.auth.login.regions.line:JP,TW,TH}") String line) {
        regions=Map.of("google",parse(google),"kakao",parse(kakao),"naver",parse(naver),"line",parse(line));
    }
    private Set<String> parse(String raw) {
        var values=new HashSet<String>();
        for(String item:raw.split(",")){String code=item.strip().toUpperCase(Locale.ROOT);if(!code.equals("*")&&!Set.of(Locale.getISOCountries()).contains(code))throw new IllegalArgumentException("로그인 국가 설정을 확인하세요.");values.add(code);}
        return Set.copyOf(values);
    }
    public boolean recommends(String provider,String country) {
        String fallback=String.join(",",regions.getOrDefault(provider,com.zik00.shop.service.integrations.SocialLoginCatalog.parseCountries(com.zik00.shop.service.integrations.SocialLoginCatalog.defaultCountries(provider))));
        var supported=com.zik00.shop.service.integrations.SocialLoginCatalog.parseCountries(runtime==null?fallback:runtime.value(provider+"Countries",fallback));
        return supported.contains("*")||supported.contains(country);
    }
    public String country(String raw) {
        if(raw==null||raw.isBlank())return null;
        String code=raw.strip().toUpperCase(Locale.ROOT);
        if(!Set.of(Locale.getISOCountries()).contains(code))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"국가 코드를 확인하세요.");
        return code;
    }
}
