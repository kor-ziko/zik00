package com.zik00.admin.controller.settings_management.operations;

import com.zik00.admin.service.settings_management.operations.OperationsStatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/settings-management/operations")
public class OperationsStatusController {
    private final OperationsStatusService operations;

    public OperationsStatusController(OperationsStatusService operations) {
        this.operations = operations;
    }

    @GetMapping
    public OperationsStatusService.Status status() {
        return operations.status();
    }
}
