package com.zik00.admin.controller.settings_management.referral_reward;

import com.zik00.admin.controller.settings_management.common.SettingEntryControllerSupport;
import com.zik00.admin.service.settings_management.common.SettingEntryService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/settings-management/referral-reward")
public class ReferralRewardController extends SettingEntryControllerSupport {
    public ReferralRewardController(SettingEntryService service) {
        super(service, "REFERRAL_REWARD", true);
    }
}
