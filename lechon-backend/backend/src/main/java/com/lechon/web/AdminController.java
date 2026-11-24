package com.lechon.web;

import com.lechon.common.Auth;
import com.lechon.service.AccountService;
import com.lechon.service.ActivityLogService;
import com.lechon.service.ProductService;
import com.lechon.web.Dtos.AccountIn;
import com.lechon.web.Dtos.ActiveIn;
import com.lechon.web.Dtos.ProductIn;
import com.lechon.web.Dtos.RoleIn;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin only")
public class AdminController {
    private final ProductService products;
    private final AccountService accounts;
    private final ActivityLogService logs;

    public AdminController(ProductService products, AccountService accounts, ActivityLogService logs) {
        this.products = products; this.accounts = accounts; this.logs = logs;
    }

    @GetMapping("/products")
    @Operation(summary = "All products including inactive", description = "Roles: admin.")
    public List<Map<String, Object>> products() { return products.list(true); }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a product (optionally with bundle components)", description = "Roles: admin.")
    public Map<String, Object> addProduct(Authentication a, @Valid @RequestBody ProductIn body) { return products.create(Auth.id(a), body); }

    @PutMapping("/products/{id}")
    @Operation(summary = "Edit a product; if components is present it replaces the bundle contents", description = "Roles: admin.")
    public void editProduct(Authentication a, @PathVariable UUID id, @Valid @RequestBody ProductIn body) { products.update(Auth.id(a), id, body); }

    @PatchMapping("/products/{id}/active")
    @Operation(summary = "Deactivate or reactivate a product", description = "Roles: admin.")
    public void productActive(Authentication a, @PathVariable UUID id, @RequestBody ActiveIn body) { products.setActive(Auth.id(a), id, body.active()); }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a product", description = "Roles: admin. Returns 409 if the product is used by orders: deactivate it instead.")
    public void deleteProduct(Authentication a, @PathVariable UUID id) { products.delete(Auth.id(a), id); }

    @GetMapping("/accounts")
    @Operation(summary = "List accounts", description = "Roles: admin.")
    public List<Map<String, Object>> accounts() { return accounts.list(); }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an account via the Supabase admin API", description = "Roles: admin.")
    public Map<String, Object> addAccount(Authentication a, @Valid @RequestBody AccountIn body) { return accounts.create(Auth.id(a), body); }

    @PatchMapping("/accounts/{id}/role")
    @Operation(summary = "Change a role", description = "Roles: admin. Cannot change your own role.")
    public void role(Authentication a, @PathVariable UUID id, @Valid @RequestBody RoleIn body) { accounts.setRole(Auth.id(a), id, body.role()); }

    @PatchMapping("/accounts/{id}/active")
    @Operation(summary = "Deactivate or reactivate an account", description = "Roles: admin. Deactivated accounts are blocked everywhere.")
    public void active(Authentication a, @PathVariable UUID id, @RequestBody ActiveIn body) { accounts.setActive(Auth.id(a), id, body.active()); }

    @DeleteMapping("/accounts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove an account and its ID images", description = "Roles: admin. 409 if the account has orders.")
    public void remove(Authentication a, @PathVariable UUID id) { accounts.remove(Auth.id(a), id); }

    @GetMapping("/logs")
    @Operation(summary = "Activity logs", description = "Roles: admin. Filters: from, to (yyyy-MM-dd), table, actor (uuid).")
    public List<Map<String, Object>> logs(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                          @RequestParam(required = false) String table,
                                          @RequestParam(required = false) UUID actor,
                                          @RequestParam(defaultValue = "200") int limit) {
        return logs.search(from, to, table, actor, limit);
    }
}
