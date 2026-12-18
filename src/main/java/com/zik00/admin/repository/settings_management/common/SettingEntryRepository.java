package com.zik00.admin.repository.settings_management.common;

import com.zik00.admin.domain.settings_management.common.SettingEntry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingEntryRepository extends JpaRepository<SettingEntry, Long> {
    List<SettingEntry> findByTypeOrderByDisplayOrderAscIdAsc(String type);
    boolean existsByTypeAndCodeAndIdNot(String type, String code, Long id);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select entry from SettingEntry entry where entry.type=:type and entry.code=:code")
    java.util.Optional<SettingEntry> lockedByTypeAndCode(String type,String code);
}
