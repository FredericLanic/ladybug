package com.kycox.game.engine.controller.xboxone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.studiohartman.jamepad.ControllerManager;
import com.studiohartman.jamepad.ControllerState;

/**
 * Le gestionnaire de manettes, avec un Jamepad simulé : il démarre une seule fois, à la première
 * utilisation, et sans bibliothèque native le jeu reste jouable au clavier.
 */
class XBoxOneControllerManagerTest {

	@Test
	@DisplayName("Jamepad chargé : la manette est disponible, lue, mise à jour et peut vibrer")
	void aLoadedJamepadIsUsed() {
		var jamepad = mock(ControllerManager.class);
		when(jamepad.getState(0)).thenReturn(mock(ControllerState.class));
		var creations = new AtomicInteger();
		var manager = new XBoxOneControllerManager(() -> {
			creations.incrementAndGet();
			return jamepad;
		});

		assertThat(manager.isAvailable()).isTrue();
		manager.update();
		var state = manager.state(0);
		manager.vibrate(0, 0.5f, 0.5f, 100);

		assertThat(creations).hasValue(1); // démarré une seule fois
		verify(jamepad).initSDLGamepad();
		verify(jamepad).update();
		verify(jamepad).doVibration(0, 0.5f, 0.5f, 100);
		assertThat(state.connected()).isFalse(); // l'état simulé est vide
	}

	@Test
	@DisplayName("bibliothèque native absente : pas de manette, et rien ne plante")
	void aMissingNativeLibraryDisablesThePad() {
		var manager = new XBoxOneControllerManager(() -> {
			throw new UnsatisfiedLinkError("no jamepad in java.library.path");
		});

		manager.update();
		manager.vibrate(0, 1, 1, 100);

		assertThat(manager.isAvailable()).isFalse();
		assertThat(manager.state(0)).isEqualTo(PadState.disconnected());
	}

	@Test
	@DisplayName("Jamepad qui refuse de démarrer : la manette est désactivée")
	void aFailingStartDisablesThePad() {
		var jamepad = mock(ControllerManager.class);
		doThrow(new IllegalStateException("SDL")).when(jamepad).initSDLGamepad();
		var manager = new XBoxOneControllerManager(() -> jamepad);

		manager.update();

		assertThat(manager.isAvailable()).isFalse();
		verify(jamepad, never()).update();
	}

	@Test
	@DisplayName("le vrai gestionnaire se construit sans démarrer Jamepad (il démarre à la première utilisation)")
	void theRealManagerIsBuiltWithoutStartingJamepad() {
		assertThat(new XBoxOneControllerManager()).isNotNull();
	}
}
