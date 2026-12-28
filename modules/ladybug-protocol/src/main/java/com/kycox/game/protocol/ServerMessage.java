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
package com.kycox.game.protocol;

import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.snapshot.OpeningStep;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.ScoreMessageSnapshot;
import com.kycox.game.tools.Position;

/**
 * Les messages du serveur vers le navigateur. La propriété JSON {@code type} dit de
 * quel message il s'agit.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({ @JsonSubTypes.Type(value = ServerMessage.Welcome.class, name = "welcome"),
        @JsonSubTypes.Type(value = ServerMessage.Rejected.class, name = "rejected"),
        @JsonSubTypes.Type(value = ServerMessage.LobbyState.class, name = "lobby"),
        @JsonSubTypes.Type(value = ServerMessage.Layout.class, name = "layout"),
        @JsonSubTypes.Type(value = ServerMessage.Frame.class, name = "frame"),
        @JsonSubTypes.Type(value = ServerMessage.FrameDelta.class, name = "frameDelta"),
        @JsonSubTypes.Type(value = ServerMessage.Notice.class, name = "notice"),
        @JsonSubTypes.Type(value = ServerMessage.SessionCreated.class, name = "sessionCreated") })
public sealed interface ServerMessage {

	/** La connexion est acceptée. */
	record Welcome(int protocolVersion, String playerName) implements ServerMessage {
	}

	/** La session demandée est ouverte : le code à donner aux invités. */
	record SessionCreated(String code) implements ServerMessage {
		public SessionCreated {
			Objects.requireNonNull(code, "code");
		}
	}

	/**
	 * Un message pour un seul joueur. Le serveur n'envoie que le code : chaque client
	 * écrit la phrase dans la langue de son joueur.
	 */
	record Notice(NoticeCode code) implements ServerMessage {
		public Notice {
			Objects.requireNonNull(code, "code");
		}
	}

	/** La connexion ou la demande est refusée. */
	record Rejected(RejectionReason reason) implements ServerMessage {
		public Rejected {
			Objects.requireNonNull(reason, "reason");
		}
	}

	/**
	 * Le salon : qui est là, avec quel personnage.
	 *
	 * @param players    les personnes connectées
	 * @param characters les personnages proposés
	 * @param canStart   la partie peut être lancée
	 * @param expectedPlayers le nombre de joueurs attendus ; 0 : pas encore choisi
	 * @param maxPlayers le plus grand nombre de joueurs possible
	 * @param countdown  les secondes avant que les personnages bougent ; 0 : pas de décompte
	 * @param ladybugs   les Ladybug de la partie, dans l'ordre : leur nombre est le nombre réglé
	 */
	record LobbyState(List<Player> players, List<String> characters, boolean canStart, int expectedPlayers,
	        int maxPlayers, int countdown, List<LadybugSeat> ladybugs) implements ServerMessage {
		public LobbyState {
			players = List.copyOf(players);
			characters = List.copyOf(characters);
			ladybugs = List.copyOf(ladybugs);
		}
	}

	/**
	 * Un Ladybug de la partie : son nom, qui est aussi le personnage à choisir, sa
	 * couleur. Celui que personne ne tient est piloté par l'ordinateur.
	 */
	record LadybugSeat(String name, LadybugColor color) {
	}

	/** Une personne du salon ; {@code character} vaut {@code null} pour un spectateur. */
	record Player(String name, String character, boolean ready, boolean organizer) {
	}

	/**
	 * La forme du labyrinthe, envoyée à la connexion puis quand {@code layoutVersion}
	 * change. Les cases sont rangées ligne par ligne. Les zones cachées y sont
	 * déguisées en murs.
	 *
	 * @param debugHiddenCells les cases des zones cachées, pour le mode debug : vide
	 *                         sauf si le serveur est lancé avec {@code ladybug.debug}
	 */
	record Layout(int layoutVersion, int nbrBlocksByLine, int nbrLines, LevelRendering levelRendering,
	        List<CellShape> cells, List<Position> debugHiddenCells) implements ServerMessage {
		public Layout {
			cells = List.copyOf(cells);
			debugHiddenCells = List.copyOf(debugHiddenCells);
		}
	}

	/** La forme d'une case : ses murs et ce qui ne bouge pas. */
	record CellShape(boolean borderLeft, boolean borderUp, boolean borderRight, boolean borderDown,
	        boolean notAccessible, boolean ghostReviver, boolean teleportation) {
	}

	/**
	 * La vraie forme d'une case qui entoure une zone révélée : dans le labyrinthe
	 * déguisé, ses murs sont différents.
	 */
	record RevealedWall(Position coordinate, boolean borderLeft, boolean borderUp, boolean borderRight,
	        boolean borderDown, boolean notAccessible) {
	}

	/** Ce que tout le monde sait d'un Ladybug, même hors de sa lampe : ses vies et son état. */
	record TeamMember(String name, LadybugColor color, LadybugStatus status, int leftLifes, boolean newLife,
	        boolean countsLives) {
	}

	/** Les vies du fantôme d'un joueur : elles s'affichent pour tous, même hors de la lampe. */
	record GhostLives(String name, GhostColor color, int leftLifes) {
	}

	/** Ce que porte une case : gomme, grosse gomme ou fruit. */
	record CellContent(Position coordinate, boolean point, boolean megaPoint, int idRefFruit) {
	}

	/**
	 * L'état de la partie à un battement. En mode lampe, chaque joueur reçoit sa
	 * propre image : elle ne porte que ce que sa lampe lui montre.
	 *
	 * @param layoutVersion la forme du labyrinthe à laquelle ces données se rapportent
	 * @param ladybugs      les Ladybug que le destinataire voit : un Ladybug hors de sa
	 *                      lampe n'y figure pas
	 * @param team          tous les Ladybug de la partie, vus ou non, sans leur position
	 * @param ghostLives    les vies de tous les fantômes, vus ou non
	 * @param lamps         les lampes à dessiner (coin haut gauche, en pixels) ; vide quand
	 *                      tout est visible
	 * @param contents      toutes les cases qui portent quelque chose ; une case absente est
	 *                      vide, et les zones cachées non révélées n'y figurent pas
	 * @param revealedCells les vraies cases des zones cachées qui sont révélées
	 * @param revealedWalls la vraie forme des cases, hors zone cachée, qui les entourent
	 *                      (et des portes ouvertes qui y mènent)
	 * @param opening       ce qu'il faut écrire au départ d'une partie
	 */
	record Frame(int layoutVersion, GameStatus status, int numLevel, int score, int nbrPlayers,
	        List<LadybugSnapshot> ladybugs, List<TeamMember> team, List<GhostLives> ghostLives, List<GhostSnapshot> ghosts, boolean litLampMode,
	        List<Position> lamps, List<CellContent> contents, List<DoorSnapshot> doors, List<CellSnapshot> revealedCells, List<RevealedWall> revealedWalls,
	        List<ScoreMessageSnapshot> scoreMessages, List<Sounds> sounds, OpeningStep opening) implements ServerMessage {
		public Frame {
			Objects.requireNonNull(status, "status");
			Objects.requireNonNull(opening, "opening");
			ladybugs = List.copyOf(ladybugs);
			team = List.copyOf(team);
			ghostLives = List.copyOf(ghostLives);
			ghosts = List.copyOf(ghosts);
			lamps = List.copyOf(lamps);
			contents = List.copyOf(contents);
			doors = List.copyOf(doors);
			revealedCells = List.copyOf(revealedCells);
			revealedWalls = List.copyOf(revealedWalls);
			scoreMessages = List.copyOf(scoreMessages);
			sounds = List.copyOf(sounds);
		}

		/** Une image prise hors du départ d'une partie. */
		public Frame(int layoutVersion, GameStatus status, int numLevel, int score, int nbrPlayers,
		        List<LadybugSnapshot> ladybugs, List<TeamMember> team, List<GhostLives> ghostLives,
		        List<GhostSnapshot> ghosts, boolean litLampMode, List<Position> lamps, List<CellContent> contents,
		        List<DoorSnapshot> doors, List<CellSnapshot> revealedCells, List<RevealedWall> revealedWalls,
		        List<ScoreMessageSnapshot> scoreMessages, List<Sounds> sounds) {
			this(layoutVersion, status, numLevel, score, nbrPlayers, ladybugs, team, ghostLives, ghosts, litLampMode,
			        lamps, contents, doors, revealedCells, revealedWalls, scoreMessages, sounds, OpeningStep.NONE);
		}
	}

	/**
	 * Une image en différence : seuls les champs qui ont changé depuis l'image
	 * précédente sont présents, un champ {@code null} est donc « inchangé » (il n'est
	 * pas écrit en JSON). {@code layoutVersion} est toujours présent. Les {@code sounds}
	 * et les {@code scoreMessages} ne durent qu'une image : leur absence veut dire
	 * « aucun », jamais « inchangé ». Pour les autres listes, une liste présente mais
	 * vide veut dire « maintenant vide ».
	 */
	@JsonInclude(JsonInclude.Include.NON_NULL)
	record FrameDelta(int layoutVersion, GameStatus status, Integer numLevel, Integer score, Integer nbrPlayers,
	        List<LadybugSnapshot> ladybugs, List<TeamMember> team, List<GhostLives> ghostLives,
	        List<GhostSnapshot> ghosts, Boolean litLampMode, List<Position> lamps, List<CellContent> contents,
	        List<DoorSnapshot> doors, List<CellSnapshot> revealedCells, List<RevealedWall> revealedWalls,
	        List<ScoreMessageSnapshot> scoreMessages, List<Sounds> sounds, OpeningStep opening) implements ServerMessage {
		public FrameDelta {
			ladybugs = copyOrNull(ladybugs);
			team = copyOrNull(team);
			ghostLives = copyOrNull(ghostLives);
			ghosts = copyOrNull(ghosts);
			lamps = copyOrNull(lamps);
			contents = copyOrNull(contents);
			doors = copyOrNull(doors);
			revealedCells = copyOrNull(revealedCells);
			revealedWalls = copyOrNull(revealedWalls);
			scoreMessages = copyOrNull(scoreMessages);
			sounds = copyOrNull(sounds);
		}

		private static <T> List<T> copyOrNull(List<T> list) {
			return list == null ? null : List.copyOf(list);
		}
	}
}
