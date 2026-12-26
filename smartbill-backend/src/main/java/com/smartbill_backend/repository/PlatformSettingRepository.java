package com.smartbill_backend.repository;

import com.smartbill_backend.entity.PlatformSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformSettingRepository
        extends JpaRepository<PlatformSetting, Long> {
}