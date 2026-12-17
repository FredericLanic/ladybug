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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Ne laisse passer que les navigateurs qui ont donné le code : les autres sont
 * envoyés vers la page de saisie, ou refusés (images, sons, WebSocket).
 */
final class AccessFilter extends OncePerRequestFilter {
	private static final Logger logger = LoggerFactory.getLogger(AccessFilter.class);
	static final String COOKIE = "ladybug-access";
	static final String PATH = "/access";
	private static final String SESSION_LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
	private static final int MAX_SESSION_LENGTH = 8;

	private final AccessTokens tokens;
	private final AttemptLimiter attempts;
	private final boolean secureCookie;

	AccessFilter(AccessTokens tokens, AttemptLimiter attempts, boolean secureCookie) {
		this.tokens = tokens;
		this.attempts = attempts;
		this.secureCookie = secureCookie;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
	        throws ServletException, IOException {
		var path = request.getRequestURI().substring(request.getContextPath().length());
		if (PATH.equals(path)) {
			answerAccess(request, response);
		} else if ("/favicon.ico".equals(path) || hasValidCookie(request)) {
			chain.doFilter(request, response);
		} else if (asksForPage(request, path)) {
			var session = sessionOf(request);
			redirect(response, HttpServletResponse.SC_FOUND,
			        session.isEmpty() ? PATH : PATH + "?session=" + session);
		} else {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		}
	}

	private void answerAccess(HttpServletRequest request, HttpServletResponse response) throws IOException {
		var session = sessionOf(request);
		if (!"POST".equals(request.getMethod())) {
			show(request, response, HttpServletResponse.SC_OK, session, AccessPage.Notice.NONE);
		} else if (attempts.isExhausted()) {
			logger.warn("Code d'accès refusé : trop d'essais ratés, la porte est fermée pour une minute");
			show(request, response, 429, session, AccessPage.Notice.TOO_MANY_ATTEMPTS);
		} else if (!tokens.matches(request.getParameter("code"))) {
			attempts.recordFailure();
			logger.warn("Code d'accès refusé : mauvais code");
			show(request, response, HttpServletResponse.SC_UNAUTHORIZED, session, AccessPage.Notice.WRONG_CODE);
		} else {
			var cookie = ResponseCookie.from(COOKIE, tokens.issue()).httpOnly(true).secure(secureCookie).sameSite("Lax")
			        .path("/").maxAge(AccessTokens.LIFETIME).build();
			response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
			redirect(response, HttpServletResponse.SC_SEE_OTHER, session.isEmpty() ? "/" : "/?session=" + session);
		}
	}

	private boolean hasValidCookie(HttpServletRequest request) {
		var cookies = request.getCookies();
		return cookies != null && Arrays.stream(cookies)
		        .anyMatch(cookie -> COOKIE.equals(cookie.getName()) && tokens.isValid(cookie.getValue()));
	}

	private static boolean asksForPage(HttpServletRequest request, String path) {
		return "GET".equals(request.getMethod()) && ("/".equals(path) || "/index.html".equals(path));
	}

	/**
	 * Le code de session d'une invitation, gardé pendant la saisie ; vide s'il est absent
	 * ou suspect. Il est recopié caractère par caractère depuis une liste fixe : rien de
	 * ce que le navigateur a envoyé n'arrive tel quel dans la page.
	 */
	private static String sessionOf(HttpServletRequest request) {
		var asked = request.getParameter("session");
		if (asked == null || asked.isEmpty() || asked.length() > MAX_SESSION_LENGTH) {
			return "";
		}
		var copy = new StringBuilder();
		for (var index = 0; index < asked.length(); index++) {
			var position = SESSION_LETTERS.indexOf(asked.charAt(index));
			if (position < 0) {
				return "";
			}
			copy.append(SESSION_LETTERS.charAt(position));
		}
		return copy.toString();
	}

	private static void redirect(HttpServletResponse response, int status, String location) {
		response.setStatus(status);
		response.setHeader(HttpHeaders.LOCATION, location);
	}

	private static void show(HttpServletRequest request, HttpServletResponse response, int status, String session,
	        AccessPage.Notice notice) throws IOException {
		response.setStatus(status);
		response.setContentType(MediaType.TEXT_HTML_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
		response.getWriter().write(AccessPage.html(request.getLocale(), session, notice));
	}
}
