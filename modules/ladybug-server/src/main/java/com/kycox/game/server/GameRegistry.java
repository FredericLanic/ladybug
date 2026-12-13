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
package com.kycox.game.server;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Les parties en cours sur le serveur, leur code et le nombre de navigateurs de
 * chacune. Une partie sans navigateur est fermée et rend sa place.
 *
 * <p>La <b>partie commune</b> accueille les navigateurs qui n'ont rien choisi ;
 * les autres sont privées : seul leur code permet d'y entrer.
 *
 * <p>Appelé par les fils du réseau : chaque méthode est synchronisée.
 */
public class GameRegistry implements AutoCloseable {
	/** Sans O, 0, I ni 1, qui se confondent quand on dicte un code. */
	static final String CODE_LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	static final int CODE_LENGTH = 4;
	/** Un seul générateur pour le serveur : un code ne doit pas se deviner. */
	private static final SecureRandom RANDOM = new SecureRandom();

	private final int maxGames;
	private final IntFunction<GameSession> factory;
	private final Supplier<String> codeGenerator;
	/** La place de chaque partie, à partir de 1. */
	private final Map<GameSession, Integer> places = new LinkedHashMap<>();
	private final Map<GameSession, Integer> browsers = new HashMap<>();
	private final Map<GameSession, String> codes = new HashMap<>();
	private GameSession shared;

	public GameRegistry(int maxGames, IntFunction<GameSession> factory) {
		this(maxGames, factory, randomCodes());
	}

	GameRegistry(int maxGames, IntFunction<GameSession> factory, Supplier<String> codeGenerator) {
		this.maxGames = maxGames;
		this.factory = factory;
		this.codeGenerator = codeGenerator;
	}

	private static Supplier<String> randomCodes() {
		return () -> RANDOM.ints(CODE_LENGTH, 0, CODE_LETTERS.length())
		        .mapToObj(index -> String.valueOf(CODE_LETTERS.charAt(index))).collect(Collectors.joining());
	}

	/** Ouvre une partie privée pour un navigateur ; vide si toutes les places sont prises. */
	public synchronized Optional<GameSession> open() {
		var free = IntStream.rangeClosed(1, maxGames).filter(place -> !places.containsValue(place)).findFirst();
		if (free.isEmpty()) {
			return Optional.empty();
		}
		var game = factory.apply(free.getAsInt());
		places.put(game, free.getAsInt());
		browsers.put(game, 1);
		codes.put(game, newCode());
		return Optional.of(game);
	}

	/** La partie commune, ouverte au besoin. */
	public synchronized Optional<GameSession> joinShared() {
		if (shared != null) {
			browsers.merge(shared, 1, Integer::sum);
			return Optional.of(shared);
		}
		var opened = open();
		shared = opened.orElse(null);
		return opened;
	}

	/** Passe de sa partie à une nouvelle partie privée ; vide, sans bouger, s'il n'y a pas de place. */
	public synchronized Optional<GameSession> openFrom(GameSession current) {
		if (!hasRoomFor(current)) {
			return Optional.empty();
		}
		quit(current);
		return open();
	}

	/** Passe de sa partie à celle du code ; vide, sans bouger, si le code est inconnu. */
	public synchronized Optional<GameSession> joinFrom(GameSession current, String code) {
		var wanted = code.strip().toUpperCase(Locale.ROOT);
		var target = codes.entrySet().stream().filter(entry -> entry.getValue().equals(wanted)).map(Map.Entry::getKey)
		        .findFirst();
		target.filter(game -> game != current).ifPresent(game -> {
			browsers.merge(game, 1, Integer::sum);
			quit(current);
		});
		return target;
	}

	/** Revient à la partie commune ; vide, sans bouger, s'il faut l'ouvrir et qu'il n'y a pas de place. */
	public synchronized Optional<GameSession> sharedFrom(GameSession current) {
		if (current == shared) {
			return Optional.of(current);
		}
		if (shared == null && !hasRoomFor(current)) {
			return Optional.empty();
		}
		quit(current);
		return joinShared();
	}

	/** Le code d'une partie ouverte. */
	public synchronized String codeOf(GameSession game) {
		return codes.get(game);
	}

	/** Un navigateur part ; le dernier ferme la partie. */
	public synchronized void quit(GameSession game) {
		if (!browsers.containsKey(game)) {
			return;
		}
		if (browsers.merge(game, -1, Integer::sum) == 0) {
			browsers.remove(game);
			places.remove(game);
			codes.remove(game);
			if (game == shared) {
				shared = null;
			}
			game.close();
		}
	}

	/** Ferme toutes les parties, à l'arrêt du serveur. */
	@Override
	public synchronized void close() {
		places.keySet().forEach(GameSession::close);
		places.clear();
		browsers.clear();
		codes.clear();
		shared = null;
	}

	/** Une place est libre, ou le navigateur est seul dans sa partie et la libère en partant. */
	private boolean hasRoomFor(GameSession current) {
		return places.size() < maxGames || Integer.valueOf(1).equals(browsers.get(current));
	}

	private String newCode() {
		var code = codeGenerator.get();
		while (codes.containsValue(code)) {
			code = codeGenerator.get();
		}
		return code;
	}
}
