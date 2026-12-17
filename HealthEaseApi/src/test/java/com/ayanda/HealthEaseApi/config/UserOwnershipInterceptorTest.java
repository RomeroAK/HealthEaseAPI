package com.ayanda.HealthEaseApi.config;

import com.ayanda.HealthEaseApi.additional.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerMapping;
import java.util.Map;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserOwnershipInterceptorTest {
    private final UserOwnershipInterceptor interceptor = new UserOwnershipInterceptor();
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    private MockHttpServletRequest request(String id) {
        var request = new MockHttpServletRequest();
        request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("userId", id));
        return request;
    }
    private void authenticate() {
        UserPrincipal principal = mock(UserPrincipal.class);
        when(principal.getId()).thenReturn(101L);
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }
    @Test void ownerAllowed() throws Exception {
        authenticate();
        assertTrue(interceptor.preHandle(request("101"), new MockHttpServletResponse(), new Object()));
    }
    @Test void otherUserForbidden() throws Exception {
        authenticate();
        var response = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(request("102"), response, new Object()));
        assertEquals(403, response.getStatus());
    }
    @Test void anonymousRejected() throws Exception {
        var response = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(request("101"), response, new Object()));
        assertEquals(401, response.getStatus());
    }
}
