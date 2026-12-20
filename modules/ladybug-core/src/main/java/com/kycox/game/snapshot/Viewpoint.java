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
package com.kycox.game.snapshot;

import com.kycox.game.tools.Position;

import java.util.List;
import java.util.Optional;

/**
 * D'où la photo est regardée : sur un jeu local, personne en particulier
 * ({@link #LOCAL}) ; en réseau, depuis un poste, qui joue un personnage ou regarde.
 */
public sealed interface Viewpoint {

	Viewpoint LOCAL = new Local();

	/** Centres des lumières reçues, en pixels ; vide : la règle de visibilité les calcule. */
	List<Position> lamps();

	/** Le nom du personnage joué à ce poste, s'il y en a un qui le distingue des autres. */
	Optional<String> own();

	/** Vrai si les écrans de ce poste peuvent suivre ce personnage de près. */
	boolean mayFollow(String name);

	/** Vrai si la photo montre tous les personnages ; en réseau, la lampe en cache. */
	boolean showsEveryone();

	record Local() implements Viewpoint {

		@Override
		public List<Position> lamps() {
			return List.of();
		}

		@Override
		public Optional<String> own() {
			return Optional.empty();
		}

		@Override
		public boolean mayFollow(String name) {
			return true;
		}

		@Override
		public boolean showsEveryone() {
			return true;
		}
	}

	/**
	 * @param character le personnage de ce poste, ou {@code null} pour un spectateur
	 * @param lamps     les lumières envoyées par le serveur
	 */
	record Remote(String character, List<Position> lamps) implements Viewpoint {

		public Remote {
			lamps = List.copyOf(lamps);
		}

		@Override
		public Optional<String> own() {
			return Optional.ofNullable(character);
		}

		@Override
		public boolean mayFollow(String name) {
			return name.equals(character);
		}

		@Override
		public boolean showsEveryone() {
			// le serveur n'envoie des lumières que lorsqu'il cache quelque chose
			return lamps.isEmpty();
		}
	}
}
