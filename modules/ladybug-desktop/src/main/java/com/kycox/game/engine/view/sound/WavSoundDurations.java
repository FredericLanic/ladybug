package com.kycox.game.engine.view.sound;

import java.net.URL;
import java.util.function.Function;

import javax.sound.sampled.AudioSystem;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.sound.SoundDurations;

/**
 * Durée des sons, lue dans l'en-tête des fichiers {@code .wav} (étape 3.5.3b,
 * passée côté vue à l'étape 8.5b-3b).
 *
 * <p>On lit le fichier sans ouvrir de sortie audio : le jeu, les tests et un
 * poste sans son ont donc les mêmes durées.
 */
@Component
public class WavSoundDurations implements SoundDurations {
	private static final Logger logger = LoggerFactory.getLogger(WavSoundDurations.class);

	/** La façon de trouver le fichier d'un son : celle du jeu cherche dans les ressources, un test en donne une autre. */
	private final Function<Sounds, URL> fileFinder;

	public WavSoundDurations() {
		this(sound -> WavSoundDurations.class.getClassLoader().getResource("sound/wav/" + sound.getFileName()));
	}

	WavSoundDurations(Function<Sounds, URL> fileFinder) {
		this.fileFinder = fileFinder;
	}

	/**
	 * Durée du son en millisecondes, arrondie comme
	 * {@code Clip.getMicrosecondLength() / 1000} ; 0 si le fichier est illisible.
	 */
	@Override
	public long of(Sounds sound) {
		var url = fileFinder.apply(sound);
		try {
			var format = AudioSystem.getAudioFileFormat(url);
			var microseconds = (long) (format.getFrameLength() * 1_000_000L / format.getFormat().getFrameRate());
			return microseconds / 1000;
		} catch (Exception e) {
			logger.warn("Cannot read the duration of sound {}: {}", sound, e.toString());
			return 0;
		}
	}
}
