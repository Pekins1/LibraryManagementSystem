package com.prahkel.library;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.prahkel.library.security.JwtService;

@SpringBootTest(properties = "app.jwt.secret=test-only-jwt-secret-key-with-at-least-32-bytes")
class P2PLibraryWebApplicationTest {
    @Autowired
    private JwtService jwtService;

    @Test 
    void contextLoads(){
        assertThat(jwtService).isNotNull();
    }
}
