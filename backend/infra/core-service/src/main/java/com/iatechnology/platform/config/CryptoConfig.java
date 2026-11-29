package com.iatechnology.platform.config;

import com.iatechnology.platform.security.CinCrypto;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/** Loads the CIN encryption key from the configuration at start-up. */
@Configuration
public class CryptoConfig {

    @Value("${app.crypto.key}")
    private String key;

    @PostConstruct
    public void init() {
        CinCrypto.init(key);
    }
}
