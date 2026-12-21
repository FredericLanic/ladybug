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

import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/** Ce qu'on dépose passe sur le fil d'affichage de Swing. */
class SwingDisplayThreadTest {
	@Test
	void aTaskRunsOnTheDisplayThread() throws InvocationTargetException, InterruptedException {
		var onDisplayThread = new AtomicBoolean();

		new SwingDisplayThread().execute(() -> onDisplayThread.set(SwingUtilities.isEventDispatchThread()));
		SwingUtilities.invokeAndWait(() -> {
			// la file de Swing est vidée dans l'ordre : la tâche déposée a déjà tourné
		});

		assertThat(onDisplayThread).isTrue();
	}
}
