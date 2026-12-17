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
package com.kycox.game.server.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class SecurityHeadersFilterTest {
	private final SecurityHeadersFilter filter = new SecurityHeadersFilter();

	@Test
	void everyResponseCarriesTheSecurityHeaders() throws Exception {
		var response = new MockHttpServletResponse();
		var chain = new MockFilterChain();

		filter.doFilter(new MockHttpServletRequest("GET", "/"), response, chain);

		assertThat(response.getHeader("Content-Security-Policy")).isEqualTo(SecurityHeadersFilter.CONTENT_SECURITY_POLICY)
		        .contains("default-src 'self'", "worker-src 'self' blob:", "frame-ancestors 'none'");
		assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
		assertThat(response.getHeader("X-Frame-Options")).isEqualTo("DENY");
		assertThat(response.getHeader("Referrer-Policy")).isEqualTo("no-referrer");
		assertThat(chain.getRequest()).isNotNull();
	}

	@Test
	void httpsIsRememberedOnlyOverHttps() throws Exception {
		var plain = new MockHttpServletResponse();
		var secure = new MockHttpServletResponse();
		var request = new MockHttpServletRequest("GET", "/");
		request.setSecure(true);

		filter.doFilter(new MockHttpServletRequest("GET", "/"), plain, new MockFilterChain());
		filter.doFilter(request, secure, new MockFilterChain());

		assertThat(plain.getHeader("Strict-Transport-Security")).isNull();
		assertThat(secure.getHeader("Strict-Transport-Security")).isEqualTo(SecurityHeadersFilter.STRICT_TRANSPORT_SECURITY);
	}
}
