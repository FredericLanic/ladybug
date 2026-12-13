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

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/**
 * Les parties en cours sur le serveur, et le nombre de navigateurs de chacune.
 * Une partie sans navigateur est fermée et rend sa place.
 *
 * <p>Appelé par les fils du réseau : chaque méthode est synchronisée.
 */
public class GameRegistry implements AutoCloseable {
	private final int maxGames;
	private final IntFunction<GameSession> factory;
	/** La place de chaque partie, à partir de 1. */
	private final Map<GameSession, Integer> places = new LinkedHashMap<>();
	private final Map<GameSession, Integer> browsers = new HashMap<>();

	public GameRegistry(int maxGames, IntFunction<GameSession> factory) {
		this.maxGames = maxGames;
		this.factory = factory;
	}

	/** Ouvre une partie pour un navigateur ; vide si toutes les places sont prises. */
	public synchronized Optional<GameSession> open() {
		var free = IntStream.rangeClosed(1, maxGames).filter(place -> !places.containsValue(place)).findFirst();
		if (free.isEmpty()) {
			return Optional.empty();
		}
		var game = factory.apply(free.getAsInt());
		places.put(game, free.getAsInt());
		browsers.put(game, 1);
		return Optional.of(game);
	}

	/** La partie commune, tant qu'il n'y a pas de codes de session : la première ouverte, ou une nouvelle. */
	public synchronized Optional<GameSession> joinShared() {
		var shared = places.keySet().stream().findFirst();
		shared.ifPresent(game -> browsers.merge(game, 1, Integer::sum));
		return shared.isPresent() ? shared : open();
	}

	/** Un navigateur part ; le dernier ferme la partie. */
	public synchronized void quit(GameSession game) {
		if (browsers.merge(game, -1, Integer::sum) == 0) {
			browsers.remove(game);
			places.remove(game);
			game.close();
		}
	}

	/** Ferme toutes les parties, à l'arrêt du serveur. */
	@Override
	public synchronized void close() {
		places.keySet().forEach(GameSession::close);
		places.clear();
		browsers.clear();
	}
}
