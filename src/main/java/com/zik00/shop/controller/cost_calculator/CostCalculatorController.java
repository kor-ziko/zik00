package com.zik00.shop.controller.cost_calculator;

import com.zik00.admin.service.settings_management.common.SettingEntryService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cost-calculator")
public class CostCalculatorController {
    private final SettingEntryService settingEntryService;

    public CostCalculatorController(SettingEntryService settingEntryService) {
        this.settingEntryService = settingEntryService;
    }

    @GetMapping("/member-grades")
    public List<MemberGradeOption> memberGrades() {
        return settingEntryService.findAll("MEMBER_GRADE").stream()
                .filter(item -> item.active())
                .map(item -> new MemberGradeOption(
                        item.id(), item.name(),
                        new BigDecimal(item.fields().getOrDefault("discountRate", "0"))
                ))
                .toList();
    }

    public record MemberGradeOption(long id, String name, BigDecimal discountRate) {
    }
}
