package com.zik00.admin.repository.settings_management.api_integration;

import com.zik00.admin.domain.settings_management.common.SettingEntry;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShoppingApiIntegrationRepository extends JpaRepository<SettingEntry, Long> {
    List<SettingEntry> findByTypeOrderByDisplayOrderAscIdAsc(String type);
    Optional<SettingEntry> findByTypeAndCode(String type, String code);
}
