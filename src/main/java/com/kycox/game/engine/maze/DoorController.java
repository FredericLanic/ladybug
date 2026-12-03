package com.kycox.game.engine.maze;

import java.util.Collection;
import java.util.List;

import com.kycox.game.tools.Position;

/**
 * Pilote les portes d'un niveau (étape 7 bis.1) : à chaque battement, il compare
 * ce que le {@link DoorTrigger} veut pour chaque porte avec l'état réel du
 * labyrinthe, et confie la différence au {@link MazeChangeScheduler} sous forme de
 * {@link MazeChange}.
 *
 * <p>Si une fermeture reportée (un personnage est sur la porte) est encore en
 * attente alors que la porte doit de nouveau être ouverte, elle est annulée : la
 * porte ne se refermerait sinon qu'au nez du personnage qui s'approche.</p>
 */
public final class DoorController {
	private final Maze maze;
	private final MazeChangeScheduler scheduler;
	private final DoorTrigger trigger;
	private final List<Position> doors;

	public DoorController(Maze maze, MazeChangeScheduler scheduler, DoorTrigger trigger, List<Position> doors) {
		this.maze = maze;
		this.scheduler = scheduler;
		this.trigger = trigger;
		this.doors = List.copyOf(doors);
	}

	/**
	 * À appeler à chaque battement, avant {@link MazeChangeScheduler#tick(long)}.
	 *
	 * @param bearers cases des personnages à pouvoir
	 * @param nowMs   temps de jeu, en millisecondes
	 */
	public void update(Collection<Position> bearers, long nowMs) {
		for (var door : doors) {
			var block = maze.getScreenBlock(door);
			if (block == null) {
				continue;
			}
			var open = !block.isNotAccessible();
			var wantsOpen = trigger.wantsOpen(door, bearers);
			if (open == wantsOpen) {
				scheduler.cancelPendingAt(door);
			} else if (!scheduler.hasPendingAt(door)) {
				scheduler.schedule(new MazeChange(door, !wantsOpen, nowMs));
			}
		}
	}
}
