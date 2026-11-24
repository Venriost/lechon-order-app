package com.lechon.ordering.controller;

import com.lechon.ordering.request.IdentityVerificationRequest;
import com.lechon.ordering.response.MyVerificationResponse;
import com.lechon.ordering.response.VerificationResponse;
import com.lechon.ordering.service.IdentityVerificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/identity-verifications")
@Tag(name = "3. ID verification (customer)", description = "Simulated, admin-reviewed. Use fictional ID values only. Not checked against any government source.")
public class IdentityVerificationController {
    private final IdentityVerificationService service;

    public IdentityVerificationController(IdentityVerificationService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit an ID verification", description = "Creates a PENDING submission. Allowed again after a rejection; blocked while one is PENDING or already APPROVED (409).")
    public VerificationResponse submit(@Valid @RequestBody IdentityVerificationRequest request) { return service.submit(request); }

    @GetMapping("/me")
    @Operation(summary = "My verification status and history", description = "ID numbers are masked. 404 if nothing has been submitted yet.")
    public MyVerificationResponse mine() { return service.mine(); }
}
