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
package com.kycox.game.menu;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import com.kycox.game.menu.ChaseFigure.Heading;
import com.kycox.game.menu.ChaseFigure.Role;

/**
 * La poursuite qui passe en haut du menu, comme sur la page web : quatre fantômes courent après Ladybug vers la
 * droite, puis, un peu plus tard, fuient apeurés devant elle vers la gauche. Cette classe ne sait que calculer
 * les places des personnages en fonction du temps et de la largeur de l'écran ; elle ne dessine rien.
 *
 * <p>Un cycle dure {@link #CYCLE_MILLIS} : l'aller de 0 à 45 %, la bande vide, le retour de 50 à 95 %, la bande
 * vide encore. Les fantômes ondulent, Ladybug croque, l'écart entre les fantômes est tiré au hasard à chaque
 * traversée, et chaque personnage prend ou perd quelques pixels sur sa place, changés chaque seconde.
 */
public final class MenuChase {
	/** Le nombre de fantômes de la file. */
	public static final int GHOST_COUNT = 4;
	/** Le nombre d'images de la bouche de Ladybug. */
	public static final int MOUTH_FRAMES = 4;
	/** La durée d'un cycle complet, aller et retour. */
	public static final long CYCLE_MILLIS = 14_000;
	/** Le côté d'un personnage, en pixels : celui des images du jeu. */
	public static final int FIGURE_SIZE = 48;
	/** La hauteur de la bande : la place des fantômes plus celle de leur ondulation. */
	public static final int STRIP_HEIGHT = 62;
	/** L'écart le plus grand que le hasard ajoute entre deux fantômes, en pixels. */
	public static final int MAX_GAP_EXTRA = 31;
	/** Le retard le plus grand d'un personnage sur sa place, en pixels ; son avance, un pixel de moins. */
	public static final int MAX_DRIFT = 8;
	/** La durée d'un décalage avant le suivant. */
	public static final long DRIFT_MILLIS = 1000;

	private static final int GAP = 16;
	private static final int LADYBUG_EXTRA_GAP = 48;
	/** Plus que la largeur de la file, pour qu'elle soit tout à fait hors champ à l'arrivée et au départ. */
	private static final int QUEUE_WIDTH = 460;
	private static final int TOP = 8;
	private static final int WAVE_AMPLITUDE = 7;
	private static final double WAVE_PERIOD_SECONDS = 1.2;
	private static final double WAVE_LAG_SECONDS = 0.3;
	private static final long MOUTH_CYCLE_MILLIS = 320;
	private static final double OUT_END = 0.45;
	private static final double BACK_START = 0.5;
	private static final double BACK_END = 0.95;
	private static final int CHARACTERS = GHOST_COUNT + 1;
	/** Ladybug ferme la file, derrière les fantômes. */
	private static final int LADYBUG_RANK = GHOST_COUNT;

	/** Gardé d'un appel à l'autre : en créer un à chaque tirage serait plus lent et moins sûr. */
	private final RandomGenerator random;
	private final int[] gapExtras = new int[CHARACTERS];
	private final int[] previousDrifts = new int[CHARACTERS];
	private final int[] drifts = new int[CHARACTERS];
	private long traversal = -1;
	private long driftSecond = Long.MIN_VALUE;

	public MenuChase() {
		this(new SecureRandom());
	}

	/** @param random le hasard des écarts et des avances ; un tirage fixé rend les tests exacts */
	public MenuChase(RandomGenerator random) {
		this.random = random;
	}

