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
package com.kycox.game.menu;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.kycox.game.client.ServerAddress;

/** La saisie du code, au clavier et à la molette. */
class CodeEntryTest {
	private final CodeEntry code = new CodeEntry();

	private void typeAll(String text) {
		text.chars().forEach(letter -> code.type((char) letter));
	}

	@ParameterizedTest
	@ValueSource(strings = { "K3M9", "k3m9", " K3M9\r\n", "https://jeu.exemple.fr/?session=K3M9",
	        "http://pc:8080/access?session=k3m9&autre=1", "https://jeu.exemple.fr/?session=K3M9#haut\n" })
	void aPastedCodeOrInvitationReplacesTheCode(String pasted) {
		typeAll("AB");

		code.paste(pasted);

		assertThat(code.cells()).isEqualTo("K3M9");
		assertThat(code.cursor()).isEqualTo(CodeEntry.LENGTH - 1);
	}

	@Test
	void theInvitationLinkOfTheRoomCanBePasted() {
		code.paste(ServerAddress.of("jeu.exemple.fr").invitationFor("K3M9"));

		assertThat(code.cells()).isEqualTo("K3M9");
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   ", "K3M", "K3M99", "K0M9", "K3 M9", "bonjour à tous",
	        "https://jeu.exemple.fr/", "https://jeu.exemple.fr/?session=", "https://jeu.exemple.fr/?session=K3" })
	void aPastedTextWithoutACompleteCodeChangesNothing(String pasted) {
		typeAll("AB");

		code.paste(pasted);

		assertThat(code.cells()).isEqualTo("AB__");
		assertThat(code.cursor()).isEqualTo(2);
	}

	@Test
	void startsEmptyAndIncomplete() {
		assertThat(code.cells()).isEqualTo("____");
		assertThat(code.isComplete()).isFalse();
		assertThat(code.cursor()).isZero();
	}

	@Test
	void typedLettersFillTheCellsAndAdvance() {
		typeAll("k3");

		assertThat(code.cells()).isEqualTo("K3__");
		assertThat(code.cursor()).isEqualTo(2);
	}

	@Test
	void fourLettersMakeACompleteCode() {
		typeAll("AB23");

		assertThat(code.isComplete()).isTrue();
		assertThat(code.text()).isEqualTo("AB23");
	}

	@Test
	void aFifthLetterReplacesTheLastCell() {
		typeAll("ABCDE");

		assertThat(code.text()).isEqualTo("ABCE");
		assertThat(code.cursor()).isEqualTo(CodeEntry.LENGTH - 1);
	}

	@Test
	void charactersThatAreNeverInACodeAreIgnored() {
		typeAll("O01I -");

		assertThat(code.cells()).isEqualTo("____");
	}

	@Test
	void upTurnsTheWheelForwardStartingAtTheFirstLetter() {
		code.apply(MenuCommand.UP);
		code.apply(MenuCommand.UP);

		assertThat(code.cells()).isEqualTo("B___");
	}

	@Test
	void downStartsAtTheLastLetterAndTheWheelLoops() {
		code.apply(MenuCommand.DOWN);
		assertThat(code.cells()).isEqualTo("9___");

		code.apply(MenuCommand.UP); // 9 est la dernière : la molette boucle sur A
		assertThat(code.cells()).isEqualTo("A___");
	}

	@Test
	void leftAndRightMoveBetweenCellsWithoutLeavingTheCode() {
		code.apply(MenuCommand.LEFT);
		assertThat(code.cursor()).isZero();

		for (var i = 0; i < CodeEntry.LENGTH + 2; i++) {
			code.apply(MenuCommand.RIGHT);
		}
		assertThat(code.cursor()).isEqualTo(CodeEntry.LENGTH - 1);
	}

	@Test
	void confirmAndBackDoNothingToTheCells() {
		typeAll("AB");

		code.apply(MenuCommand.CONFIRM);
		code.apply(MenuCommand.BACK);

		assertThat(code.cells()).isEqualTo("AB__");
		assertThat(code.cursor()).isEqualTo(2);
	}

	@Test
	void eraseEmptiesTheCellThenStepsBack() {
		typeAll("AB");

		code.erase(); // la case 2 est vide : on recule sur B et on l'efface
		assertThat(code.cells()).isEqualTo("A___");
		assertThat(code.cursor()).isEqualTo(1);

		code.erase(); // B est déjà effacée : on recule sur A
		assertThat(code.cells()).isEqualTo("____");
		assertThat(code.cursor()).isZero();
	}

	@Test
	void eraseOnTheFirstEmptyCellDoesNothing() {
		code.erase();

		assertThat(code.cells()).isEqualTo("____");
		assertThat(code.cursor()).isZero();
	}

	@Test
	void clearStartsAgain() {
		typeAll("ABCD");

		code.clear();

		assertThat(code.cells()).isEqualTo("____");
		assertThat(code.cursor()).isZero();
	}
}
