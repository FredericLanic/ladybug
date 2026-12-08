package com.kycox.game.engine.view.sound;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.launcher.GuiComponent;

/**
 * Les {@link Clip} des sons du jeu, côté vue (étape 8.5b-3a) : le cœur ne connaît que les noms
 * des sons ({@link Sounds}), jamais {@code javax.sound}.
 *
 * <p>Chaque son est chargé à la première demande, puis gardé ; le jeu les précharge tous au
 * démarrage ({@code GameSounds.preloadSounds()}) pour éviter toute saccade. Sans carte son
 * (serveur de CI, poste sans sortie audio), le chargement échoue proprement : le jeu reste muet
 * au lieu de planter.
 */
@GuiComponent
public class SoundClips {
	private static final Logger logger = LoggerFactory.getLogger(SoundClips.class);

	/** La façon de charger un son : celle du jeu lit le {@code .wav}, un test en donne une autre. */
	@FunctionalInterface
	interface ClipLoader {
		Clip load(Sounds sound) throws Exception;
	}

	private final ClipLoader loader;
	private final Map<Sounds, Clip> clips = new EnumMap<>(Sounds.class);
	/** Les sons dont le chargement a échoué : on ne réessaie pas à chaque battement. */
	private final Map<Sounds, Boolean> loadFailed = new EnumMap<>(Sounds.class);

	public SoundClips() {
		this(SoundClips::loadFromWavFile);
	}

	SoundClips(ClipLoader loader) {
		this.loader = loader;
	}

	/** Le son, chargé à la première demande ; {@code null} si aucune sortie audio n'est disponible. */
	public synchronized Clip clipOf(Sounds sound) {
		if (!clips.containsKey(sound) && !loadFailed.containsKey(sound)) {
			try {
				clips.put(sound, loader.load(sound));
			} catch (Exception e) {
				// IllegalArgumentException sans carte son, LineUnavailableException, IOException…
				loadFailed.put(sound, true);
				logger.warn("Sound {} unavailable, the game stays silent for it: {}", sound.getFileName(),
				        e.toString());
			}
		}
		return clips.get(sound);
	}

	/** Charge tous les sons et rend le nombre de ceux qui sont disponibles. */
	public long preloadAll() {
		return Arrays.stream(Sounds.values()).map(this::clipOf).filter(Objects::nonNull).count();
	}

	/** Arrête le son s'il joue et le remet au début. */
	public synchronized void stop(Sounds sound) {
		var clip = clips.get(sound);
		if (clip != null) {
			clip.stop();
			clip.setFramePosition(0);
		}
	}

	private static Clip loadFromWavFile(Sounds sound) throws Exception {
		var url = SoundClips.class.getClassLoader().getResource("sound/wav/" + sound.getFileName());
		var audioInputStream = AudioSystem.getAudioInputStream(url);
		var newClip = AudioSystem.getClip();
		newClip.open(audioInputStream);
		return newClip;
	}
}
