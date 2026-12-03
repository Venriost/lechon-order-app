package com.lechon.ordering.service;

import com.lechon.ordering.entity.AppSetting;
import com.lechon.ordering.repository.AppSettingRepository;
import com.lechon.ordering.request.SettingsRequest;
import com.lechon.ordering.response.SettingsResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin-editable ordering limits. A missing row falls back to the default, so nothing needs seeding. */
@Service
public class SettingsService {
    public static final int DEFAULT_MAX_ADVANCE_MONTHS = 3;

    private final AppSettingRepository settings;

    public SettingsService(AppSettingRepository settings) { this.settings = settings; }

    @Transactional(readOnly = true)
    public int maxAdvanceMonths() {
        return settings.findByName(AppSetting.MAX_ADVANCE_MONTHS).map(AppSetting::getIntValue)
                .orElse(DEFAULT_MAX_ADVANCE_MONTHS);
    }

    @Transactional(readOnly = true)
    public SettingsResponse get() { return new SettingsResponse(maxAdvanceMonths()); }

    @Transactional
    public SettingsResponse update(SettingsRequest r) {
        AppSetting s = settings.findByName(AppSetting.MAX_ADVANCE_MONTHS)
                .orElseGet(() -> new AppSetting(AppSetting.MAX_ADVANCE_MONTHS, DEFAULT_MAX_ADVANCE_MONTHS));
        s.setIntValue(r.maxAdvanceMonths());
        settings.save(s);
        return new SettingsResponse(r.maxAdvanceMonths());
    }
}
