package com.kycox.game.spring;

import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.engine.model.SnapshotPublisher;
import com.kycox.game.snapshot.GameSnapshot;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Version Spring de {@link SnapshotPublisher} (étape 8.5c-1) : chaque photo devient un
 * {@link EventGameModel}, que les vues, les sons et la manette reçoivent comme avant.
 *
 * <p>C'est le seul endroit où le battement du modèle touche Spring ; il reste hors du
 * futur cœur, du côté du bureau.
 */
@Component
public class SpringSnapshotPublisher implements SnapshotPublisher {

	private final ApplicationEventPublisher applicationEventPublisher;

	/**
	 * @param applicationEventPublisher le diffuseur d'événements de Spring
	 */
	public SpringSnapshotPublisher(ApplicationEventPublisher applicationEventPublisher) {
		this.applicationEventPublisher = applicationEventPublisher;
	}

	@Override
	public void publish(GameModelForController model, GameSnapshot snapshot) {
		applicationEventPublisher.publishEvent(new EventGameModel(model, snapshot));
	}
}
