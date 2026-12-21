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

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.kycox.game.menu.CopyFeedback.Target;

/** Les boutons « copier » : le texte copié et la coche d'une seconde. */
class CopyFeedbackTest {
	private final List<String> copied = new ArrayList<>();
	private boolean clipboardWorks = true;
	private long now = 5_000;
	private final CopyFeedback feedback = new CopyFeedback(text -> {
		if (clipboardWorks) {
			copied.add(text);
		}
		return clipboardWorks;
	}, () -> now);

	@Test
	void copyingPutsTheTextInTheClipboardAndShowsTheCheckForOneSecond() {
		feedback.copy(Target.CODE, "AB23");

		assertThat(copied).containsExactly("AB23");
		assertThat(feedback.justCopied(Target.CODE)).isTrue();
		now += CopyFeedback.CHECK_MILLIS - 1;
		assertThat(feedback.justCopied(Target.CODE)).isTrue();
		now += 1;
		assertThat(feedback.justCopied(Target.CODE)).isFalse();
	}

	@Test
	void theCheckBelongsToTheButtonThatCopied() {
		feedback.copy(Target.LINK, "https://jeu.exemple.fr/?session=AB23");

		assertThat(feedback.justCopied(Target.LINK)).isTrue();
		assertThat(feedback.justCopied(Target.CODE)).isFalse();
	}

	@Test
	void aButtonNeverPressedShowsNoCheck() {
		assertThat(feedback.justCopied(Target.CODE)).isFalse();
	}

	@Test
	void anUnavailableClipboardShowsNoCheck() {
		clipboardWorks = false;

		feedback.copy(Target.CODE, "AB23");

		assertThat(copied).isEmpty();
		assertThat(feedback.justCopied(Target.CODE)).isFalse();
	}

	@Test
	void copyingAgainRestartsTheSecond() {
		feedback.copy(Target.CODE, "AB23");
		now += 900;
		feedback.copy(Target.CODE, "AB23");
		now += 900;

		assertThat(feedback.justCopied(Target.CODE)).isTrue();
	}
}
