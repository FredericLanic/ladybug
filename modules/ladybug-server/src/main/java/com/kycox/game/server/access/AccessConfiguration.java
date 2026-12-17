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

import java.time.Clock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Branche le code d'accès. Sans {@code ladybug.access.code}, le serveur reste
 * ouvert (jeu en local) ; avec {@code ladybug.access.required} (serveur en
 * ligne), il refuse alors de démarrer. {@code ladybug.access.secureCookie=false}
 * laisse le cookie passer en {@code http}, pour un Wi-Fi privé seulement.
 */
@Configuration
public class AccessConfiguration {
	static final int MIN_LENGTH = 10;
	private static final Logger logger = LoggerFactory.getLogger(AccessConfiguration.class);

	@Bean
	public FilterRegistrationBean<AccessFilter> accessFilter(@Value("${ladybug.access.code:}") String code,
	        @Value("${ladybug.access.required:false}") boolean required,
	        @Value("${ladybug.access.secureCookie:true}") boolean secureCookie) {
		var open = code.isBlank();
		if (open && required) {
			throw new IllegalStateException("ladybug.access.required is set but ladybug.access.code is empty");
		}
		if (!open && code.length() < MIN_LENGTH) {
			throw new IllegalStateException("ladybug.access.code needs at least " + MIN_LENGTH + " characters");
		}
		if (required && !secureCookie) {
			throw new IllegalStateException("ladybug.access.secureCookie=false is for a private network, not for an online server");
		}
		logger.info("Access code {}", open ? "not set: anyone who reaches the server can play" : "required");
		var clock = Clock.systemUTC();
		var registration = new FilterRegistrationBean<>(
		        new AccessFilter(new AccessTokens(code, clock), new AttemptLimiter(clock), secureCookie));
		// après la lecture des en-têtes du proxy et les en-têtes de sécurité
		registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 2);
		registration.setEnabled(!open);
		return registration;
	}
}
