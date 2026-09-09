package com.zik00.shop.controller.localization;

import com.zik00.shop.dto.localization.ClientContextResponse;
import com.zik00.shop.service.localization.ClientContextService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/client-context")
public class ClientContextController {
    private final ClientContextService service;

    public ClientContextController(ClientContextService service) {
        this.service = service;
    }

    @GetMapping
    public ClientContextResponse get(HttpServletRequest request) {
        return service.detect(request);
    }
}
