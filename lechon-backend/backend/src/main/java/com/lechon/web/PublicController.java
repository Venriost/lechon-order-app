package com.lechon.web;

import com.lechon.common.Auth;
import com.lechon.repo.ProfileRepo;
import com.lechon.service.IdService;
import com.lechon.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Public")
public class PublicController {
    private final ProductService products;
    private final IdService ids;
    private final ProfileRepo profiles;

    public PublicController(ProductService products, IdService ids, ProfileRepo profiles) {
        this.products = products; this.ids = ids; this.profiles = profiles;
    }

    @GetMapping(value = "/products", produces = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirements
    @Operation(summary = "Menu (active products with bundle components)", description = "Roles: anyone. Products have NO price: price is quoted after review.")
    public List<Map<String, Object>> products() { return products.list(false); }

    @GetMapping("/id-types")
    @SecurityRequirements
    @Operation(summary = "Approved ID types (Birth Certificate first)", description = "Roles: anyone.")
    public List<Map<String, Object>> idTypes() { return ids.types(); }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CUSTOMER','STAFF','ADMIN')")
    @Operation(summary = "Current profile and role", description = "Roles: customer, staff, admin. Deactivated accounts get 403.")
    public Map<String, Object> me(Authentication a) { return profiles.get(Auth.id(a)); }
}
