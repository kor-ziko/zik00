package com.zik00.admin.controller.Web_management.service_intro;

import com.zik00.admin.dto.Web_management.HomepageContentRequest;
import com.zik00.admin.dto.Web_management.HomepageContentResponse;
import com.zik00.admin.service.Web_management.HomepageContentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/web-management/service-intro/{section}")
public class AdminServiceIntroController {
    private final HomepageContentService content;

    public AdminServiceIntroController(HomepageContentService content) {
        this.content = content;
    }

    @GetMapping
    public List<HomepageContentResponse> list(@PathVariable String section) {
        return content.findByType(type(section));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HomepageContentResponse create(@PathVariable String section, @Valid @RequestBody HomepageContentRequest request) {
        return content.create(type(section), request);
    }

    @PutMapping("/{id}")
    public HomepageContentResponse update(@PathVariable String section, @PathVariable long id,
                                          @Valid @RequestBody HomepageContentRequest request) {
        return content.update(type(section), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String section, @PathVariable long id) {
        content.delete(type(section), id);
    }

    private String type(String section) {
        return switch (section) {
            case "hero" -> "SERVICE_INTRO_HERO";
            case "process" -> "SERVICE_INTRO_PROCESS";
            case "value" -> "SERVICE_INTRO_VALUE";
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "안내 유형을 찾을 수 없습니다.");
        };
    }
}
