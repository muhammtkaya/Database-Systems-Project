package com.etu.expensemanagement.security;

import com.etu.expensemanagement.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtAuthTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";

    private final JwtService jwt = new JwtService(SECRET, 60);
    private final JwtAuthInterceptor interceptor = new JwtAuthInterceptor(jwt);

    @Test
    void issuedToken_roundTrips() {
        assertThat(jwt.parseEmployeeId(jwt.issue(109))).isEqualTo(109L);
    }

    @Test
    void tokenSignedWithAnotherSecret_isRejected() {
        JwtService other = new JwtService(SECRET + "-other", 60);
        assertThatThrownBy(() -> other.parseEmployeeId(jwt.issue(1))).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void expiredToken_isRejected() {
        JwtService expired = new JwtService(SECRET, -1); // negative lifetime = already expired
        assertThatThrownBy(() -> expired.parseEmployeeId(expired.issue(1))).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void garbageToken_isRejected() {
        assertThatThrownBy(() -> jwt.parseEmployeeId("abc")).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void tooShortSecret_failsAtStartup() {
        assertThatThrownBy(() -> new JwtService("short", 60)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void interceptor_withoutHeader_isUnauthorized() {
        assertThatThrownBy(() -> interceptor.preHandle(
                new MockHttpServletRequest("GET", "/api/x"), new MockHttpServletResponse(), new Object()))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void interceptor_withBadToken_isUnauthorized() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/x");
        req.addHeader("Authorization", "Bearer not-a-token");
        assertThatThrownBy(() -> interceptor.preHandle(req, new MockHttpServletResponse(), new Object()))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void interceptor_withValidToken_setsTheEmployee() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/x");
        req.addHeader("Authorization", "Bearer " + jwt.issue(109));
        assertThat(interceptor.preHandle(req, new MockHttpServletResponse(), new Object())).isTrue();
        assertThat(req.getAttribute(RequestAttributeCurrentUser.ATTRIBUTE)).isEqualTo(109L);
    }

    @Test
    void interceptor_letsCorsPreflightThrough() {
        MockHttpServletRequest req = new MockHttpServletRequest("OPTIONS", "/api/x");
        assertThat(interceptor.preHandle(req, new MockHttpServletResponse(), new Object())).isTrue();
    }
}