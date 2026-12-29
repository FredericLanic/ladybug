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
package com.kycox.game.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.Application;

/**
 * Échec du démarrage (C27) : le message explique la cause, puis le jeu s'arrête avec le code 1.
 * La boîte de dialogue et l'arrêt du programme sont remplacés : aucune fenêtre, Maven continue.
 */
class StartupFailureTest {
	private static final String HEADLESS = "java.awt.headless";

	private final List<String> shown = new ArrayList<>();
	private final AtomicInteger exitCode = new AtomicInteger(-1);
	private Consumer<String> realDialog;
	private IntConsumer realExit;

	@BeforeEach
	void replaceDialogAndExit() {
		realDialog = StartupFailure.dialog;
		realExit = StartupFailure.exit;
		StartupFailure.dialog = shown::add;
		StartupFailure.exit = exitCode::set;
	}

	@AfterEach
	void restoreDialogAndExit() {
		StartupFailure.dialog = realDialog;
		StartupFailure.exit = realExit;
	}

	@Test
	@DisplayName("le message suit la langue du poste, l'anglais pour toute autre langue que le français")
	void theMessageFollowsTheLanguageOfTheComputer() {
		var before = Locale.getDefault();
		var failure = new IllegalArgumentException("bad bean");
		try {
			Locale.setDefault(Locale.FRANCE);
			assertThat(StartupFailure.describe(failure, "file:x.xml")).contains("n'a pas pu démarrer")
			        .contains("Corrigez ce fichier").contains("bad bean");
			Locale.setDefault(Locale.GERMANY);
			assertThat(StartupFailure.describe(failure, "file:x.xml")).contains("could not start")
			        .contains("Fix this file").contains("file:x.xml");
			assertThat(StartupFailure.describe(failure, "classpath:x.xml")).doesNotContain("Fix this file");
		} finally {
			Locale.setDefault(before);
		}
	}

	@Test
	@DisplayName("XML externe faux : la cause la plus précise est donnée, avec le conseil de corriger le fichier")
	void anExternalFileFailureExplainsHowToFixIt() {
		var failure = new IllegalStateException("wrapper",
		        new ClassNotFoundException("com.kycox.game.body.ghost.Zorge"));

		StartupFailure.reportAndExit(failure, "file:config/application-context.xml");

		assertThat(exitCode).hasValue(1);
		// la boîte n'est montrée que si la machine a un écran
		assertThat(shown).allSatisfy(message -> assertThat(message)
		        .contains("java.lang.ClassNotFoundException: com.kycox.game.body.ghost.Zorge")
		        .contains("file:config/application-context.xml"));
	}

	@Test
	@DisplayName("la boîte de dialogue n'est montrée, une seule fois, que si la machine a un écran")
	void theDialogIsShownOnlyOnAMachineWithAScreen() {
		StartupFailure.reportAndExit(new IllegalArgumentException("bad bean"), "classpath:application-context.xml");

		assertThat(shown).hasSize(GraphicsEnvironment.isHeadless() ? 0 : 1);
	}

	@Test
	@DisplayName("XML du jar faux : la cause est donnée")
	void aJarFileFailureGivesNoFileAdvice() {
		StartupFailure.reportAndExit(new IllegalArgumentException("bad bean"), "classpath:application-context.xml");

		assertThat(exitCode).hasValue(1);
		assertThat(shown).allSatisfy(message -> assertThat(message).contains("bad bean"));
	}

	@Test
	@DisplayName("Application.main : un XML introuvable arrête le démarrage avec le code 1, sans fenêtre")
	void aMissingSpringXmlStopsTheStartup() {
		var headlessBefore = System.getProperty(HEADLESS);
		// déjà réglée, la propriété n'est pas changée par Spring Boot : aucune fenêtre ne peut s'ouvrir
		System.setProperty(HEADLESS, "true");
		try {
			Application.main(new String[] { "--ladybug.config=file:does-not-exist/application-context.xml" });
		} finally {
			if (headlessBefore == null) {
				System.clearProperty(HEADLESS);
			} else {
				System.setProperty(HEADLESS, headlessBefore);
			}
		}

		assertThat(exitCode).hasValue(1);
	}
}
