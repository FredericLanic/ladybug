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
package com.kycox.game.menu;

import java.util.function.Consumer;

/** Ce que le menu demande au jeu, sans savoir qui le fait. */
public interface MenuActions {

	void playSolo(MenuSettings settings);

	/** Ouvre la salle où plusieurs personnes jouent sur le même poste. */
	void playLocalMultiplayer(MenuSettings settings);

	/** @return vrai si « Multijoueur web » peut être choisi */
	boolean isOnlineAvailable();

	/**
	 * Se connecte au serveur et y crée une session attendant ce nombre de joueurs. Rend la main tout de suite ;
	 * l'avancement arrive par {@code progress}, sur le fil de l'affichage.
	 */
	void createOnline(MenuSettings settings, int expectedPlayers, Consumer<OnlineProgress> progress);

	/** Se connecte au serveur et y rejoint la session de ce code ; même contrat que {@link #createOnline}. */
	void joinOnline(String code, Consumer<OnlineProgress> progress);

	/** Dans la salle du serveur, change la lampe et le niveau de départ ; le serveur n'écoute que l'organisateur. */
	void changeRoomSettings(MenuSettings settings);

	/** Abandonne la connexion en cours, ou quitte la session. */
	void cancelOnline();

	void quit();
}
