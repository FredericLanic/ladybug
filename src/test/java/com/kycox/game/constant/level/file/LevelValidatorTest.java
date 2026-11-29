package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LevelValidatorTest {
	private static final String BASE = """
	        name: base
	        start: 1,1
	        regen: 7,1
	        teleport: 0,3 <-> 8,3
	        slide: 4,3|4,4
	        hidden: 4,4-4,4
	        ---
	        #########
	        #...o...#
	        #.#####.#
	        .........
	        ####.####
	        #########
	        """;

	private static List<String> validate(String text) {
		return LevelValidator.validate(LevelParser.parse("t", text));
	}

	private static void assertError(String text, String... fragments) {
		assertThat(validate(text)).as("erreurs").anyMatch(e -> containsAll(e, fragments));
	}

	private static boolean containsAll(String message, String... fragments) {
		for (var f : fragments) {
			if (!message.contains(f)) {
				return false;
			}
		}
		return true;
	}

	@Test
	@DisplayName("un niveau bien fait n'a aucune erreur")
	void validLevel() {
		assertThat(validate(BASE)).isEmpty();
	}

	@Test
	@DisplayName("un niveau sans téléportation, mur glissant ni zone cachée est valide")
	void simplestLevel() {
		assertThat(validate("start: 1,1\nregen: 2,1\n---\n####\n#..#\n####")).isEmpty();
	}

	@Test
	@DisplayName("départ de Ladybug dans un mur ou hors de la grille")
	void startInWallOrOutside() {
		assertError(BASE.replace("start: 1,1", "start: 0,0"), "départ de Ladybug");
		assertError(BASE.replace("start: 1,1", "start: 20,1"), "départ de Ladybug");
	}

	@Test
	@DisplayName("régénération des fantômes dans un mur")
	void regenInWall() {
		assertError(BASE.replace("regen: 7,1", "regen: 0,0"), "régénération des fantômes");
	}

	@Test
	@DisplayName("départ dans une zone cachée")
	void startInHiddenZone() {
		assertError(BASE.replace("start: 1,1", "start: 4,4"), "départ de Ladybug", "zone cachée");
	}

	@Test
	@DisplayName("téléporteur hors du bord, dans un mur, réutilisé ou relié à lui-même")
	void teleportErrors() {
		assertError(BASE.replace("0,3 <-> 8,3", "1,1 <-> 8,3"), "téléporteur", "bord");
		assertError(BASE.replace("0,3 <-> 8,3", "0,1 <-> 8,3"), "téléporteur", "libre");
		assertError(BASE.replace("teleport: 0,3 <-> 8,3", "teleport: 0,3 <-> 8,3\nteleport: 0,3 <-> 8,3"),
		        "déjà utilisé");
		assertError(BASE.replace("0,3 <-> 8,3", "0,3 <-> 0,3"), "relié à lui-même");
	}

	@Test
	@DisplayName("zone cachée qui n'est pas un couloir ou qui contient un mur")
	void hiddenZoneShape() {
		assertError(BASE.replace("hidden: 4,4-4,4", "hidden: 3,3-5,4"), "couloir");
		assertError(BASE.replace("hidden: 4,4-4,4", "hidden: 3,4-4,4"), "mur");
		assertError(BASE.replace("hidden: 4,4-4,4", "hidden: 4,4-4,40"), "sort de la grille");
	}

	@Test
	@DisplayName("mur glissant sur un mur, ou loin de toute zone cachée")
	void slidingWallErrors() {
		assertError(BASE.replace("slide: 4,3|4,4", "slide: 4,4|4,5"), "mur glissant", "libres");
		assertError(BASE.replace("slide: 4,3|4,4", "slide: 1,1|2,1"), "mur glissant", "zone cachée");
	}

	@Test
	@DisplayName("une case cachée atteignable sans mur glissant n'est pas cachée")
	void hiddenCellReachableWithoutSlidingWall() {
		assertError(BASE.replace("slide: 4,3|4,4\n", ""), "sans mur glissant");
	}

	@Test
	@DisplayName("une case cachée enfermée par des murs est inatteignable")
	void hiddenCellUnreachable() {
		assertError("start: 1,1\nregen: 2,1\nhidden: 4,1-4,1\n---\n######\n#..# #\n######", "murs glissants");
	}

	@Test
	@DisplayName("une gomme hors zone cachée inatteignable, murs fermés, est signalée")
	void unreachableGum() {
		assertError(BASE.replace("#.#####.#", "#########"), "inatteignables");
	}

	@Test
	@DisplayName("une gomme visible derrière un mur glissant est inatteignable, murs fermés")
	void gumBehindSlidingWall() {
		assertError("start: 1,1\nregen: 2,1\nslide: 2,1|3,1\n---\n######\n#....#\n######", "inatteignables");
	}

	@Test
	@DisplayName("les fantômes doivent pouvoir rejoindre Ladybug")
	void ghostsCannotReachLadybug() {
		assertError("start: 1,1\nregen: 3,1\n---\n######\n#.#. #\n######", "régénération");
	}

	@Test
	@DisplayName("un niveau sans aucune gomme est refusé")
	void noGum() {
		assertError("start: 1,1\nregen: 2,1\n---\n####\n#  #\n####", "aucune gomme");
	}

	@Test
	@DisplayName("toutes les erreurs sont rendues d'un coup, avec le nom du niveau")
	void collectsAllErrors() {
		var errors = validate(BASE.replace("start: 1,1", "start: 0,0").replace("regen: 7,1", "regen: 0,1"));
		assertThat(errors).hasSizeGreaterThanOrEqualTo(2).allMatch(e -> e.startsWith("Niveau base"));
	}

	@Test
	@DisplayName("autant de méga-gommes au hasard que de cases à gomme simple libres est accepté, une de plus est refusé")
	void randomMegaGumsNeedRoom() {
		var level = "start: 1,1\nregen: 2,1\nmegagums: %d\n---\n####\n#..#\n####";
		assertThat(validate(level.formatted(2))).isEmpty();
		assertError(level.formatted(3), "méga-gommes au hasard", "2 cases");
	}

	@Test
	@DisplayName("les cases cachées ne comptent pas comme places pour les méga-gommes au hasard")
	void hiddenCellsAreNotRoomForRandomMegaGums() {
		assertError(BASE.replace("name: base", "name: base\nmegagums: 18"), "méga-gommes au hasard");
	}
}
