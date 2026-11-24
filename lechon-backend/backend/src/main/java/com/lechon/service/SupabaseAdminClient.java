package com.lechon.service;

import com.lechon.common.ApiException;
import com.lechon.config.AppProps;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Supabase Auth admin API (YES-17). Requires the service-role key, which stays on the server. */
@Component
public class SupabaseAdminClient {
    private final RestClient http;

    public SupabaseAdminClient(AppProps p) {
        this.http = RestClient.builder().baseUrl(p.supabaseUrl() + "/auth/v1/admin")
                .defaultHeader("apikey", p.serviceRoleKey())
                .defaultHeader("Authorization", "Bearer " + p.serviceRoleKey()).build();
    }

    @SuppressWarnings("unchecked")
    public UUID createUser(String email, String password, Map<String, Object> metadata) {
        try {
            Map<String, Object> r = http.post().uri("/users").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("email", email, "password", password, "email_confirm", true, "user_metadata", metadata))
                    .retrieve().body(Map.class);
            return UUID.fromString((String) r.get("id"));
        } catch (RestClientResponseException e) { throw ApiException.badRequest("Supabase rejected the new account: " + e.getStatusText()); }
    }

    public void deleteUser(UUID id) {
        try { http.delete().uri("/users/" + id).retrieve().toBodilessEntity(); }
        catch (RestClientResponseException e) { throw ApiException.conflict("Supabase could not remove the account: " + e.getStatusText()); }
    }
}
