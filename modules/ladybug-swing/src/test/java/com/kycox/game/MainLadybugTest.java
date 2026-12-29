package com.kycox.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.kycox.game.engine.loop.SwingGameLoop;
import com.kycox.game.engine.view.MainFrame;
import com.kycox.game.engine.view.intro.IntroView;

/**
 * Version du jeu (étape 2.2) : lue dans le manifest du jar, jamais écrite en dur.
 */
class MainLadybugTest {

	@Test
	void versionIsNeverHardCoded() {
		// En test, les classes ne viennent pas du jar : pas de manifest, donc la
		// version de développement. Dans le jar, c'est la version du pom.
		var expected = MainLadybug.class.getPackage().getImplementationVersion();

		assertThat(MainLadybug.gameVersion())
		        .isEqualTo(expected != null ? expected : MainLadybug.DEVELOPMENT_VERSION);
	}

	/** La fenêtre s'affiche déjà couverte par l'intro, sur le fil Swing ; la boucle du jeu attend la fin (4.1). */
	@Test
	void theLoopStartsOnceTheIntroIsOver() throws Exception {
		var frame = mock(MainFrame.class);
		var intro = mock(IntroView.class);
		var loop = mock(SwingGameLoop.class);

		new MainLadybug(frame, intro, loop).run(null);
		SwingUtilities.invokeAndWait(() -> {
			// attend que le fil Swing ait traité le lancement
		});

		var whenOver = ArgumentCaptor.forClass(Runnable.class);
		var order = inOrder(frame, intro);
		order.verify(intro).cover(frame);
		order.verify(frame).setVisible(true);
		order.verify(intro).play(whenOver.capture());
		verifyNoInteractions(loop);

		whenOver.getValue().run();
		verify(loop).start();
	}
}
