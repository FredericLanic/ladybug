/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.kycox.game.server.access;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.time.Duration;
import java.util.Locale;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AccessFilterTest {
	private static final String CODE = "coccinelle-42";

	private final MutableClock clock = new MutableClock();
	private final AccessTokens tokens = new AccessTokens(CODE, clock);
	private final AccessFilter filter = new AccessFilter(tokens, new AttemptLimiter(clock), true);

	@Test
	void aPageWithoutCookieGoesToTheCodePageAndKeepsTheInvitation() throws Exception {
		var request = new MockHttpServletRequest("GET", "/");
		request.addParameter("session", "AB23");

		var response = send(request, false);

		assertThat(response.getStatus()).isEqualTo(302);
		assertThat(response.getHeader("Location")).isEqualTo("/access?session=AB23");
		assertThat(send(new MockHttpServletRequest("GET", "/index.html"), false).getHeader("Location"))
		        .isEqualTo("/access");
	}

	@Test
	void everythingElseIsRefusedWithoutCookie() throws Exception {
		assertThat(send(new MockHttpServletRequest("GET", "/game"), false).getStatus()).isEqualTo(401);
		assertThat(send(new MockHttpServletRequest("GET", "/assets/index.js"), false).getStatus()).isEqualTo(401);
		assertThat(send(new MockHttpServletRequest("POST", "/"), false).getStatus()).isEqualTo(401);
		send(new MockHttpServletRequest("GET", "/favicon.ico"), true);
	}

	@Test
	void theCodePageSpeaksTheBrowserLanguage() throws Exception {
		var french = new MockHttpServletRequest("GET", "/access");
		french.addPreferredLocale(Locale.FRANCE);

		assertThat(send(french, false).getContentAsString()).contains("Code d’accès");
		assertThat(send(new MockHttpServletRequest("GET", "/access"), false).getContentAsString())
		        .contains("Access code");
	}

	@Test
	void theRightCodeGivesACookieThatOpensTheGame() throws Exception {
		var response = send(attempt(CODE, "AB23"), false);

		assertThat(response.getStatus()).isEqualTo(303);
		assertThat(response.getHeader("Location")).isEqualTo("/?session=AB23");
		assertThat(response.getHeader("Set-Cookie")).contains("HttpOnly", "Secure", "SameSite=Lax", "Path=/");
		var value = response.getHeader("Set-Cookie").split(";")[0].split("=", 2)[1];
		send(withCookie(value), true);
	}

	@Test
	void onAPrivateNetworkTheCookieMayTravelWithoutHttps() throws Exception {
		var plain = new AccessFilter(tokens, new AttemptLimiter(clock), false);
		var response = new MockHttpServletResponse();

		plain.doFilter(attempt(CODE, null), response, new MockFilterChain());

		assertThat(response.getHeader("Set-Cookie")).contains("HttpOnly", "SameSite=Lax").doesNotContain("Secure");
	}

	@Test
	void anInvitationThatIsNotACodeIsDropped() throws Exception {
		var response = send(attempt(CODE, "//evil.example\">"), false);

		assertThat(response.getHeader("Location")).isEqualTo("/");
	}

	@Test
	void theInvitationIsNeverCopiedIntoThePageUnlessItIsACode() throws Exception {
		var trap = new MockHttpServletRequest("GET", "/access");
		trap.addParameter("session", "\"><script>alert(1)</script>");
		var tooLong = new MockHttpServletRequest("GET", "/access");
		tooLong.addParameter("session", "ABCDEFGHI");
		var empty = new MockHttpServletRequest("GET", "/access");
		empty.addParameter("session", "");
		var good = new MockHttpServletRequest("GET", "/access");
		good.addParameter("session", "aB2");

		assertThat(send(trap, false).getContentAsString()).doesNotContain("<script>").contains("name=\"session\" value=\"\"");
		assertThat(send(tooLong, false).getContentAsString()).contains("name=\"session\" value=\"\"");
		assertThat(send(empty, false).getContentAsString()).contains("name=\"session\" value=\"\"");
		assertThat(send(good, false).getContentAsString()).contains("name=\"session\" value=\"aB2\"");
	}

	@Test
	void aWrongCodeGivesNothing() throws Exception {
		for (var wrong : new String[] { "coccinelle-43", null }) {
			var response = send(attempt(wrong, null), false);

			assertThat(response.getStatus()).isEqualTo(401);
			assertThat(response.getHeader("Set-Cookie")).isNull();
			assertThat(response.getContentAsString()).contains("Wrong code.");
		}
	}

	@Test
	void refusedCodesAreWrittenInTheLogWithoutTheCode() throws Exception {
		var logger = (Logger) LoggerFactory.getLogger(AccessFilter.class);
		var appender = new ListAppender<ILoggingEvent>();
		appender.start();
		logger.addAppender(appender);
		try {
			for (var turn = 0; turn < AttemptLimiter.MAX_FAILURES; turn++) {
				send(attempt("secret-wrong-code", null), false);
			}
			send(attempt(CODE, null), false);
		} finally {
			logger.detachAppender(appender);
		}

		var messages = appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
		assertThat(messages).hasSize(AttemptLimiter.MAX_FAILURES + 1);
		assertThat(messages).anyMatch(message -> message.contains("mauvais code"));
		assertThat(messages.getLast()).contains("trop d'essais");
		assertThat(String.join(" ", messages)).doesNotContain("secret-wrong-code").doesNotContain(CODE);
	}

	@Test
	void forgedOrOutdatedCookiesAreRefused() throws Exception {
		var other = new AccessTokens("another-code-1", clock).issue();
		var old = tokens.issue();
		var forged = "9999999999." + old.substring(old.indexOf('.') + 1);

		for (var value : new String[] { other, forged, "nonsense" }) {
			assertThat(send(withCookie(value), false).getStatus()).isEqualTo(401);
		}
		clock.advance(AccessTokens.LIFETIME.plusSeconds(1));
		assertThat(send(withCookie(old), false).getStatus()).isEqualTo(401);
	}

	@Test
	void tooManyWrongCodesCloseTheDoorForAMinute() throws Exception {
		for (var turn = 0; turn < AttemptLimiter.MAX_FAILURES; turn++) {
			send(attempt("wrong", null), false);
		}

		var blocked = send(attempt(CODE, null), false);
		assertThat(blocked.getStatus()).isEqualTo(429);
		assertThat(blocked.getContentAsString()).contains("Too many attempts");

		clock.advance(Duration.ofMinutes(1));
		assertThat(send(attempt(CODE, null), false).getStatus()).isEqualTo(303);
	}

	private static MockHttpServletRequest attempt(String code, String session) {
		var request = new MockHttpServletRequest("POST", "/access");
		if (code != null) {
			request.addParameter("code", code);
		}
		if (session != null) {
			request.addParameter("session", session);
		}
		return request;
	}

	private static MockHttpServletRequest withCookie(String value) {
		var request = new MockHttpServletRequest("GET", "/game");
		request.setCookies(new Cookie(AccessFilter.COOKIE, value));
		return request;
	}

	private MockHttpServletResponse send(MockHttpServletRequest request, boolean passes)
	        throws ServletException, IOException {
		var response = new MockHttpServletResponse();
		var chain = new MockFilterChain();

		filter.doFilter(request, response, chain);

		assertThat(chain.getRequest() != null).isEqualTo(passes);
		return response;
	}
}
