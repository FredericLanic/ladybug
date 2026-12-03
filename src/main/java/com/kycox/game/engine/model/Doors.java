package com.kycox.game.engine.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.kycox.game.body.Body;
import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.engine.maze.DoorController;
import com.kycox.game.engine.maze.Maze;
import com.kycox.game.engine.maze.MazeChangeScheduler;
import com.kycox.game.engine.maze.OccupancyRule;
import com.kycox.game.engine.maze.ProximityTrigger;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;
import com.kycox.game.tools.timer.TickCountdown;
import com.kycox.game.tools.maths.DoorPowerPolicy;

/**
 * Les portes du niveau en cours (étape 7 bis.1) : le lien entre le moteur de jeu
 * (Ladybug, fantômes, battements) et les briques du labyrinthe dynamique
 * ({@link DoorController}, {@link MazeChangeScheduler}).
 *
 * <p>{@link #startLevel()} est appelé quand le labyrinthe d'un niveau est préparé,
 * {@link #beat()} à chaque battement de jeu (jamais en pause). Les portes
 * s'ouvrent près d'un personnage qui a le pouvoir à ce niveau
 * ({@link DoorPowerPolicy}) et se referment quand il s'éloigne, sans jamais se
 * refermer sur un personnage ({@link OccupancyRule}).</p>
 */
@Component
public class Doors {
	private static final Logger logger = LoggerFactory.getLogger(Doors.class);
	/** Délai avant de retenter une fermeture reportée : un battement. */
	private static final long RETRY_MS = GameMainConstants.PACE;
	/** Durée d'une ouverture ou d'une fermeture complète : 400 ms, soit 10 battements. */
	private static final long ANIMATION_MS = 400;

	private final Maze maze;
	private final Ladybug ladybug;
	private final GhostsGroup groupGhosts;
	private final CurrentProgramStatus status;
	private final DoorPowerPolicy powerPolicy;

	private DoorController controller;
	private MazeChangeScheduler scheduler;
	private long nowMs;
	/** Dernier état connu de chaque porte (ouverte ou non), pour journaliser les changements. */
	private final Map<Position, Boolean> lastOpen = new HashMap<>();

	public Doors(Maze maze, Ladybug ladybug, GhostsGroup groupGhosts, CurrentProgramStatus status,
	        Optional<DoorPowerPolicy> powerPolicy) {
		this.maze = maze;
		this.ladybug = ladybug;
		this.groupGhosts = groupGhosts;
		this.status = status;
		// un XML imposé écrit avant 7 bis n'a pas ce bean : on prend le réglage par défaut
		this.powerPolicy = powerPolicy.orElse(DoorPowerPolicy.DEFAULT);
	}

	/** Repart de zéro pour le labyrinthe qui vient d'être préparé (portes fermées). */
	public void startLevel() {
		nowMs = 0;
		scheduler = new MazeChangeScheduler(maze, OccupancyRule.waitUntilFree(), this::isOccupied, RETRY_MS);
		lastOpen.clear();
		controller = new DoorController(maze, scheduler,
		        new ProximityTrigger(ProximityTrigger.DEFAULT_RADIUS, this::isFree),
		        maze.getCurrentLevel().getDoors(), TickCountdown.ticksFor(ANIMATION_MS));
	}

	/** Un battement de jeu : ouvre ou ferme les portes qui doivent l'être. */
	public void beat() {
		if (controller == null) {
			return;
		}
		nowMs += GameMainConstants.PACE;
		var bearers = bearerPositions();
		controller.update(bearers, nowMs);
		scheduler.tick(nowMs);
		logChanges(bearers);
	}

	private boolean isFree(Position cell) {
		var block = maze.getScreenBlock(cell);
		return block != null && !block.isNotAccessible();
	}

	/** Une ligne de journal par porte qui s'ouvre ou se ferme : qui l'a déclenchée, où est le personnage à pouvoir. */
	private void logChanges(List<Position> bearers) {
		for (var door : maze.getDoors()) {
			var open = isFree(door);
			var previous = lastOpen.put(door, open);
			if (previous != null && previous != open) {
				logger.info("Door {} is {}, characters with the power at {}", door, open ? "opened" : "closed",
				        bearers);
			}
		}
	}

	private List<Position> bearerPositions() {
		var ghosts = groupGhosts.getGhosts();
		var bearers = powerPolicy.bearersAt(status.getNumLevel(), ghosts.stream().map(Ghost::getName).toList());
		var positions = new ArrayList<Position>();
		if (bearers.ladybug()) {
			positions.add(ladybug.getPositionBlock());
		}
		ghosts.stream().filter(g -> bearers.ghosts().contains(g.getName())).map(Body::getPositionBlock)
		        .forEach(positions::add);
		return positions;
	}

	/** Un personnage occupe la porte dès qu'il la chevauche, même s'il est encore compté sur la case voisine. */
	private boolean isOccupied(Position cell) {
		return overlaps(ladybug, cell) || groupGhosts.getGhosts().stream().anyMatch(g -> overlaps(g, cell));
	}

	private static boolean overlaps(Body body, Position cell) {
		var cellPixels = Utils.convertBlockPointToGraphicPoint(cell);
		var p = body.getPosition();
		return Math.abs(p.x() - cellPixels.x()) < GameMainConstants.BLOCK_SIZE
		        && Math.abs(p.y() - cellPixels.y()) < GameMainConstants.BLOCK_SIZE;
	}
}
