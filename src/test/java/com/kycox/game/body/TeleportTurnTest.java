package com.kycox.game.body;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.level.file.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.engine.maze.ManageLevel;
import com.kycox.game.engine.maze.Maze;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/**
 * Téléporteurs de coin, niveau 9 du 02/12/2026 : Ladybug descendait vers le coin,
 * était téléportée en bas de l'autre côté, faisait demi-tour vers le haut, et la
 * touche « bas » maintenue la renvoyait aussitôt sur le téléporteur, en boucle sans fin.
 * Elle <b>tourne</b> maintenant (vers l'intérieur de la ligne du bas) au lieu de
 * faire demi-tour quand un virage est possible.
 */
class TeleportTurnTest {
	private static final String LEVEL = """
	        start: 2,0
	        regen: 2,2
	        teleport: 0,2 <-> 4,2
	        ---
	        .....
	        .#.#.
	        .....
	        """;

	private static Maze maze() {
		var level = new FileLevel(LevelParser.parse("coins", LEVEL));
		var maze = new Maze(new ManageLevel(List.of(level)));
		maze.setLevelMap(1, true);
		return maze;
	}

	private static Ladybug teleportedFrom(Position from, Position direction, Maze maze) {
		var ladybug = new Ladybug();
		ladybug.setPosition(Utils.convertBlockPointToGraphicPoint(from));
		ladybug.setDirection(direction);
		ladybug.teleport(maze);
		return ladybug;
	}

	@Test
	@DisplayName("descendre dans le coin de droite : arrivée à gauche, Ladybug tourne vers la droite, pas de demi-tour")
	void turnsRightInsteadOfTurningBack() {
		var ladybug = teleportedFrom(new Position(4, 2), GameMainConstants.POINT_DOWN, maze());
		assertThat(ladybug.getDirection()).isEqualTo(GameMainConstants.POINT_RIGHT);
	}

	@Test
	@DisplayName("descendre dans le coin de gauche : arrivée à droite, Ladybug tourne vers la gauche")
	void turnsLeftFromTheOtherCorner() {
		var ladybug = teleportedFrom(new Position(0, 2), GameMainConstants.POINT_DOWN, maze());
		assertThat(ladybug.getDirection()).isEqualTo(GameMainConstants.POINT_LEFT);
	}

	@Test
	@DisplayName("dans un tunnel, Ladybug continue tout droit après la téléportation")
	void keepsGoingStraightThroughATunnel() {
		var ladybug = teleportedFrom(new Position(0, 2), GameMainConstants.POINT_LEFT, maze());
		assertThat(ladybug.getDirection()).isEqualTo(GameMainConstants.POINT_LEFT);
	}
}
