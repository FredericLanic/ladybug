package com.kycox.game.spring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.snapshot.GameSnapshot;

/**
 * L'adaptateur Spring transforme chaque photo annoncée en {@link EventGameModel}.
 */
class SpringSnapshotPublisherTest {

	@Test
	void eachSnapshotBecomesASpringEventWithTheModelAsSource() {
		var springPublisher = mock(ApplicationEventPublisher.class);
		var model = mock(GameModelForController.class);
		var snapshot = mock(GameSnapshot.class);

		new SpringSnapshotPublisher(springPublisher).publish(model, snapshot);

		var event = ArgumentCaptor.forClass(EventGameModel.class);
		verify(springPublisher).publishEvent(event.capture());
		assertThat(event.getValue().getSource()).isSameAs(model);
		assertThat(event.getValue().getSnapshot()).isSameAs(snapshot);
	}
}
