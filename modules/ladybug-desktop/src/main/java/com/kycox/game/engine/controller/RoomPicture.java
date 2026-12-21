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

import com.kycox.game.body.ladybug.LadybugColor;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Ce que l'écran de la salle du serveur montre, tel que le serveur l'annonce : l'écran
 * dessine cette photo, il ne parle jamais au serveur.
 *
 * @param code            le code de la session, à donner aux invités
 * @param invitation      le lien d'invitation ; vide si le poste ignore l'adresse du serveur
 * @param seats           les joueurs, dans l'ordre d'arrivée
 * @param ladybugCount    le nombre de Ladybug de la partie
 * @param expectedPlayers le nombre de joueurs attendus ; 0 : pas encore choisi
 * @param countdown       les secondes avant le départ ; 0 : pas de décompte
 * @param canLaunch       vrai quand ce poste est l'organisateur et que la partie peut partir
 * @param ladybugColors   la couleur de chaque Ladybug, par son nom
 * @param refusal         la dernière demande que le serveur a refusée
 */
public record RoomPicture(String code, String invitation, List<Seat> seats, int ladybugCount, int expectedPlayers, int countdown,
        boolean canLaunch, Map<String, LadybugColor> ladybugColors, Optional<Refusal> refusal) {

	/** Un joueur ; {@code character} est {@code null} s'il regarde. */
	public record Seat(String playerName, String character, boolean ready, boolean organizer, boolean mine) {
	}

	/** @return ma place dans la salle ; vide tant que le serveur ne m'y a pas inscrit */
	public Optional<Seat> mySeat() {
		return seats.stream().filter(Seat::mine).findFirst();
	}

	/** Pourquoi le serveur a dit non. */
	public enum Refusal {
		CHARACTER_TAKEN, PLAYER_COUNT, LADYBUG_COUNT, CANNOT_START, OTHER
	}

	public RoomPicture {
		seats = List.copyOf(seats);
		ladybugColors = Map.copyOf(ladybugColors);
	}
}
