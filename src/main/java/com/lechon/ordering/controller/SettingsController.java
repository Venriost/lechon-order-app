package com.lechon.ordering.controller;

import com.lechon.ordering.request.SettingsRequest;
import com.lechon.ordering.response.SettingsResponse;
import com.lechon.ordering.service.SettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "15. Ordering settings")
public class SettingsController {
    private final SettingsService service;

    public SettingsController(SettingsService service) { this.service = service; }

    @GetMapping("/settings")
    @Operation(summary = "Current ordering limits", description = "Any signed-in user. The frontend uses maxAdvanceMonths to limit the delivery date picker.")
    public SettingsResponse get() { return service.get(); }

    @PutMapping("/admin/settings")
    @Operation(summary = "Change ordering limits (admin)",
            description = "maxAdvanceMonths: how many calendar months ahead a delivery can be scheduled (1 to 24, default 3). "
                    + "The daily unit limit is set per category (maxUnitsPerCustomerPerDay) through /api/admin/categories.")
    public SettingsResponse update(@Valid @RequestBody SettingsRequest request) { return service.update(request); }
}
