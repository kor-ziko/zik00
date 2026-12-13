package com.zik00.shop.controller.homepage;

import com.zik00.admin.dto.Web_management.HomepageContentResponse;
import com.zik00.admin.service.Web_management.HomepageContentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zik00.admin.dto.settings_management.common.SettingEntryResponse;
import com.zik00.admin.service.settings_management.common.SettingEntryService;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/homepage-content")
public class HomepageContentController {
    private final HomepageContentService service;

    private final SettingEntryService settings;

    public HomepageContentController(HomepageContentService service, SettingEntryService settings) {
        this.service = service;
        this.settings = settings;
    }

    @GetMapping
    public List<HomepageContentResponse> findActive() {
        var content = new ArrayList<>(service.findActive().stream()
                .filter(item -> !item.contentType().startsWith("SERVICE_INTRO_")).toList());
        settings.findAll("COMPANY_INFO").stream().filter(SettingEntryResponse::active).findFirst().ifPresent(company -> {
            var fields = company.fields();
            String summary = java.util.stream.Stream.of(
                    info("상호", company.name()), info("대표", fields.get("representative")),
                    info("사업자등록번호", fields.get("businessNumber")),
                    info("통신판매업", fields.get("commerceNumber")),
                    info("주소", fields.get("address")), info("전화", fields.get("phone")), info("이메일", fields.get("email")))
                    .filter(part -> !part.isEmpty()).collect(Collectors.joining(" · "));
            content.add(new HomepageContentResponse(company.id(), "PUBLIC_COMPANY_INFO", company.name(),
                    summary, null, null, null, null, null, 0, true, null, null,
                    company.createdAt(), company.updatedAt(), null));
        });
        return content;
    }

    private String info(String label, String value) {
        return value == null || value.isBlank() ? "" : label + " " + value.trim();
    }
}
