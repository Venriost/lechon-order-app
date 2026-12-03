package com.lechon.ordering.repository;

import java.util.Optional;
import java.util.UUID;
import com.lechon.ordering.entity.AppSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppSettingRepository extends JpaRepository<AppSetting, UUID> {
    Optional<AppSetting> findByName(String name);
}