	/**
	 * Les personnages à poser dans la bande.
	 *
	 * @param elapsedMillis le temps écoulé, de n'importe quelle origine, qui ne recule pas
	 * @param width         la largeur de l'écran, en pixels
	 * @return les fantômes puis Ladybug de la traversée en cours ; rien dans la pause entre les deux
	 *
	 * <p>Change l'état interne (les écarts et les avances tirés au hasard) : le temps ne doit pas reculer, et un
	 * seul fil, celui de l'affichage, doit l'appeler.
	 */
	public List<ChaseFigure> figures(long elapsedMillis, int width) {
		var phase = (double) Math.floorMod(elapsedMillis, CYCLE_MILLIS) / CYCLE_MILLIS;
		var cycle = Math.floorDiv(elapsedMillis, CYCLE_MILLIS);
		if (phase < OUT_END) {
			return queue(elapsedMillis, 2 * cycle, Heading.RIGHT, Role.GHOST,
			        -QUEUE_WIDTH + (width + QUEUE_WIDTH) * phase / OUT_END);
		}
		if (phase >= BACK_START && phase < BACK_END) {
			var progress = (phase - BACK_START) / (BACK_END - BACK_START);
			return queue(elapsedMillis, 2 * cycle + 1, Heading.LEFT, Role.SCARED_GHOST,
			        width - (width + QUEUE_WIDTH) * progress);
		}
		return List.of();
	}

	private List<ChaseFigure> queue(long elapsedMillis, long traversalNumber, Heading heading, Role ghostRole,
	        double origin) {
		drawGapExtrasIfNew(traversalNumber);
		shiftDriftsIfNew(elapsedMillis);
		var figures = new ArrayList<ChaseFigure>(CHARACTERS);
		var offset = 0;
		for (var rank = 0; rank < CHARACTERS; rank++) {
			var ghost = rank != LADYBUG_RANK;
			offset += rank == 0 ? 0 : FIGURE_SIZE + GAP + gapExtras[rank];
			var extra = ghost ? 0 : LADYBUG_EXTRA_GAP;
			var x = (int) Math.round(origin) + offset + extra + currentDrift(rank, elapsedMillis);
			figures.add(ghost
			        ? new ChaseFigure(ghostRole, rank, heading, x, TOP + wave(rank, elapsedMillis), 0)
			        : new ChaseFigure(Role.LADYBUG, rank, heading, x, TOP, mouthFrame(elapsedMillis)));
		}
		return figures;
	}

	private void drawGapExtrasIfNew(long traversalNumber) {
		if (traversalNumber == traversal) {
			return;
		}
		traversal = traversalNumber;
		// le premier reste en tête de file, chacun des suivants prend son écart
		for (var rank = 1; rank < CHARACTERS; rank++) {
			gapExtras[rank] = rank != LADYBUG_RANK ? random.nextInt(MAX_GAP_EXTRA + 1) : 0;
		}
	}

	private void shiftDriftsIfNew(long elapsedMillis) {
		var second = Math.floorDiv(elapsedMillis, DRIFT_MILLIS);
		if (second == driftSecond) {
			return;
		}
		var first = driftSecond == Long.MIN_VALUE;
		driftSecond = second;
		for (var rank = 0; rank < CHARACTERS; rank++) {
			var next = random.nextInt(2 * MAX_DRIFT) - MAX_DRIFT;
			// au premier tirage, rien à rejoindre : le personnage est déjà à sa place
			previousDrifts[rank] = first ? next : drifts[rank];
			drifts[rank] = next;
		}
	}

	/** Le décalage de la seconde, rejoint en douceur depuis celui de la seconde d'avant. */
	private int currentDrift(int rank, long elapsedMillis) {
		var progress = (double) Math.floorMod(elapsedMillis, DRIFT_MILLIS) / DRIFT_MILLIS;
		var eased = progress * progress * (3 - 2 * progress);
		return (int) Math.round(previousDrifts[rank] + (drifts[rank] - previousDrifts[rank]) * eased);
	}

	/** L'ondulation : chaque fantôme est en retard sur le précédent, ce qui fait courir une vague. */
	private static int wave(int rank, long elapsedMillis) {
		var seconds = elapsedMillis / 1000.0 + rank * WAVE_LAG_SECONDS;
		return (int) Math.round(-WAVE_AMPLITUDE * Math.cos(2 * Math.PI * seconds / WAVE_PERIOD_SECONDS));
	}

	private static int mouthFrame(long elapsedMillis) {
		return (int) (Math.floorMod(elapsedMillis, MOUTH_CYCLE_MILLIS) * MOUTH_FRAMES / MOUTH_CYCLE_MILLIS);
	}
}
