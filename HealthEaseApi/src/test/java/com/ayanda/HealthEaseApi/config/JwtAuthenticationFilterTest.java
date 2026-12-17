package com.ayanda.HealthEaseApi.config;

import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import jakarta.servlet.FilterChain;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {
    private final JwtService jwt = mock(JwtService.class);
    private final UserDetailsService users = mock(UserDetailsService.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt, users);
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    private MockHttpServletRequest request() {
        var request = new MockHttpServletRequest("GET", "/api/patients/101/patient/profile");
        request.setServletPath("/api/patients/101/patient/profile");
        request.addHeader("Authorization", "Bearer token");
        return request;
    }
    @Test void malformedTokenRejected() throws Exception {
        when(jwt.extractUsername("token")).thenThrow(new MalformedJwtException("invalid"));
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);
        filter.doFilter(request(), response, chain);
        assertEquals(401, response.getStatus());
        verifyNoInteractions(chain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
    @Test void disabledUserRejected() throws Exception {
        when(jwt.extractUsername("token")).thenReturn("patient");
        when(users.loadUserByUsername("patient")).thenReturn(User.withUsername("patient").password("unused").authorities("PATIENT").disabled(true).build());
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);
        filter.doFilter(request(), response, chain);
        assertEquals(401, response.getStatus());
        verifyNoInteractions(chain);
    }
    @Test void validTokenAuthenticates() throws Exception {
        var user = User.withUsername("patient").password("unused").authorities("PATIENT").build();
        when(jwt.extractUsername("token")).thenReturn("patient");
        when(users.loadUserByUsername("patient")).thenReturn(user);
        when(jwt.isTokenValid("token", user)).thenReturn(true);
        var request = request();
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);
        filter.doFilter(request, response, chain);
        verify(chain).doFilter(request, response);
        assertEquals(user, SecurityContextHolder.getContext().getAuthentication().getPrincipal());
    }
}
