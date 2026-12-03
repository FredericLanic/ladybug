package com.kycox.game.constant.level;

import com.kycox.game.tools.GameRandom;

public enum LevelRendering {
	LINES_RENDERING, TILES_RENDERING_492, TILES_RENDERING_584, TILES_RENDERING_REDLINES;

	public static LevelRendering getDefaultLevelRendering() {
		return LINES_RENDERING;
	}

	/** Propriété système qui impose le rendu, pour tester ou filmer : {@code -Dladybug.rendering=LINES_RENDERING}. */
	public static final String RENDERING_PROPERTY = "ladybug.rendering";

	/**
	 * Rendu du niveau : celui imposé par {@value #RENDERING_PROPERTY} s'il est donné
	 * (et valide), sinon un rendu tiré au hasard, via la source unique {@link GameRandom}.
	 */
	public static LevelRendering getRandomizeLevelRendering() {
		var forced = System.getProperty(RENDERING_PROPERTY);
		if (forced != null) {
			for (var rendering : values()) {
				if (rendering.name().equals(forced)) {
					return rendering;
				}
			}
		}
		return GameRandom.randomEnum(LevelRendering.class);
	}
}
