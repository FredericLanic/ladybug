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
package com.kycox.game.engine.model.strategy;

/**
 * Ce qui arrive quand un Ladybug est attrapé (pattern Strategy). La règle dépend
 * du nombre de Ladybug de la partie : {@link ClassicDeathRule} à un seul,
 * {@link TeamDeathRule} à plusieurs.
 */
public interface DeathRule {

	/**
	 * @param dependencies les objets partagés par les états du jeu
	 * @return la règle qui convient au nombre de Ladybug de la partie
	 */
	static DeathRule of(GameModelDependencies dependencies) {
		return dependencies.ladybugs().getLadybugs().size() > 1 ? new TeamDeathRule(dependencies)
		        : new ClassicDeathRule(dependencies);
	}

	/**
	 * La règle qui suit le nombre de Ladybug en jeu : elle est choisie à chaque
	 * appel, donc au départ de la partie et non à la construction des états.
	 *
	 * @param dependencies les objets partagés par les états du jeu
	 * @return une règle qui choisit entre la règle classique et la règle d'équipe
	 */
	static DeathRule following(GameModelDependencies dependencies) {
		return new ChosenDeathRule(dependencies);
	}

	/** Un battement de jeu, avant les actions des personnages. */
	default void beat() {
	}

	/** Au moins un Ladybug vient d'être attrapé. */
	void ladybugsCaught();

	/** Déplace les Ladybug. */
	void moveLadybugs();

	/** Vrai si la partie s'arrête pour montrer l'agonie. */
	boolean isAgonyScene();

	/** Vrai si la partie s'arrête parce que Ladybug est mort. */
	boolean isDeathScene();

	/** Vrai au battement où le son de l'agonie doit partir. */
	boolean isDyingSoundStarting();

	/** Le niveau change : les morts en cours sont réglées avant de repartir. */
	default void settleDeaths() {
	}
}
