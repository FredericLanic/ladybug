package com.kycox.game.engine.maze;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.kycox.game.engine.maze.OccupancyRule.Decision;
import com.kycox.game.tools.Position;

class OccupancyRuleTest {
	private static final Position CELL = new Position(12, 5);
	private static final MazeChange CLOSE = new MazeChange(CELL, true, 30_000);
	private static final MazeChange OPEN = new MazeChange(CELL, false, 30_000);

	@Test
	void changeIsDueOnlyFromItsInstant() {
		assertThat(CLOSE.isDue(29_999)).isFalse();
		assertThat(CLOSE.isDue(30_000)).isTrue();
	}

	@Test
	void postponedChangeKeepsCellAndDirection() {
		assertThat(CLOSE.postponedTo(31_000)).isEqualTo(new MazeChange(CELL, true, 31_000));
	}

	@Test
	void waitUntilFreePostponesOnlyAClosingOnAnOccupiedCell() {
		var rule = OccupancyRule.waitUntilFree();

		assertThat(rule.decide(CLOSE, true)).isEqualTo(Decision.POSTPONE);
		assertThat(rule.decide(CLOSE, false)).isEqualTo(Decision.APPLY);
		assertThat(rule.decide(OPEN, true)).isEqualTo(Decision.APPLY);
	}

	@Test
	void cancelIfOccupiedAbandonsAClosingOnAnOccupiedCell() {
		var rule = OccupancyRule.cancelIfOccupied();

		assertThat(rule.decide(CLOSE, true)).isEqualTo(Decision.CANCEL);
		assertThat(rule.decide(CLOSE, false)).isEqualTo(Decision.APPLY);
		assertThat(rule.decide(OPEN, true)).isEqualTo(Decision.APPLY);
	}
}
