package dev.khmercraft.security.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class AccessTokenResolverTest {

    private final AccessTokenResolver resolver = new AccessTokenResolver();

    @Test
    void readsBearerHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer header.token.value");

        assertThat(resolver.resolve(request)).contains("header.token.value");
    }

    @Test
    void bearerSchemeIsCaseInsensitive() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "bearer header.token.value");

        assertThat(resolver.resolve(request)).contains("header.token.value");
    }

    @Test
    void readsAccessCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("other", "x"), new Cookie("khmercraft_access", "cookie.token.value"));

        assertThat(resolver.resolve(request)).contains("cookie.token.value");
    }

    @Test
    void headerWinsOverCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer header.token.value");
        request.setCookies(new Cookie("khmercraft_access", "cookie.token.value"));

        assertThat(resolver.resolve(request)).contains("header.token.value");
    }

    @Test
    void nonBearerOrEmptyHeaderFallsBackToCookie() {
        MockHttpServletRequest basic = new MockHttpServletRequest();
        basic.addHeader("Authorization", "Basic dXNlcjpwYXNz");
        basic.setCookies(new Cookie("khmercraft_access", "cookie.token.value"));
        MockHttpServletRequest empty = new MockHttpServletRequest();
        empty.addHeader("Authorization", "Bearer   ");
        empty.setCookies(new Cookie("khmercraft_access", "cookie.token.value"));

        assertThat(resolver.resolve(basic)).contains("cookie.token.value");
        assertThat(resolver.resolve(empty)).contains("cookie.token.value");
    }

    @Test
    void ignoresRefreshCookieAndBlankAccessCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("khmercraft_refresh", "opaque"), new Cookie("khmercraft_access", " "));

        assertThat(resolver.resolve(request)).isEmpty();
    }

    @Test
    void emptyWhenNothingPresented() {
        assertThat(resolver.resolve(new MockHttpServletRequest())).isEmpty();
    }
}
