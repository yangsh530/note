package com.yangsh.note.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import javax.servlet.http.Cookie;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecentNoteCookieTest {

    private final RecentNoteCookie recentNoteCookie = new RecentNoteCookie();

    @Test
    void readParsesIdsInOrder() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("recentNotes", "12-7-3"));

        assertThat(recentNoteCookie.read(request)).containsExactly(12L, 7L, 3L);
    }

    @Test
    void readIgnoresInvalidValuesAndDuplicates() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("recentNotes", "12-abc--7-12-3"));

        assertThat(recentNoteCookie.read(request)).containsExactly(12L, 7L, 3L);
    }

    @Test
    void readTruncatesToFive() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("recentNotes", "1-2-3-4-5-6"));

        assertThat(recentNoteCookie.read(request))
                .containsExactly(1L, 2L, 3L, 4L, 5L);
    }

    @Test
    void readReturnsEmptyWhenCookieMissing() {
        assertThat(recentNoteCookie.read(new MockHttpServletRequest())).isEmpty();
    }

    @Test
    void pushMovesToHeadAndDedupes() {
        assertThat(recentNoteCookie.push(Arrays.asList(2L, 3L), 2L)).containsExactly(2L, 3L);
        assertThat(recentNoteCookie.push(Arrays.asList(2L, 3L), 4L)).containsExactly(4L, 2L, 3L);
    }

    @Test
    void pushTruncatesToFive() {
        List<Long> ids = Arrays.asList(1L, 2L, 3L, 4L, 5L);

        assertThat(recentNoteCookie.push(ids, 6L))
                .containsExactly(6L, 1L, 2L, 3L, 4L);
    }

    @Test
    void removeRemovesOnlyMatchingId() {
        assertThat(recentNoteCookie.remove(Arrays.asList(3L, 2L, 1L), 2L)).containsExactly(3L, 1L);
        assertThat(recentNoteCookie.remove(Arrays.asList(3L, 1L), 2L)).containsExactly(3L, 1L);
    }

    @Test
    void clearExpiresCookie() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        recentNoteCookie.clear(response);

        String header = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(header)
                .contains("recentNotes=")
                .contains("Path=/")
                .contains("HttpOnly")
                .contains("SameSite=Lax")
                .contains("Max-Age=0");
    }

    @Test
    void writeSetsSessionCookieAttributes() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        recentNoteCookie.write(response, Arrays.asList(1L, 2L));

        String header = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(header)
                .contains("recentNotes=1-2")
                .contains("Path=/")
                .contains("HttpOnly")
                .contains("SameSite=Lax")
                .doesNotContain("Max-Age");
    }
}
