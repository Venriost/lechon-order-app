package com.lechon.ordering.controller;

import java.util.Map;
import java.util.UUID;
import com.lechon.ordering.entity.VerificationStatus;
import com.lechon.ordering.request.RejectRequest;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.response.VerificationResponse;
import com.lechon.ordering.service.IdentityVerificationService;
import com.lechon.ordering.util.PageableFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/identity-verifications")
@Tag(name = "4. ID verification (admin)")
public class AdminIdentityVerificationController {
    private static final Map<String, String> SORTS = Map.of("submittedAt", "submittedAt", "status", "status", "reviewedAt", "reviewedAt");
    private final IdentityVerificationService service;
    private final PageableFactory pages;

    public AdminIdentityVerificationController(IdentityVerificationService service, PageableFactory pages) {
        this.service = service; this.pages = pages;
    }

    @GetMapping
    @Operation(summary = "List submissions", description = "ID numbers are masked in the list. Sort fields: submittedAt, status, reviewedAt.")
    public PageResponse<VerificationResponse> list(
            @Parameter(description = "Optional status filter") @RequestParam(required = false) VerificationStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort, @RequestParam(required = false) String direction) {
        return service.adminList(status, pages.create(page, size, sort, direction, SORTS, "submittedAt", true));
    }

    @GetMapping("/{id}")
    @Operation(summary = "View a submission", description = "Includes the full ID number for review.")
    public VerificationResponse get(@PathVariable UUID id) { return service.adminGet(id); }

    @PatchMapping("/{id}/approve")
    @Operation(summary = "Approve a PENDING submission")
    public VerificationResponse approve(@PathVariable UUID id) { return service.approve(id); }

    @PatchMapping("/{id}/reject")
    @Operation(summary = "Reject a PENDING submission", description = "Optional reason in the body.")
    public VerificationResponse reject(@PathVariable UUID id, @Valid @RequestBody(required = false) RejectRequest request) {
        return service.reject(id, request == null ? null : request.reason());
    }
}
