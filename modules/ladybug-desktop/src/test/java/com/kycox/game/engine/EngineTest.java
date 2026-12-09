package com.kycox.game.engine;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.sound.SoundDurations;
import com.kycox.game.engine.view.CentralView;

class EngineTest {

	@Test
	@DisplayName("la couleur du labyrinthe après une vie gagnée dure le temps du son de la vie gagnée")
	void theNewLifeColourLastsAsLongAsItsSound() {
		var durations = mock(SoundDurations.class);
		when(durations.of(Sounds.LADYBUG_EXTRA_PAC)).thenReturn(1_234L);
		var centralView = mock(CentralView.class);

		new Engine(durations, centralView).init();

		verify(centralView).setDurationLadybugNewLife(1_234L);
	}
}
