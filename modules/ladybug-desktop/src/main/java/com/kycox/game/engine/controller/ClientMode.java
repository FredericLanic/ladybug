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
package com.kycox.game.engine.controller;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.launcher.GuiComponent;

import java.util.Optional;

/**
 * Où en est ce poste : au jeu local, ou dans la salle d'une session du serveur. Le mode ne
 * dépend pas de l'état que le jeu local annonce (en ligne il reste au menu) : c'est lui qui dit
 * qui reçoit les ordres et quel écran montrer.
 *
 * <p>Tout se passe dans le fil de l'affichage.
 */
@GuiComponent
public class ClientMode {
	/** Comment la salle s'est fermée. */
	public enum Closure {
		/** Le joueur est parti. */
		LEFT,
		/** La liaison avec le serveur s'est coupée. */
		LOST
	}

	private final OnlineGames games;
	private OnlineRoom room;
	private OnlineGame game;
	private Closure closure;

	public ClientMode(OnlineGames games) {
		this.games = games;
	}

	/** @return la salle du serveur où se trouve ce poste ; vide au jeu local */
	public Optional<OnlineRoom> onlineRoom() {
		return Optional.ofNullable(room);
	}

	/** @return vrai tant qu'une partie du serveur se joue sur ce poste (et non plus seulement sa salle) */
	public boolean inOnlineGame() {
		return game != null && game.isPlaying();
	}

	/** @return la partie de la session du serveur ; vide au jeu local */
	public Optional<OnlineGame> onlineGame() {
		return Optional.ofNullable(game);
	}

	/** Le poste entre dans la salle de cette session. */
	public void enterOnlineRoom(OnlineSession session) {
		room = new OnlineRoom(session);
		game = games.open(session);
		closure = null;
	}

	/**
	 * Lit les messages du serveur et rend les images dont l'heure est venue ; ferme la salle si le
	 * joueur est parti ou si la liaison est coupée.
	 */
	public void refresh() {
		if (room == null) {
			return;
		}
		game.receive(room.refresh());
		game.beat();
		if (room.hasLeft()) {
			close(Closure.LEFT);
		} else if (room.isLost()) {
			room.disconnect();
			close(Closure.LOST);
		}
	}

	/** La salle ne peut plus être lue : la liaison est coupée et le poste revient au jeu local. */
	public void abandonOnlineRoom() {
		if (room != null) {
			room.disconnect();
			close(Closure.LOST);
		}
	}

	/** Le joueur quitte la salle et le serveur : retour au jeu local. */
	public void leaveOnlineRoom() {
		if (room != null) {
			room.quit();
			close(Closure.LEFT);
		}
	}

	/** @return comment la salle vient de se fermer, une seule fois */
	public Optional<Closure> takeClosure() {
		var taken = Optional.ofNullable(closure);
		closure = null;
		return taken;
	}

	private void close(Closure how) {
		room = null;
		game = null;
		closure = how;
	}
}
