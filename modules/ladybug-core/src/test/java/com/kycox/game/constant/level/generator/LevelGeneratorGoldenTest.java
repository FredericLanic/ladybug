package com.kycox.game.constant.level.generator;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.kycox.game.constant.level.file.LevelWriter;

/**
 * Référence figée du générateur : la même graine donne toujours le même niveau,
 * d'une version du jeu à l'autre.
 *
 * <p>Chaque empreinte résume 300 niveaux avec portes, cachettes et téléporteurs.
 * Si elle change sans que le tirage ait été changé exprès, le générateur a une
 * régression ; sinon, recopier la nouvelle valeur affichée par le test.
 */
class LevelGeneratorGoldenTest {
	private static final int SEEDS = 300;

	private static String fingerprint(GeneratorSettings settings) throws NoSuchAlgorithmException {
		var digest = MessageDigest.getInstance("SHA-256");
		IntStream.range(0, SEEDS).forEach(seed -> digest
		        .update(LevelWriter.toText(LevelGenerator.generate(seed, settings)).getBytes(StandardCharsets.UTF_8)));
		return HexFormat.of().formatHex(digest.digest(), 0, 8);
	}

	@ParameterizedTest(name = "largeur {0}")
	@CsvSource({ "15, 6feabf9ff08a1319", "17, e0ef6df2c92e4362", "19, 74f2eb6b7a4031b0", "21, f944fb7266cd1b65" })
	@DisplayName("les niveaux d'une même graine ne changent pas")
	void theSameSeedsGiveTheSameLevels(int width, String expected) throws NoSuchAlgorithmException {
		var settings = GeneratorSettings.defaults().withWidth(width).withSecretDoors(3).withHiddenPockets(3);

		assertThat(fingerprint(settings)).isEqualTo(expected);
	}
}
