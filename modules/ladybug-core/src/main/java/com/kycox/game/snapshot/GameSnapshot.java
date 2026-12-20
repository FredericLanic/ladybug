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

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.constant.sounds.Sounds;

import java.util.List;

/**
 * Une photo figée de la partie, prise à la fin de chaque battement : tout ce
 * que les vues, les sons et le journal des tests ont besoin de savoir, et rien
 * d'autre.
 *
 * <p>Étape 4.6 (pattern Snapshot) : les lecteurs ne voient plus le modèle
 * vivant, seulement cette photo, que personne ne peut modifier (des
 * {@code record} et des listes non modifiables). C'est aussi ce que l'hôte
 * enverra aux autres postes en réseau (étape 9). Voir
 * {@code doc/patterns/snapshot.md}.</p>
 *
 * @param status         statut de la partie (présentation, en jeu, fin de niveau…)
 * @param numLevel       numéro du niveau
 * @param score          score de la partie
 * @param nbrPlayers     1 (Ladybug) plus un par fantôme joué par un humain
 * @param ladybugs       les Ladybug de la partie, dans l'ordre du groupe, au moins un
 * @param ghosts         les fantômes, dans l'ordre du groupe
 * @param maze           le labyrinthe
 * @param litLampMode    mode lampe (cercle de lumière autour des joueurs)
 * @param levelRendering style de dessin des murs
 * @param scoreMessages  messages de score affichés dans le labyrinthe
 * @param sounds         sons demandés pendant ce battement, dans l'ordre de l'énumération
 */
public record GameSnapshot(GameStatus status, int numLevel, int score, int nbrPlayers, List<LadybugSnapshot> ladybugs,
        List<GhostSnapshot> ghosts, MazeSnapshot maze, boolean litLampMode, LevelRendering levelRendering,
        List<ScoreMessageSnapshot> scoreMessages, List<Sounds> sounds) {

	public GameSnapshot {
		ladybugs = List.copyOf(ladybugs);
		ghosts = List.copyOf(ghosts);
		scoreMessages = List.copyOf(scoreMessages);
		sounds = List.copyOf(sounds);
	}

	/** La photo d'une partie à un seul Ladybug. */
	public GameSnapshot(GameStatus status, int numLevel, int score, int nbrPlayers, LadybugSnapshot ladybug,
	        List<GhostSnapshot> ghosts, MazeSnapshot maze, boolean litLampMode, LevelRendering levelRendering,
	        List<ScoreMessageSnapshot> scoreMessages, List<Sounds> sounds) {
		this(status, numLevel, score, nbrPlayers, List.of(ladybug), ghosts, maze, litLampMode, levelRendering,
		        scoreMessages, sounds);
	}

	/** Le premier Ladybug du groupe : le seul que l'écran du bureau montre pour l'instant. */
	public LadybugSnapshot ladybug() {
		return ladybugs.get(0);
	}

	/**
	 * Le Ladybug que suivent les écrans d'un poste : le premier d'un joueur encore en
	 * jeu, sinon le premier d'un joueur, sinon le premier du groupe.
	 */
	public LadybugSnapshot playerLadybug() {
		var held = ladybugs.stream().filter(LadybugSnapshot::countsLives).toList();
		return held.stream().filter(ladybug -> ladybug.status() != LadybugStatus.DEAD).findFirst()
		        .orElseGet(() -> held.isEmpty() ? ladybug() : held.getFirst());
	}

	/**
	 * La vue à la première personne n'a qu'une caméra : elle demande un joueur seul,
	 * qui dirige un Ladybug. Sans aucun joueur sur les Ladybug, leurs vies comptent
	 * toutes : un Ladybug unique convient alors aussi.
	 */
	public boolean allowsFirstPersonView() {
		return ghosts.stream().noneMatch(GhostSnapshot::countsLives)
		        && ladybugs.stream().filter(LadybugSnapshot::countsLives).count() == 1;
	}

	/** Les fantômes joués par des humains, dans l'ordre du groupe (vide en solo). */
	public List<GhostSnapshot> humanGhosts() {
		return ghosts.stream().filter(ghost -> !ghost.computed()).toList();
	}

	/** Vrai pendant une partie (et non pendant la présentation ou un changement de niveau). */
	public boolean isInGame() {
		return is(GameStatus.IN_GAME);
	}

	/** Vrai si la partie est dans ce statut. */
	public boolean is(GameStatus expected) {
		return status == expected;
	}

	/** Vrai si ce son a été demandé pendant ce battement. */
	public boolean hasSound(Sounds sound) {
		return sounds.contains(sound);
	}
}
