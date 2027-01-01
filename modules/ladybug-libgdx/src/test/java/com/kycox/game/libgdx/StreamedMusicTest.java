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
package com.kycox.game.libgdx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Audio;
import com.badlogic.gdx.audio.AudioDevice;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.kycox.game.constant.sounds.Sounds;

class StreamedMusicTest {
	private static final Sounds LOOP = Sounds.JOYFUL_JUNGLE_1;
	private static final Sounds OTHER = Sounds.JOYFUL_JUNGLE_2;

	private final Audio audio = mock(Audio.class);
	private final RecordingDevice device = new RecordingDevice();
	private StreamedMusic music;

	@AfterEach
	void close() {
		music.dispose();
	}

	@Test
	@DisplayName("la boucle part de l'endroit demandé")
	void theLoopIsWrittenFromThePlaceAsked() {
		start(sound -> wav(rampOfOneSecond()));

		loadedLoop(0.5f);
		await(() -> device.first.get() != null);

		assertThat(device.first.get()[0]).isEqualTo((short) 22_050);
	}

	@Test
	@DisplayName("en pause, plus rien n'est écrit ; à la reprise, la suite repart")
	void nothingIsWrittenWhilePaused() throws InterruptedException {
		start(sound -> wav(rampOfOneSecond()));
		music.pause();
		loadedLoop(0);
		Thread.sleep(50);
		assertThat(device.writes.get()).isZero();

		music.resume();

		await(() -> device.writes.get() > 0);
	}

	@Test
	@DisplayName("couper une autre musique est sans effet ; couper celle qui joue fait taire le flux")
	void onlyThePlayingLoopIsStopped() throws InterruptedException {
		start(sound -> wav(rampOfOneSecond()));
		loadedLoop(0.25f);
		music.pause();

		music.stop(OTHER);
		assertThat(music.positionSeconds(LOOP)).isPositive();
		assertThat(music.positionSeconds(OTHER)).isZero();

		music.stop(LOOP);
		assertThat(music.positionSeconds(LOOP)).isZero();
		Thread.sleep(50);
		var writes = device.writes.get();
		music.resume();
		Thread.sleep(50);
		assertThat(device.writes.get()).isEqualTo(writes);
	}

	@Test
	@DisplayName("fermer libère la sortie audio")
	void disposingReleasesTheDevice() {
		start(sound -> wav(rampOfOneSecond()));

		music.dispose();

		assertThat(device.disposed).isTrue();
	}

	@Test
	@DisplayName("une musique illisible ou vide reste muette, sans bloquer les suivantes")
	void anUnreadableMusicIsSilent() {
		start(sound -> switch (sound) {
		case JOYFUL_JUNGLE_2 -> wav(rampOfOneSecond());
		case JOYFUL_JUNGLE_3 -> wav(new short[0]);
		case JOYFUL_JUNGLE_4 -> throw new GdxRuntimeException("no file");
		default -> new ByteArrayInputStream(new byte[3]);
		});

		await(() -> music.loop(OTHER, 0));

		assertThat(music.loop(LOOP, 0)).isFalse();
		assertThat(music.loop(Sounds.JOYFUL_JUNGLE_3, 0)).isFalse();
		assertThat(music.loop(Sounds.JOYFUL_JUNGLE_4, 0)).isFalse();
	}

	@Test
	@DisplayName("si l'écriture échoue, la sortie est libérée et le jeu continue sans musique")
	void aFailedWriteSilencesTheMusic() {
		assertSilentAfter(new GdxRuntimeException("device lost"));
	}

	@Test
	@DisplayName("une erreur d'AudioTrack à l'écriture, sur Android, fait de même")
	void anAndroidWriteErrorSilencesTheMusic() {
		assertSilentAfter(new IllegalStateException("track released"));
	}

	@Test
	@DisplayName("sans sortie audio, le jeu reste muet sans planter")
	void withoutADeviceNothingPlays() {
		when(audio.newAudioDevice(anyInt(), anyBoolean())).thenThrow(new GdxRuntimeException("no audio"));
		music = new StreamedMusic(audio, sound -> wav(rampOfOneSecond()), List.of(LOOP));

		assertThat(music.loop(LOOP, 0)).isFalse();
		assertThatCode(music::dispose).doesNotThrowAnyException();
	}

	@Test
	@DisplayName("une sortie factice, qui n'attend pas, est libérée aussitôt")
	void aDummyDeviceIsNotFed() {
		device.latency = 0; // ce que libGDX donne sur un PC sans carte son

		start(sound -> wav(rampOfOneSecond()));

		assertThat(device.disposed).isTrue();
		assertThat(music.loop(LOOP, 0)).isFalse();
	}

