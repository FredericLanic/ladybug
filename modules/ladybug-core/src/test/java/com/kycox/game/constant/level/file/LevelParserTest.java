package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

class LevelParserTest {
	private static final String FULL = """
	        name: Niveau test
	        start: 1,1
	        regen: 3,1
	        teleport: 0,1 <-> 4,1
	        slide: 2,1|2,2
	        hidden: 3,1-1,1
	        ---
	        #####
	        ..o..
	        #####
	        """;

	private static void assertError(String text, String... fragments) {
		assertThatThrownBy(() -> LevelParser.parse("test.txt", text)).isInstanceOf(LevelFormatException.class)
		        .hasMessageContainingAll(fragments);
	}

	@Test
	@DisplayName("un fichier complet est lu en entier")
	void parsesFullFile() {
		var level = LevelParser.parse("test.txt", FULL);
		assertThat(level.name()).isEqualTo("Niveau test");
		assertThat(level.rows()).containsExactly("#####", "..o..", "#####");
		assertThat(level.ladybugStart()).isEqualTo(new Position(1, 1));
		assertThat(level.ghostRegen()).isEqualTo(new Position(3, 1));
		assertThat(level.teleports()).containsExactly(new TeleportPair(new Position(0, 1), new Position(4, 1)));
		assertThat(level.slidingWalls()).containsExactly(new SlidingWall(new Position(2, 1), new Position(2, 2)));
		assertThat(level.hiddenZones()).containsExactly(new HiddenZone(new Position(1, 1), new Position(3, 1)));
		assertThat(level.megaGums()).containsExactly(new Position(2, 1));
	}

	@Test
	@DisplayName("sans name, le nom de la source sert de nom ; teleport, slide et hidden sont facultatifs")
	void minimalFile() {
		var level = LevelParser.parse("mini.txt", "start: 1,1\nregen: 2,1\n---\n####\n#..#\n####");
		assertThat(level.name()).isEqualTo("mini.txt");
		assertThat(level.teleports()).isEmpty();
		assertThat(level.slidingWalls()).isEmpty();
		assertThat(level.hiddenZones()).isEmpty();
	}

	@Test
	@DisplayName("teleport, slide et hidden se répètent")
	void repeatedKeys() {
		var level = LevelParser.parse("t", "start: 1,1\nregen: 2,1\nteleport: 0,1 <-> 4,1\nteleport: 0,2 <-> 4,2\n"
		        + "slide: 1,1|1,2\nslide: 2,1|2,2\n---\n#####\n#...#\n#...#\n#####");
		assertThat(level.teleports()).hasSize(2);
		assertThat(level.slidingWalls()).hasSize(2);
	}

	@Test
	@DisplayName("les fins de ligne Windows, les lignes vides et les espaces sont tolérés")
	void toleratesWindowsLineEndsAndBlanks() {
		var level = LevelParser.parse("t", "start : 1 , 1\r\n\r\nregen: 2,1\r\n---\r\n####\r\n#..#\r\n####\r\n\r\n");
		assertThat(level.ladybugStart()).isEqualTo(new Position(1, 1));
		assertThat(level.height()).isEqualTo(3);
	}

	@Test
	@DisplayName("l'espace est une case vide valide dans la grille")
	void spaceIsValidInGrid() {
		var level = LevelParser.parse("t", "start: 1,1\nregen: 1,1\n---\n###\n# #\n###");
		assertThat(level.cellAt(new Position(1, 1))).isEqualTo(LevelFile.EMPTY);
	}

	@Test
	@DisplayName("séparateur absent")
	void missingSeparator() {
		assertError("start: 1,1\nregen: 2,1\n####", "test.txt", "---");
	}

	@Test
	@DisplayName("départ de Ladybug absent")
	void missingStart() {
		assertError("regen: 2,1\n---\n####", "start");
	}

	@Test
	@DisplayName("régénération absente")
	void missingRegen() {
		assertError("start: 1,1\n---\n####", "regen");
	}

	@Test
	@DisplayName("clé inconnue, avec son numéro de ligne")
	void unknownKey() {
		assertError("start: 1,1\nregen: 2,1\ncouleur: bleu\n---\n####", "ligne 3", "couleur");
	}

	@Test
	@DisplayName("ligne d'en-tête sans deux-points")
	void headerLineWithoutColon() {
		assertError("start 1,1\n---\n####", "ligne 1", "clé: valeur");
	}

	@Test
	@DisplayName("clé donnée deux fois")
	void duplicateKey() {
		assertError("start: 1,1\nstart: 2,2\nregen: 2,1\n---\n####", "ligne 2", "deux fois");
	}

	@Test
	@DisplayName("position illisible")
	void badPosition() {
		assertError("start: a,b\nregen: 2,1\n---\n####", "ligne 1", "position illisible");
		assertError("start: -1,2\nregen: 2,1\n---\n####", "ligne 1", "position illisible");
		assertError("start: 1\nregen: 2,1\n---\n####", "ligne 1", "position illisible");
	}

	@Test
	@DisplayName("paire mal écrite")
	void badPair() {
		assertError("start: 1,1\nregen: 2,1\nteleport: 0,1\n---\n####", "ligne 3", "<->");
		assertError("start: 1,1\nregen: 2,1\nslide: 1,1\n---\n####", "ligne 3", "|");
	}

	@Test
	@DisplayName("mur glissant entre deux cases non voisines")
	void slideNotNeighbours() {
		assertError("start: 1,1\nregen: 2,1\nslide: 1,1|3,3\n---\n####", "ligne 3", "voisines");
	}

	@Test
	@DisplayName("caractère inconnu dans la grille, avec la bonne ligne du fichier")
	void unknownGridChar() {
		assertError("start: 1,1\nregen: 2,1\n---\n####\n#x.#\n####", "ligne 5", "« x »");
	}

	@Test
	@DisplayName("ligne de grille de longueur différente")
	void raggedGrid() {
		assertError("start: 1,1\nregen: 2,1\n---\n####\n#..\n####", "ligne 5", "3 caractères au lieu de 4");
	}

	@Test
	@DisplayName("grille vide")
	void emptyGrid() {
		assertError("start: 1,1\nregen: 2,1\n---\n\n", "grille est vide");
	}

	@Test
	@DisplayName("megagums donne le nombre de méga-gommes tirées au hasard ; 0 par défaut")
	void randomMegaGums() {
		var level = LevelParser.parse("t", "start: 1,1\nregen: 2,1\nmegagums: 2\n---\n####\n#..#\n####");
		assertThat(level.randomMegaGums()).isEqualTo(2);
		assertThat(level.totalMegaGums()).isEqualTo(2);
		assertThat(LevelParser.parse("t", FULL).randomMegaGums()).isZero();
		assertThat(LevelParser.parse("t", FULL).totalMegaGums()).isEqualTo(1);
	}

	@Test
	@DisplayName("megagums : nombre illisible ou donné deux fois")
	void badMegaGums() {
		assertError("start: 1,1\nregen: 2,1\nmegagums: deux\n---\n####", "ligne 3", "nombre illisible");
		assertError("start: 1,1\nregen: 2,1\nmegagums: -1\n---\n####", "ligne 3", "nombre illisible");
		assertError("start: 1,1\nregen: 2,1\nmegagums: 1\nmegagums: 2\n---\n####", "ligne 4", "deux fois");
	}
}
