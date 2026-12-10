package com.kycox.game.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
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
	@DisplayName("XML externe faux : la cause la plus précise est donnée, avec le conseil de corriger le fichier")
	void anExternalFileFailureExplainsHowToFixIt() {
		var failure = new IllegalStateException("wrapper",
		        new ClassNotFoundException("com.kycox.game.body.ghost.Clydee"));

		StartupFailure.reportAndExit(failure, "file:config/application-context.xml");

		assertThat(exitCode).hasValue(1);
		// la boîte n'est montrée que si la machine a un écran
		assertThat(shown).allSatisfy(message -> assertThat(message)
		        .contains("java.lang.ClassNotFoundException: com.kycox.game.body.ghost.Clydee")
		        .contains("file:config/application-context.xml").contains("Corrigez ce fichier"));
	}

	@Test
	@DisplayName("XML du jar faux : pas de conseil sur un fichier à corriger")
	void aJarFileFailureGivesNoFileAdvice() {
		StartupFailure.reportAndExit(new IllegalArgumentException("bad bean"), "classpath:application-context.xml");

		assertThat(exitCode).hasValue(1);
		assertThat(shown).allSatisfy(message -> assertThat(message).contains("bad bean")
		        .doesNotContain("Corrigez ce fichier"));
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
