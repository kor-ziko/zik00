package com.zik00.admin.controller.settings_management.marketplace;

import com.zik00.admin.controller.settings_management.common.SettingEntryControllerSupport;
import com.zik00.admin.service.settings_management.common.SettingEntryService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/settings-management/marketplace")
public class MarketplaceSettingsController extends SettingEntryControllerSupport {
    public MarketplaceSettingsController(SettingEntryService settings) {
        super(settings, SettingEntryService.MARKETPLACE, true);
    }
}
