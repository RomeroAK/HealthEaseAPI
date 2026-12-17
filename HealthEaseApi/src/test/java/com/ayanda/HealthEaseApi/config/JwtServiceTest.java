package com.ayanda.HealthEaseApi.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import io.jsonwebtoken.JwtException;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtServiceTest {
    private JwtConfig config;
    private JwtService service;
    private UserDetails patient;
    @BeforeEach void setup() {
        config = mock(JwtConfig.class);
        when(config.getSecretKey()).thenReturn(Base64.getEncoder().encodeToString(new byte[32]));
        when(config.getExpiration()).thenReturn(60000L);
        when(config.getRefreshTokenExpiration()).thenReturn(120000L);
        service = new JwtService(config);
        patient = User.withUsername("patient").password("unused").authorities("PATIENT").build();
    }
    @Test void validAccessToken() {
        assertTrue(service.isTokenValid(service.generateToken(patient), patient));
    }
    @Test void tokenTypesAreNotInterchangeable() {
        String access = service.generateToken(patient);
        String refresh = service.generateRefreshToken(patient);
        assertTrue(service.isRefreshTokenValid(refresh, patient));
        assertFalse(service.isTokenValid(refresh, patient));
        assertFalse(service.isRefreshTokenValid(access, patient));
    }
    @Test void expiredTokenRejected() {
        when(config.getExpiration()).thenReturn(-60000L);
        String token = service.generateToken(patient);
        assertThrows(JwtException.class, () -> service.isTokenValid(token, patient));
    }
    @Test void wrongSignatureRejected() {
        String token = service.generateToken(patient);
        byte[] other = new byte[32];
        java.util.Arrays.fill(other, (byte) 1);
        when(config.getSecretKey()).thenReturn(Base64.getEncoder().encodeToString(other));
        assertThrows(JwtException.class, () -> service.isTokenValid(token, patient));
    }
    @Test void wrongUserRejected() {
        UserDetails other = User.withUsername("other").password("unused").authorities("PATIENT").build();
        assertFalse(service.isTokenValid(service.generateToken(patient), other));
    }
    @Test void disabledAccountCannotRefresh() {
        UserDetails disabled = User.withUsername("patient").password("unused").authorities("PATIENT").disabled(true).build();
        assertFalse(service.isRefreshTokenValid(service.generateRefreshToken(patient), disabled));
    }
}
