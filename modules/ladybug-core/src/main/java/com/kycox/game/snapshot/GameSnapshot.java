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
import java.util.Optional;
import java.util.stream.Stream;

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
 * @param ladybugs       les Ladybug de la partie, dans l'ordre du groupe ; en réseau avec la
 *                       lampe, seulement ceux que le poste voit
 * @param ghosts         les fantômes, dans l'ordre du groupe
 * @param maze           le labyrinthe
 * @param litLampMode    mode lampe (cercle de lumière autour des joueurs)
 * @param levelRendering style de dessin des murs
 * @param scoreMessages  messages de score affichés dans le labyrinthe
 * @param sounds         sons demandés pendant ce battement, dans l'ordre de l'énumération
 * @param lives          les vies des joueurs, Ladybug puis fantômes
 * @param viewpoint      d'où la photo est regardée
 * @param opening        ce qu'il faut écrire au départ d'une partie
 */
public record GameSnapshot(GameStatus status, int numLevel, int score, int nbrPlayers, List<LadybugSnapshot> ladybugs,
        List<GhostSnapshot> ghosts, MazeSnapshot maze, boolean litLampMode, LevelRendering levelRendering,
        List<ScoreMessageSnapshot> scoreMessages, List<Sounds> sounds, List<LivesSnapshot> lives,
        Viewpoint viewpoint, OpeningStep opening) {

	public GameSnapshot {
		ladybugs = List.copyOf(ladybugs);
		ghosts = List.copyOf(ghosts);
		scoreMessages = List.copyOf(scoreMessages);
		sounds = List.copyOf(sounds);
		lives = List.copyOf(lives);
	}

	/** Une photo prise hors du départ d'une partie. */
	public GameSnapshot(GameStatus status, int numLevel, int score, int nbrPlayers, List<LadybugSnapshot> ladybugs,
	        List<GhostSnapshot> ghosts, MazeSnapshot maze, boolean litLampMode, LevelRendering levelRendering,
	        List<ScoreMessageSnapshot> scoreMessages, List<Sounds> sounds, List<LivesSnapshot> lives,
	        Viewpoint viewpoint) {
		this(status, numLevel, score, nbrPlayers, ladybugs, ghosts, maze, litLampMode, levelRendering, scoreMessages,
		        sounds, lives, viewpoint, OpeningStep.NONE);
	}

	/** La photo d'un jeu local : tous les personnages y sont, les vies s'en déduisent. */
	public GameSnapshot(GameStatus status, int numLevel, int score, int nbrPlayers, List<LadybugSnapshot> ladybugs,
	        List<GhostSnapshot> ghosts, MazeSnapshot maze, boolean litLampMode, LevelRendering levelRendering,
	        List<ScoreMessageSnapshot> scoreMessages, List<Sounds> sounds) {
		this(status, numLevel, score, nbrPlayers, ladybugs, ghosts, maze, litLampMode, levelRendering, scoreMessages,
		        sounds, livesOf(ladybugs, ghosts), Viewpoint.LOCAL, OpeningStep.NONE);
	}

	/** La photo d'une partie à un seul Ladybug. */
	public GameSnapshot(GameStatus status, int numLevel, int score, int nbrPlayers, LadybugSnapshot ladybug,
	        List<GhostSnapshot> ghosts, MazeSnapshot maze, boolean litLampMode, LevelRendering levelRendering,
	        List<ScoreMessageSnapshot> scoreMessages, List<Sounds> sounds) {
		this(status, numLevel, score, nbrPlayers, List.of(ladybug), ghosts, maze, litLampMode, levelRendering,
		        scoreMessages, sounds);
	}

	/** La même photo, avec un autre statut (la question « quitter la partie ? » d'un poste en ligne). */
	public GameSnapshot withStatus(GameStatus other) {
		return new GameSnapshot(other, numLevel, score, nbrPlayers, ladybugs, ghosts, maze, litLampMode, levelRendering,
		        scoreMessages, sounds, lives, viewpoint, opening);
	}

	/** La même photo, à cette étape du départ. */
	public GameSnapshot withOpening(OpeningStep step) {
		return new GameSnapshot(status, numLevel, score, nbrPlayers, ladybugs, ghosts, maze, litLampMode, levelRendering,
		        scoreMessages, sounds, lives, viewpoint, step);
	}

	/**
	 * Le Ladybug que suivent les écrans d'un poste : celui du poste s'il est en jeu,
	 * sinon le premier d'un joueur encore en jeu, sinon le premier d'un joueur, sinon
	 * le premier du groupe. Vide quand la lampe les cache tous.
	 */
	public Optional<LadybugSnapshot> playerLadybug() {
		var own = viewpoint.own().flatMap(
		        name -> ladybugs.stream().filter(ladybug -> ladybug.name().equals(name)).findFirst());
		return own.filter(GameSnapshot::isStillInPlay).or(this::firstPlayerLadybug);
	}

	/**
	 * La vue à la première personne n'a qu'une caméra : elle demande qu'une seule personne
	 * joue à ce poste, avec un Ladybug ou un fantôme.
	 */
	public boolean allowsFirstPersonView() {
		return followedCharacter().isPresent();
	}

	/** Le personnage que suit la caméra de ce poste, s'il est dans la photo. */
	public Optional<FollowedCharacter> followedCharacter() {
		return viewpoint.followed(lives).flatMap(name -> ladybugNamed(name).or(() -> ghostNamed(name)));
	}

	private Optional<FollowedCharacter> ladybugNamed(String name) {
		return ladybugs.stream().filter(ladybug -> ladybug.name().equals(name)).findFirst()
		        .map(ladybug -> new FollowedCharacter(name, ladybug.position(), ladybug.viewDirection(), false));
	}

	private Optional<FollowedCharacter> ghostNamed(String name) {
		return ghosts.stream().filter(ghost -> ghost.name().equals(name)).findFirst()
		        .map(ghost -> new FollowedCharacter(name, ghost.position(), ghost.direction(), true));
	}

	private Optional<LadybugSnapshot> firstPlayerLadybug() {
		var held = ladybugs.stream().filter(LadybugSnapshot::countsLives).toList();
		return held.stream().filter(GameSnapshot::isStillInPlay).findFirst()
		        .or(() -> (held.isEmpty() ? ladybugs : held).stream().findFirst());
	}

	private static boolean isStillInPlay(LadybugSnapshot ladybug) {
		return ladybug.status() != LadybugStatus.DEAD;
	}

	private static List<LivesSnapshot> livesOf(List<LadybugSnapshot> ladybugs, List<GhostSnapshot> ghosts) {
		Stream<LivesSnapshot> ofLadybugs = ladybugs.stream().filter(LadybugSnapshot::countsLives).map(
		        ladybug -> new LivesSnapshot.OfLadybug(ladybug.name(), ladybug.color(), ladybug.leftLifes()));
		Stream<LivesSnapshot> ofGhosts = ghosts.stream().filter(GhostSnapshot::countsLives)
		        .map(ghost -> new LivesSnapshot.OfGhost(ghost.name(), ghost.color(), ghost.leftLifes()));
		return Stream.concat(ofLadybugs, ofGhosts).toList();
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
