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

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/** Branche les en-têtes de sécurité, juste après la lecture des en-têtes du proxy. */
@Configuration
public class SecurityHeadersConfiguration {
	/** Avant le code d'accès, pour que ses refus aient eux aussi ces en-têtes. */
	public static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 1;

	@Bean
	public FilterRegistrationBean<SecurityHeadersFilter> securityHeadersFilter() {
		var registration = new FilterRegistrationBean<>(new SecurityHeadersFilter());
		registration.setOrder(ORDER);
		return registration;
	}
}
