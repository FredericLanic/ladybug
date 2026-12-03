package com.kycox.game.engine.maze;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import com.kycox.game.tools.Position;

/**
 * Tient la liste des changements de mur en attente et les applique quand leur
 * heure arrive (étape 7 bis.0). C'est le maillon entre ceux qui décident
 * (portes, murs mobiles, pouvoirs : ils créent des {@link MazeChange}) et
 * {@link Maze#setWall(Position, boolean)}.
 *
 * <p>À chaque battement, {@link #tick(long)} prend les changements échus, demande à
 * l'{@link OccupancyRule} s'il faut appliquer, reporter ou abandonner, puis appelle
 * {@code Maze.setWall}. Un changement que le labyrinthe refuse (il enfermerait une
 * gomme, par exemple) est abandonné : le retenter ne changerait rien.</p>
 *
 * <p>La classe ne connaît ni les fantômes ni Ladybug : « la case est-elle occupée ? »
 * lui est donné sous forme de fonction, et le temps est celui que l'appelant passe à
 * {@code tick}. Elle se teste donc avec une horloge simulée.</p>
 */
public final class MazeChangeScheduler {
	private final Maze maze;
	private final OccupancyRule rule;
	private final Predicate<Position> isOccupied;
	private final long retryDelayMs;
	private final List<MazeChange> pending = new ArrayList<>();

	/**
	 * @param maze         le labyrinthe à modifier
	 * @param rule         ce qu'on fait si un mur se ferme sur un personnage
	 * @param isOccupied   dit si un personnage se trouve sur la case (coordonnées de bloc)
	 * @param retryDelayMs délai avant de retenter un changement reporté
	 */
	public MazeChangeScheduler(Maze maze, OccupancyRule rule, Predicate<Position> isOccupied, long retryDelayMs) {
		this.maze = maze;
		this.rule = rule;
		this.isOccupied = isOccupied;
		this.retryDelayMs = retryDelayMs;
	}

	/** Met un changement en attente. */
	public void schedule(MazeChange change) {
		pending.add(change);
	}

	/** Vrai si un changement est en attente pour cette case. */
	public boolean hasPendingAt(Position cell) {
		return pending.stream().anyMatch(c -> c.cell().equals(cell));
	}

	/** Abandonne les changements en attente pour cette case (la décision a changé entre-temps). */
	public void cancelPendingAt(Position cell) {
		pending.removeIf(c -> c.cell().equals(cell));
	}

	/** Nombre de changements encore en attente (reportés compris). */
	public int pendingCount() {
		return pending.size();
	}

	/**
	 * Traite les changements échus à l'instant {@code nowMs}, du plus ancien au plus récent.
	 *
	 * @return le nombre de changements réellement appliqués au labyrinthe
	 */
	public int tick(long nowMs) {
		var due = pending.stream().filter(c -> c.isDue(nowMs)).sorted(Comparator.comparingLong(MazeChange::dueAtMs))
		        .toList();
		pending.removeAll(due);
		var applied = 0;
		for (var change : due) {
			switch (rule.decide(change, isOccupied.test(change.cell()))) {
			case APPLY -> {
				if (maze.setWall(change.cell(), change.wall())) {
					applied++;
				}
			}
			case POSTPONE -> pending.add(change.postponedTo(nowMs + retryDelayMs));
			case CANCEL -> {
			}
			}
		}
		return applied;
	}
}
