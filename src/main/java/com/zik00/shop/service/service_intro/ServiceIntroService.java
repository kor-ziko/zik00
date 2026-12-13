package com.zik00.shop.service.service_intro;

import com.zik00.admin.service.Web_management.HomepageContentService;
import com.zik00.shop.domain.service_intro.ServiceIntroSection;
import com.zik00.shop.dto.service_intro.ServiceIntroResponse;
import com.zik00.shop.dto.service_intro.ServiceIntroSectionResponse;
import com.zik00.shop.repository.service_intro.ServiceIntroSectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class ServiceIntroService {
    private final ServiceIntroSectionRepository repository;

    private final HomepageContentService content;

    public ServiceIntroService(ServiceIntroSectionRepository repository, HomepageContentService content) {
        this.repository = repository;
        this.content = content;
    }

    @Transactional(readOnly = true)
    public ServiceIntroResponse findPage() {
        List<ServiceIntroSection> sections = repository.findByActiveTrueOrderByDisplayOrderAscIdAsc();
        LocalDateTime updatedAt = sections.stream()
                .map(ServiceIntroSection::getUpdatedAt)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);
        var managed = content.findActive().stream().filter(item -> item.contentType().startsWith("SERVICE_INTRO_")).toList();
        List<ServiceIntroSectionResponse> visible = new ArrayList<>();
        for (String type : List.of("HERO", "PROCESS", "VALUE")) {
            var group = managed.stream().filter(item -> item.contentType().equals("SERVICE_INTRO_" + type)).toList();
            if (group.isEmpty()) {
                sections.stream().filter(section -> type.equals(section.getSectionType()))
                        .map(ServiceIntroSectionResponse::from).forEach(visible::add);
            } else {
                group.stream().limit("HERO".equals(type) ? 1 : Long.MAX_VALUE)
                        .map(item -> new ServiceIntroSectionResponse(item.id(), type, item.subtitle(), item.title(),
                                item.content(), null, item.imageUrl(), item.displayOrder()))
                        .forEach(visible::add);
            }
        }
        for (var item : managed) {
            if (item.updatedAt() != null && (updatedAt == null || item.updatedAt().isAfter(updatedAt))) updatedAt = item.updatedAt();
        }
        return new ServiceIntroResponse(visible, updatedAt);
    }
}
