package com.kycox.game.testutil;

import java.util.List;

import org.slf4j.LoggerFactory;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

/**
 * Garde en mémoire les messages écrits par une classe dans le journal, le temps d'un test.
 *
 * <p>Certains messages sont un contrat : le robot de test les relit dans les logs.
 */
public final class LogCapture implements AutoCloseable {
	private final Logger logger;
	private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

	private LogCapture(Class<?> source) {
		logger = (Logger) LoggerFactory.getLogger(source);
		appender.start();
		logger.addAppender(appender);
	}

	/** Commence à écouter le journal de cette classe. */
	public static LogCapture of(Class<?> source) {
		return new LogCapture(source);
	}

	/** Les messages écrits depuis le début de l'écoute, valeurs comprises. */
	public List<String> messages() {
		return appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
	}

	@Override
	public void close() {
		logger.detachAppender(appender);
	}
}
