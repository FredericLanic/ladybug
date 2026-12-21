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
package com.kycox.game.online;

import com.kycox.game.client.GameTransport;
import com.kycox.game.client.ServerAddress;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/** Ouvre la liaison avec le serveur ; un test en donne une fausse, sans réseau. */
@FunctionalInterface
public interface TransportOpener {
	/**
	 * @param cookie   rendu par la page d'accès ; vide si le serveur est ouvert
	 * @param listener prévenu de ce qui arrive
	 * @return la liaison ouverte ; en échec si le serveur ne répond pas ou refuse
	 */
	CompletableFuture<GameTransport> open(ServerAddress server, Optional<String> cookie,
	        GameTransport.Listener listener);
}
