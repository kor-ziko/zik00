package com.zik00.admin.service.Web_management;

import com.zik00.admin.domain.Web_management.HomepageContent;
import com.zik00.admin.dto.Web_management.HomepageContentRequest;
import com.zik00.admin.dto.Web_management.HomepageContentResponse;
import com.zik00.admin.repository.Web_management.HomepageContentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.time.LocalDateTime;
import java.net.URI;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class HomepageContentService {
    private static final Set<String> IMAGE_TYPES = Set.of("MAIN_BANNER", "POPUP", "RECOMMENDED_SITE", "RECOMMENDED_PRODUCT");
    private static final Set<String> LINK_TYPES = Set.of("MAIN_BANNER", "OTHER_BANNER", "POPUP", "RECOMMENDED_SITE", "RECOMMENDED_PRODUCT");
    private static final Set<String> TARGETED_TYPES = Set.of("MAIN_BANNER", "OTHER_BANNER", "POPUP", "RECOMMENDED_SITE", "RECOMMENDED_PRODUCT");
    private final HomepageContentRepository repository;

    public HomepageContentService(HomepageContentRepository repository) {
        this.repository = repository;
    }

    public List<HomepageContentResponse> findByType(String type) {
        List<HomepageContent> items = "PRECAUTION".equals(type)
                ? repository.findByContentTypeOrderByApplicationTypeAscDisplayOrderAscIdAsc(type)
                : repository.findByContentTypeOrderByDisplayOrderAscIdAsc(type);
        return items.stream()
                .map(HomepageContentResponse::from).toList();
    }

    public List<HomepageContentResponse> findActive() {
        LocalDateTime now = LocalDateTime.now();
        return repository.findByActiveTrueOrderByContentTypeAscDisplayOrderAscIdAsc().stream()
                .filter(item -> item.getStartsAt() == null || !item.getStartsAt().isAfter(now))
                .filter(item -> item.getEndsAt() == null || !item.getEndsAt().isBefore(now))
                .map(HomepageContentResponse::from).toList();
    }

    @Transactional
    public HomepageContentResponse create(String type, HomepageContentRequest request) {
        validateContent(type, request);
        String applicationType = applicationType(type, request.applicationType());
        int displayOrder = displayOrderForCreate(type, applicationType, request.displayOrder());
        HomepageContent item = new HomepageContent(
                type, clean(request.title()), nullable(request.subtitle()), nullable(request.content()),
                nullable(request.imageUrl()), nullable(request.linkUrl()), nullable(request.linkLabel()),
                applicationType, displayOrder, request.active(), request.startsAt(), request.endsAt());
        item.setTargetCountry(targetCountry(type, request.targetCountry()));
        return HomepageContentResponse.from(repository.save(item));
    }

    @Transactional
    public HomepageContentResponse update(String type, long id, HomepageContentRequest request) {
        validateContent(type, request);
        HomepageContent item = find(type, id);
        String applicationType = applicationType(type, request.applicationType());
        int displayOrder = displayOrderForUpdate(type, item, applicationType, request.displayOrder());
        item.update(type, clean(request.title()), nullable(request.subtitle()), nullable(request.content()),
                nullable(request.imageUrl()), nullable(request.linkUrl()), nullable(request.linkLabel()),
                applicationType, displayOrder, request.active(), request.startsAt(), request.endsAt());
        item.setTargetCountry(targetCountry(type, request.targetCountry()));
        return HomepageContentResponse.from(item);
    }

    @Transactional
    public void delete(String type, long id) {
        repository.delete(find(type, id));
    }

    private HomepageContent find(String type, long id) {
        HomepageContent item = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "콘텐츠를 찾을 수 없습니다."));
        if (!item.getContentType().equals(type)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "콘텐츠를 찾을 수 없습니다.");
        }
        return item;
    }

    private String targetCountry(String type, String value) {
        if ("MAIN_BANNER".equals(type)) return value;
        return TARGETED_TYPES.contains(type) && "KR".equals(value) ? value : null;
    }

    private void validatePeriod(HomepageContentRequest request) {
        if (request.startsAt() != null && request.endsAt() != null && request.endsAt().isBefore(request.startsAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "종료일은 시작일 이후여야 합니다.");
        }
    }

    private void validateContent(String type, HomepageContentRequest request) {
        validatePeriod(request);
        if (IMAGE_TYPES.contains(type) && nullable(request.imageUrl()) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이미지 파일을 등록해주세요.");
        }
        if (LINK_TYPES.contains(type) && nullable(request.linkUrl()) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "연결할 페이지 또는 URL을 입력해주세요.");
        }
        String link = nullable(request.linkUrl());
        if (link != null && !isAllowedLink(link)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "http:// 또는 https://로 시작하는 전체 URL을 입력해주세요.");
        }
    }

    private boolean isAllowedLink(String value) {
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            return uri.getHost() != null && uri.getUserInfo() == null
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private String clean(String value) { return value.trim(); }
    private String nullable(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private String applicationType(String contentType, String value) {
        if (!"PRECAUTION".equals(contentType)) return null;
        if (!"DELIVERY_AGENCY".equals(value) && !"PURCHASE_AGENCY".equals(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "적용구분을 선택해주세요.");
        }
        return value;
    }

    private int displayOrderForCreate(String contentType, String applicationType, int requestedOrder) {
        if (!"PRECAUTION".equals(contentType)) return requestedOrder;
        return repository.findMaxDisplayOrder(contentType, applicationType) + 1;
    }

    private int displayOrderForUpdate(String contentType, HomepageContent item,
                                      String applicationType, int requestedOrder) {
        if (!"PRECAUTION".equals(contentType)) return requestedOrder;
        if (!applicationType.equals(item.getApplicationType())) {
            return repository.findMaxDisplayOrder(contentType, applicationType) + 1;
        }
        return requestedOrder;
    }
}
