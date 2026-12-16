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
package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.support.GenericApplicationContext;

import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.tools.GameRandom;

/**
 * Mesure du temps de calcul d'un battement (étape 5e-1), à la demande seulement :
 * {@code mvn -pl modules/ladybug-server -am test -Dtest=BeatTimeTest -Dbeat.measure=true}.
 *
 * <p>Les quatre Ladybug sont pilotés par l'ordinateur (le pire cas : quatre
 * cartes de distances par battement, plus celles des fantômes) et chaque message
 * est écrit en JSON comme pour un navigateur connecté. Le battement dispose de
 * 40 ms ; le test n'a pas de seuil, car un temps mesuré varie d'une machine à
 * l'autre : les chiffres sont écrits dans la sortie et reportés au journal.
 */
@EnabledIfSystemProperty(named = "beat.measure", matches = "true")
@Tag("functional")
class BeatTimeTest {
	private static final long BEAT_NANOS = 40_000_000L;
	private static final int WARM_UP_BEATS = 200;
	private static final int MEASURED_BEATS = 2000;
	private static final long[] SEEDS = { 42, 7, 3 };

	@TempDir
	private Path saveDirectory;

	private long now;

	@Test
	void measureTheTimeOfABeatWithFourComputerLadybugs() {
		var report = new StringBuilder("\nTemps d'un battement (ms), 4 Ladybug de l'ordinateur, JSON écrit :\n");
		for (var seed : SEEDS) {
			var millis = measure(seed);
			Arrays.sort(millis);
			report.append(String.format("graine %d : moyenne %.3f  médiane %.3f  99e centile %.3f  maximum %.3f  (%d battements)%n",
			        seed, Arrays.stream(millis).average().orElse(0), millis[millis.length / 2],
			        millis[(int) (millis.length * 0.99)], millis[millis.length - 1], millis.length));
			assertThat(millis).as("battements mesurés").hasSizeGreaterThan(100);
		}
		System.out.println(report);
	}

	private double[] measure(long seed) {
		GameRandom.reseed(seed);
		var codec = new MessageCodec();
		var written = new long[1];
		ApplicationContextInitializer<GenericApplicationContext> writeJson = context -> context
		        .registerBean(MessageSink.class, () -> message -> written[0] += codec.encode(message).length());
		var times = new ArrayList<Double>();
		try (var context = ServerApplication.builder().initializers(writeJson).run("--ladybug.save.dir=" + saveDirectory,
		        "--ladybug.server.autostart=false", "--server.port=0")) {
			var game = context.getBean(GameRegistry.class).open().orElseThrow();
			var model = game.bean(GameModel.class);
			var ladybugs = game.bean(LadybugsGroup.class);
			var loop = new GameLoop(model, () -> now);
			beat(loop);
			while (!model.isProgramPresentation()) {
				beat(loop);
			}
			loop.submit(() -> {
				model.chooseLadybugCount(4);
				ladybugs.getLadybugs().forEach(ladybug -> ladybug.setComputed(true));
				model.startWithHumanGhosts(Set.of());
			});
			for (var i = 0; i < 30_000 && model.getCurrentProgramStatus().getGameStatus() != GameStatus.IN_GAME; i++) {
				beat(loop);
			}
			for (var i = 0; i < WARM_UP_BEATS + MEASURED_BEATS; i++) {
				var start = System.nanoTime();
				beat(loop);
				if (i >= WARM_UP_BEATS && model.getCurrentProgramStatus().getGameStatus() == GameStatus.IN_GAME) {
					times.add((System.nanoTime() - start) / 1e6);
				}
			}
			assertThat(ladybugs.getLadybugs()).allMatch(Ladybug::isComputed);
		}
		return times.stream().mapToDouble(Double::doubleValue).toArray();
	}

	private void beat(GameLoop loop) {
		now += BEAT_NANOS;
		loop.wakeUp();
	}
}
