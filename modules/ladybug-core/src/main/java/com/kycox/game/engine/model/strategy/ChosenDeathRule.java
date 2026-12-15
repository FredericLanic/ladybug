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
 * La règle de mort qui suit le nombre de Ladybug en jeu : à un seul, la règle
 * classique ; à plusieurs, la règle d'équipe. Le choix se fait à chaque appel,
 * pas à la construction : le nombre est réglé au départ de la partie, après la
 * création des états du jeu.
 */
final class ChosenDeathRule implements DeathRule {
	private final GameModelDependencies dependencies;
	private final DeathRule classic;
	private final DeathRule team;

	ChosenDeathRule(GameModelDependencies dependencies) {
		this.dependencies = dependencies;
		this.classic = new ClassicDeathRule(dependencies);
		this.team = new TeamDeathRule(dependencies);
	}

	private DeathRule current() {
		return dependencies.ladybugs().getLadybugs().size() > 1 ? team : classic;
	}

	@Override
	public void beat() {
		current().beat();
	}

	@Override
	public void ladybugsCaught() {
		current().ladybugsCaught();
	}

	@Override
	public void moveLadybugs() {
		current().moveLadybugs();
	}

	@Override
	public boolean isAgonyScene() {
		return current().isAgonyScene();
	}

	@Override
	public boolean isDeathScene() {
		return current().isDeathScene();
	}

	@Override
	public boolean isDyingSoundStarting() {
		return current().isDyingSoundStarting();
	}

	@Override
	public void settleDeaths() {
		current().settleDeaths();
	}
}
