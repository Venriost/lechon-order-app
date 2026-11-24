package com.lechon.service;

import com.lechon.common.ApiException;
import com.lechon.config.AppProps;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Server-side access to the PRIVATE Supabase Storage bucket using the service-role key. */
@Component
public class StorageClient {
    private final RestClient http;
    private final String bucket;
    private final String baseUrl;

    public StorageClient(AppProps p) {
        this.baseUrl = p.supabaseUrl();
        this.bucket = p.idBucket();
        this.http = RestClient.builder().baseUrl(p.supabaseUrl())
                .defaultHeader("apikey", p.serviceRoleKey())
                .defaultHeader("Authorization", "Bearer " + p.serviceRoleKey()).build();
    }

    public void upload(String path, byte[] bytes, String contentType) {
        try {
            http.post().uri("/storage/v1/object/" + bucket + "/" + path)
                    .contentType(MediaType.parseMediaType(contentType)).body(bytes).retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) { throw ApiException.badRequest("Storage rejected the upload: " + e.getStatusText()); }
    }

    /** Short-lived signed URL (YES-19). */
    @SuppressWarnings("unchecked")
    public String signedUrl(String path, int seconds) {
        try {
            Map<String, Object> r = http.post().uri("/storage/v1/object/sign/" + bucket + "/" + path)
                    .contentType(MediaType.APPLICATION_JSON).body(Map.of("expiresIn", seconds)).retrieve().body(Map.class);
            return baseUrl + "/storage/v1" + r.get("signedURL");
        } catch (RestClientResponseException e) { throw ApiException.notFound("ID file not found in storage"); }
    }

    public void delete(List<String> paths) {
        if (paths.isEmpty()) return;
        try {
            http.method(HttpMethod.DELETE).uri("/storage/v1/object/" + bucket)
                    .contentType(MediaType.APPLICATION_JSON).body(Map.of("prefixes", paths)).retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) { throw ApiException.conflict("Could not delete ID files from storage: " + e.getStatusText()); }
    }
}
