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

import static com.kycox.game.presentation.intro.IntroTimeline.LADYBUG_ENTERS;
import static com.kycox.game.presentation.intro.IntroTimeline.LOGO_ENTERED;
import static com.kycox.game.presentation.intro.IntroTimeline.LOGO_LEFT;
import static com.kycox.game.presentation.intro.IntroTimeline.bump;
import static com.kycox.game.presentation.intro.IntroTimeline.progress;

import java.util.List;
import java.util.Optional;

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Le parcours de Ladybug dans l'intro : elle tombe entre le C et le K, suit les chemins du logo, puis rebondit de
 * lettre en lettre jusqu'au « i », dont elle devient le point.
 */
public final class LadybugRun {
	/** La route de Ladybug dans le logo, du haut du C au bas du K. */
	static final MeasuredPath ROAD = new MeasuredPath(Outline.parse("""
	        M566 350 H515 Q501.5 350 501.5 336 V283 Q501.5 269.5 488 269.5 H440
	        C342.8 269.5 264 348.3 264 445.5 C264 542.7 342.8 621.5 440 621.5 H488
	        Q501.5 621.5 501.5 608 V555 Q501.5 541 487 541 H440 Q418 541 422 515
	        C428 480 450 444 480 444 C500 444 508 456 518 468 C534 488 560 490 584 472
	        L594 468 L714 639"""));
	private static final MeasuredPath FALL = new MeasuredPath(Outline.parse("M610 60 L573 335 Q571 350 566 350"));

	/** Dans les chemins, elle doit tenir entre les murs. */
	private static final double RADIUS_IN_LOGO = 8.5;
	private static final double RADIUS_ON_LETTERS = 14;
	/** Sa distance devant et derrière elle qui donne la direction du chemin. */
	private static final double LOOK_AHEAD = 3;

	private static final int MOUTH_CLOSED = 0;
	private static final int MOUTH_FRAMES = 4;
	private static final long MOUTH_FRAME_DURATION = 60;
	/** Sur le « i », elle croque encore un peu, puis ferme la bouche : le point est rond. */
	private static final long MOUTH_CLOSES = 6300;

	/**
	 * Une lettre où Ladybug retombe.
	 *
	 * @param letter la lettre
	 * @param x      l'endroit où elle la touche
	 * @param time   l'instant du contact
	 * @param rest   combien de temps elle y reste appuyée
	 * @param jump   la hauteur du saut qui l'y amène
	 */
	private record Landing(LogoLetter letter, double x, long time, long rest, double jump) {
		long leaves() {
			return time + rest;
		}

		double y() {
			return letter.top() - RADIUS_ON_LETTERS;
		}
	}

	private static final List<Landing> LANDINGS = List.of(
	        new Landing(LogoLetter.L, 744.5, 4180, 100, 95),
	        new Landing(LogoLetter.K, 610.5, 4680, 100, 80),
	        new Landing(LogoLetter.I, 559, 5160, 240, 80),
	        new Landing(LogoLetter.I, 559, 5730, 120, 70));

	/** Une lettre que Ladybug enfonce, et son poids dessus, de 0 à 1. */
	public record Press(LogoLetter letter, double weight) {
	}

	private LadybugRun() {
	}

	/** Où est Ladybug, et comment ; vide tant qu'elle n'est pas entrée en scène. */
	public static Optional<LadybugPose> poseAt(long time) {
		if (time < LADYBUG_ENTERS) {
			return Optional.empty();
		}
		if (time < LOGO_ENTERED) {
			return Optional.of(along(FALL, progress(time, LADYBUG_ENTERS, LOGO_ENTERED) * FALL.length(), time));
		}
		if (time < LOGO_LEFT) {
			return Optional.of(along(ROAD, distanceInLogo(time), time));
		}
		return Optional.of(onLetters(time));
	}

	/** La distance parcourue dans le logo ; elle continue de grandir après la sortie, pour finir de bleuir les chemins. */
	public static double distanceInLogo(long time) {
		return Math.max(0, (double) (time - LOGO_ENTERED) / (LOGO_LEFT - LOGO_ENTERED) * ROAD.length());
	}

	/** La lettre que Ladybug enfonce à cet instant, s'il y en a une. */
	public static Optional<Press> pressAt(long time) {
		return LANDINGS.stream().filter(landing -> landing.time() <= time && time < landing.leaves()).findFirst()
		        .map(landing -> new Press(landing.letter(), bump(progress(time, landing.time(), landing.leaves()))));
	}

	private static LadybugPose along(MeasuredPath path, double distance, long time) {
		var here = path.pointAt(distance);
		var behind = path.pointAt(distance - LOOK_AHEAD);
		var ahead = path.pointAt(distance + LOOK_AHEAD);
		var heading = mainDirection(ahead.x() - behind.x(), ahead.y() - behind.y());
		return new LadybugPose(here.x(), here.y(), RADIUS_IN_LOGO, heading, chompingMouth(time), 0);
	}

	/** Celle des quatre directions du jeu qui est la plus proche du mouvement. */
	private static Position mainDirection(double dx, double dy) {
		if (Math.abs(dx) >= Math.abs(dy)) {
			return dx < 0 ? GameMainConstants.POINT_LEFT : GameMainConstants.POINT_RIGHT;
		}
		return dy < 0 ? GameMainConstants.POINT_UP : GameMainConstants.POINT_DOWN;
	}

	private static LadybugPose onLetters(long time) {
		var next = LANDINGS.stream().filter(landing -> time < landing.time()).findFirst();
		return next.isPresent() && pressAt(time).isEmpty() ? jumpingTo(next.get(), time) : standing(time);
	}

	private static LadybugPose jumpingTo(Landing next, long time) {
		var rank = LANDINGS.indexOf(next);
		if (rank == 0) {
			var exit = ROAD.pointAt(ROAD.length());
			return jump(exit.x(), exit.y(), RADIUS_IN_LOGO, next, progress(time, LOGO_LEFT, next.time()), time);
		}
		var previous = LANDINGS.get(rank - 1);
		return jump(previous.x(), previous.y(), RADIUS_ON_LETTERS, next,
		        progress(time, previous.leaves(), next.time()), time);
	}

	private static LadybugPose jump(double fromX, double fromY, double fromRadius, Landing next, double progress,
	        long time) {
		var height = next.jump() * 4 * progress * (1 - progress);
		return new LadybugPose(between(fromX, next.x(), progress), between(fromY, next.y(), progress) - height,
		        between(fromRadius, RADIUS_ON_LETTERS, progress), mainDirection(next.x() - fromX, 0),
		        chompingMouth(time), 0);
	}

	/** Posée sur la dernière lettre touchée, qu'elle enfonce ou non. */
	private static LadybugPose standing(long time) {
		var landing = LANDINGS.stream().filter(candidate -> candidate.time() <= time)
		        .reduce((first, second) -> second).orElseThrow();
		var weight = pressAt(time).map(Press::weight).orElse(0.0);
		var mouth = time < MOUTH_CLOSES ? chompingMouth(time) : MOUTH_CLOSED;
		return new LadybugPose(landing.x(), landing.y() + landing.letter().dip(weight), RADIUS_ON_LETTERS,
		        GameMainConstants.POINT_RIGHT, mouth, weight);
	}

	private static int chompingMouth(long time) {
		return (int) (time / MOUTH_FRAME_DURATION % MOUTH_FRAMES);
	}

	private static double between(double from, double to, double progress) {
		return from + (to - from) * progress;
	}
}
