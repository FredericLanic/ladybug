package com.kycox.game.engine.maze;

import java.util.Collection;
import java.util.List;

import com.kycox.game.tools.Position;

/**
 * Pilote les portes d'un niveau (étape 7 bis.1) : à chaque battement, il fait
 * glisser chaque porte vers ce que le {@link DoorTrigger} veut et confie au
 * {@link MazeChangeScheduler} les changements de mur sous forme de
 * {@link MazeChange}.
 *
 * <p>Si une fermeture reportée (un personnage est sur la porte) est encore en
 * attente alors que la porte doit de nouveau être ouverte, elle est annulée : la
 * porte ne se refermerait sinon qu'au nez du personnage qui s'approche.</p>
 */
public final class DoorController {
	private static final double HALF = 0.5;
	private static final double EPSILON = 1e-9;

	private final Maze maze;
	private final MazeChangeScheduler scheduler;
	private final DoorTrigger trigger;
	private final List<Position> doors;
	private final double stepPerBeat;

	/**
	 * @param animationBeats nombre de battements d'une ouverture ou d'une fermeture complète
	 *                       (1 = instantané)
	 */
	public DoorController(Maze maze, MazeChangeScheduler scheduler, DoorTrigger trigger, List<Position> doors,
	        int animationBeats) {
		this.maze = maze;
		this.scheduler = scheduler;
		this.trigger = trigger;
		this.doors = List.copyOf(doors);
		this.stepPerBeat = 1.0 / Math.max(animationBeats, 1);
	}

	/**
	 * À appeler à chaque battement, avant {@link MazeChangeScheduler#tick(long)}.
	 *
	 * <p>Chaque porte a une ouverture dessinée (0 à 1) qui avance d'un pas vers ce que
	 * veut le déclencheur. Le mur change vraiment quand elle passe la moitié, dans
	 * un sens ou dans l'autre : le passage est bloqué dès que la porte est à moitié
	 * refermée. Une fermeture que {@link OccupancyRule} reporte (un personnage est dans
	 * la porte) arrête la porte à la moitié, encore ouverte.</p>
	 *
	 * @param bearers positions en pixels des personnages à pouvoir
	 * @param nowMs   temps de jeu, en millisecondes
	 */
	public void update(Collection<Position> bearers, long nowMs) {
		for (var door : doors) {
			var block = maze.getScreenBlock(door);
			if (block == null) {
				continue;
			}
			var mazeOpen = !block.isNotAccessible();
			maze.setDoorApproached(door, trigger.isApproached(door, bearers));
			var target = trigger.wantsOpen(door, bearers) ? 1.0 : 0.0;
			var openness = moveToward(maze.getDoorOpenness(door), target);
			var logicalOpen = openness > HALF - EPSILON;
			if (logicalOpen == mazeOpen) {
				scheduler.cancelPendingAt(door);
			} else if (scheduler.hasPendingAt(door)) {
				openness = HALF;
			} else {
				scheduler.schedule(new MazeChange(door, !logicalOpen, nowMs));
			}
			maze.setDoorOpenness(door, openness);
		}
	}

	private double moveToward(double openness, double target) {
		if (openness < target) {
			return Math.min(target, openness + stepPerBeat);
		}
		return Math.max(target, openness - stepPerBeat);
	}
}
