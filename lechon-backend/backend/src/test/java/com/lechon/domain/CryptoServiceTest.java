package com.lechon.domain;

import static org.junit.jupiter.api.Assertions.*;

import com.lechon.config.AppProps;
import com.lechon.service.CryptoService;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class CryptoServiceTest {
    private final CryptoService crypto = new CryptoService(
        new AppProps("http://x", "k", "", Base64.getEncoder().encodeToString(new byte[32]), "id-uploads", "Asia/Manila", "http://localhost:3000"));

    @Test void roundTripsAndIsRandomised() {
        String a = crypto.encrypt("DUMMY-1234-5678");
        assertNotEquals(a, crypto.encrypt("DUMMY-1234-5678"));
        assertEquals("DUMMY-1234-5678", crypto.decrypt(a));
        assertFalse(a.contains("DUMMY"));
    }
    @Test void masksAllButLastFour() {
        assertEquals("***********5678", CryptoService.mask("DUMMY-1234-5678"));
        assertEquals("****", CryptoService.mask("12"));
    }
}
