package com.kycox.game.spring;

import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import com.kycox.game.engine.message.LadybugMessagesBundle;

/**
 * Version Spring de {@link LadybugMessagesBundle} (étape 8.5c-2) : les textes sont lus
 * dans les fichiers de messages par le {@link MessageSource} de Spring.
 *
 * <p>Elle reste hors du futur cœur, du côté du bureau.
 */
@Component
public class SpringMessagesBundle implements LadybugMessagesBundle {

	private final MessageSource messageSource;

	/**
	 * @param messageSource le lecteur de messages de Spring
	 */
	public SpringMessagesBundle(MessageSource messageSource) {
		this.messageSource = messageSource;
	}

	@Override
	public String getMessage(String key) {
		return messageSource.getMessage(
		        key, // clé du message
		        null, // valeurs à substituer dans le message : aucune
		        key, // message par défaut si la clé est absente
		        Locale.getDefault()); // langue du poste
	}
}
