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
package com.kycox.game.engine.view;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.HeadlessException;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.ClipboardOwner;

import org.junit.jupiter.api.Test;

/** Le presse-papiers par Swing : le texte y arrive, et un presse-papiers indisponible n'est pas une panne. */
class SwingClipboardTest {

	@Test
	void theTextArrivesInTheClipboard() throws Exception {
		var clipboard = new Clipboard("essai");

		var done = new SwingClipboard(() -> clipboard).copy("AB23");

		assertThat(done).isTrue();
		assertThat(clipboard.getData(DataFlavor.stringFlavor)).isEqualTo("AB23");
	}

	@Test
	void aClipboardHeldByAnotherProgramIsReportedAsNotCopied() {
		var busy = new Clipboard("occupé") {
			@Override
			public synchronized void setContents(Transferable contents, ClipboardOwner owner) {
				throw new IllegalStateException("occupé");
			}
		};

		assertThat(new SwingClipboard(() -> busy).copy("AB23")).isFalse();
	}

	@Test
	void aMachineWithoutClipboardIsReportedAsNotCopied() {
		var done = new SwingClipboard(() -> {
			throw new HeadlessException();
		}).copy("AB23");

		assertThat(done).isFalse();
	}
}
