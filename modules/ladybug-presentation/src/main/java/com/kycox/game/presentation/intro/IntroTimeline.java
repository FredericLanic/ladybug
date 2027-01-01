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
package com.kycox.game.presentation.intro;

/**
 * Le déroulé de l'intro : ce que vaut chaque mouvement du décor à un temps donné, en millisecondes depuis le début.
 * Que des calculs : ni écran, ni horloge.
 */
public final class IntroTimeline {
	/** Ladybug tombe entre le C et le K. */
	public static final long LADYBUG_ENTERS = 1350;
	/** Elle entre dans les chemins du logo, qui commencent à bleuir. */
	public static final long LOGO_ENTERED = 1700;
	/** Elle sort du logo par le bas du K. */
	public static final long LOGO_LEFT = 3700;
	public static final long END = 6900;

	private static final long HALVES_MEET = 600;
	private static final long RECOIL_ENDS = 850;
	private static final long BLADE_APPEARS = 650;
	private static final long BLADE_IN_PLACE = 950;
	private static final long WORDS_APPEAR = 700;
	private static final long WORDS_MEET = 1250;
	private static final long FADE_STARTS = END - 400;

	/** Assez loin pour être hors de l'écran, même très large. */
	private static final double OFF_STAGE = 1300;
	private static final double RECOIL = 16;

	private IntroTimeline() {
	}

	/** L'écart entre chaque moitié du logo et sa place : elles arrivent en accélérant, se cognent et reculent un peu. */
	public static double halvesGap(long time) {
		var arrival = progress(time, 0, HALVES_MEET);
		return OFF_STAGE * (1 - arrival * arrival) + RECOIL * bump(progress(time, HALVES_MEET, RECOIL_ENDS));
	}

	/** La taille de la pièce centrale, de 0 à 1 : elle surgit au choc des deux moitiés. */
	public static double bladeSize(long time) {
		return easeOut(progress(time, BLADE_APPEARS, BLADE_IN_PLACE));
	}

	/** L'écart entre chaque mot et sa place. */
	public static double wordsGap(long time) {
		return OFF_STAGE * (1 - easeOut(progress(time, WORDS_APPEAR, WORDS_MEET)));
	}

	/** Le noir qui couvre l'image, de 0 à 1 : il amène au menu, dont le fond est noir. */
	public static double darkness(long time) {
		return progress(time, FADE_STARTS, END);
	}

	public static boolean isOver(long time) {
		return time >= END;
	}

	/** La part faite, de 0 à 1, d'un mouvement qui va de {@code start} à {@code end}. */
	public static double progress(long time, long start, long end) {
		return Math.clamp((double) (time - start) / (end - start), 0.0, 1.0);
	}

	/** Un aller-retour en douceur : 0 au début et à la fin, 1 au milieu. */
	public static double bump(double progress) {
		return Math.sin(Math.PI * progress);
	}

	private static double easeOut(double progress) {
		return 1 - Math.pow(1 - progress, 3);
	}
}
