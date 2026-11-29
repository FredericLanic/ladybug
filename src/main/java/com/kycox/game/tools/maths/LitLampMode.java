package com.kycox.game.tools.maths;

import com.kycox.game.tools.GameRandom;

public final class LitLampMode {

	public static boolean isLitLampMode(int currentLevel, DifficultyScale scale) {
		double max = scale.maxDifficultyLevel();
		var a = 40.0 / (max - 1.0);
		var b = (50.0 * max - 90.0) / (max - 1.0);
		var min = a * scale.capped(currentLevel) + b;
		return GameRandom.nextDouble() * 100 > min;
	}

	private LitLampMode() {
	}
}