	@Test
	@DisplayName("une sortie refusée par Android laisse aussi le jeu muet")
	void aDeviceRefusedByAndroidIsSilent() {
		for (var refusal : List.of(new IllegalArgumentException("bad format"), new IllegalStateException("not ready"))) {
			doThrow(refusal).when(audio).newAudioDevice(anyInt(), anyBoolean());

			music = new StreamedMusic(audio, sound -> wav(rampOfOneSecond()), List.of(LOOP));

			assertThat(music.loop(LOOP, 0)).isFalse();
		}
	}

	@Test
	@DisplayName("sur Android, fermer une sortie perdue échoue aussi : rien ne sort du fil")
	void aFailedReleaseDoesNotEscapeTheThread() {
		var escaped = new AtomicReference<Throwable>();
		var previous = Thread.getDefaultUncaughtExceptionHandler();
		Thread.setDefaultUncaughtExceptionHandler((thread, error) -> escaped.set(error));
		try {
			device.releaseFailure = new IllegalStateException("stop() on an uninitialized track");
			assertSilentAfter(new IllegalStateException("track released"));
			music.dispose(); // attend la fin du fil

			assertThat(escaped.get()).isNull();
		} finally {
			Thread.setDefaultUncaughtExceptionHandler(previous);
		}
	}

	/** L'écriture lève l'erreur donnée : la sortie est libérée et plus aucune boucle ne part. */
	private void assertSilentAfter(RuntimeException failure) {
		device.failure = failure;
		start(sound -> wav(rampOfOneSecond()));

		await(() -> music.loop(LOOP, 0));
		await(() -> device.disposed);

		await(() -> !music.loop(LOOP, 0));
	}

	private void start(Function<Sounds, InputStream> files) {
		when(audio.newAudioDevice(anyInt(), anyBoolean())).thenReturn(device);
		music = new StreamedMusic(audio, files,
		        List.of(LOOP, OTHER, Sounds.JOYFUL_JUNGLE_3, Sounds.JOYFUL_JUNGLE_4));
	}

	/** Les boucles sont chargées par le fil : on attend que celle-ci puisse partir. */
	private void loadedLoop(float fromSeconds) {
		await(() -> music.loop(LOOP, fromSeconds));
	}

	private static void await(BooleanSupplier condition) {
		var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
		while (!condition.getAsBoolean()) {
			assertThat(System.nanoTime()).as("trop long").isLessThan(deadline);
			Thread.onSpinWait();
		}
	}

	private static short[] rampOfOneSecond() {
		var samples = new short[LoopStream.SAMPLES_PER_SECOND];
		for (var i = 0; i < samples.length; i++) {
			samples[i] = (short) i;
		}
		return samples;
	}

	private static InputStream wav(short[] samples) {
		var content = ByteBuffer.allocate(44 + samples.length * Short.BYTES).order(ByteOrder.LITTLE_ENDIAN);
		content.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(0);
		content.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1).putShort((short) 1)
		        .putInt(LoopStream.SAMPLES_PER_SECOND).putInt(LoopStream.SAMPLES_PER_SECOND * Short.BYTES)
		        .putShort((short) Short.BYTES).putShort((short) Short.SIZE);
		content.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(samples.length * Short.BYTES);
		for (var sample : samples) {
			content.putShort(sample);
		}
		return new ByteArrayInputStream(content.array());
	}

	/** Une sortie audio qui note ce qu'elle reçoit, au rythme d'une vraie qui ferait patienter. */
	private static final class RecordingDevice implements AudioDevice {
		private final AtomicReference<short[]> first = new AtomicReference<>();
		private final AtomicInteger writes = new AtomicInteger();
		private volatile boolean disposed;
		private volatile RuntimeException failure;
		private volatile RuntimeException releaseFailure;
		private int latency = 1024;

		@Override
		public void writeSamples(short[] samples, int offset, int count) {
			if (failure != null) {
				throw failure;
			}
			first.compareAndSet(null, Arrays.copyOfRange(samples, offset, offset + count));
			writes.incrementAndGet();
			try {
				Thread.sleep(1);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}

		@Override
		public void writeSamples(float[] samples, int offset, int count) {
			throw new UnsupportedOperationException();
		}

		@Override
		public void dispose() {
			disposed = true;
			if (releaseFailure != null) {
				throw releaseFailure;
			}
		}

		@Override
		public boolean isMono() {
			return true;
		}

		@Override
		public int getLatency() {
			return latency;
		}

		@Override
		public void setVolume(float volume) {
			throw new UnsupportedOperationException();
		}

		@Override
		public void pause() {
			throw new UnsupportedOperationException();
		}

		@Override
		public void resume() {
			throw new UnsupportedOperationException();
		}
	}
}
