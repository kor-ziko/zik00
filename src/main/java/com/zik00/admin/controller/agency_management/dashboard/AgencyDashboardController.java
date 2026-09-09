package com.zik00.admin.controller.agency_management.dashboard;

import com.zik00.admin.dto.agency_management.dashboard.AgencyDashboardResponse;
import com.zik00.admin.service.agency_management.dashboard.AgencyDashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/agency-management/dashboard")
public class AgencyDashboardController {
    private final AgencyDashboardService service;

    public AgencyDashboardController(AgencyDashboardService service) {
        this.service = service;
    }

    @GetMapping
    public AgencyDashboardResponse get() {
        return service.get();
    }
}
