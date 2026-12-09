package com.kycox.game.spring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ResourceBundleMessageSource;

/**
 * L'adaptateur Spring lit les textes dans le {@link MessageSource}, et rend la clé
 * elle-même quand elle est inconnue.
 */
class SpringMessagesBundleTest {

	@Test
	@DisplayName("le texte vient du MessageSource, avec la clé comme texte par défaut")
	void theTextComesFromTheMessageSource() {
		var source = mock(MessageSource.class);
		when(source.getMessage(eq("welcome"), isNull(), eq("welcome"), any(Locale.class))).thenReturn("Bienvenue");

		assertThat(new SpringMessagesBundle(source).getMessage("welcome")).isEqualTo("Bienvenue");
		verify(source).getMessage("welcome", null, "welcome", Locale.getDefault());
	}

	@Test
	@DisplayName("une clé inconnue est rendue telle quelle, sans erreur")
	void anUnknownKeyIsReturnedAsIs() {
		var source = new ResourceBundleMessageSource();
		source.setBasename("messages-qui-n-existe-pas");

		assertThat(new SpringMessagesBundle(source).getMessage("cle.inconnue")).isEqualTo("cle.inconnue");
	}
}
