package com.zik00.admin.controller.member_management.member_message;

import com.zik00.admin.dto.member_management.member_message.AdminMemberMessageRequest;
import com.zik00.admin.service.member_management.member_message.AdminMemberMessageService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/member-management/messages")
public class AdminMemberMessageController {
    private final AdminMemberMessageService service;

    public AdminMemberMessageController(AdminMemberMessageService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Void> send(@Valid @RequestBody AdminMemberMessageRequest request) {
        service.send(request);
        return ResponseEntity.noContent().build();
    }
}
