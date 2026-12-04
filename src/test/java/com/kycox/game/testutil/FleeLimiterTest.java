package com.kycox.game.testutil;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FleeLimiterTest {
	@Test
	void fleeingStopsAfterTheLimitWithoutEating() {
		var limiter = new FleeLimiter();
		for (var i = 0; i < FleeLimiter.MAX_FLEE_DECISIONS; i++) {
			assertThat(limiter.mayFlee(10)).as("décision %d", i + 1).isTrue();
		}
		assertThat(limiter.mayFlee(10)).isFalse();
		assertThat(limiter.mayFlee(10)).isFalse();
	}

	@Test
	void eatingAPointAllowsFleeingAgain() {
		var limiter = new FleeLimiter();
		for (var i = 0; i <= FleeLimiter.MAX_FLEE_DECISIONS; i++) {
			limiter.mayFlee(10);
		}
		assertThat(limiter.mayFlee(10)).isFalse();
		assertThat(limiter.mayFlee(11)).isTrue();
	}
}
