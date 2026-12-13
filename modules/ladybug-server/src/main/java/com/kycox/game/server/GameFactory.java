package com.kycox.game.server;

import java.nio.file.Path;
import java.util.Map;
import java.util.function.IntFunction;

import org.springframework.beans.factory.xml.XmlBeanDefinitionReader;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotatedBeanDefinitionReader;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.env.MapPropertySource;

import com.kycox.game.engine.model.GameModel;

/**
 * Fabrique une partie (pattern <b>Factory</b>) : un petit contexte Spring, enfant
 * de celui du serveur, avec le même XML que le jeu de bureau.
 *
 * <p>Chaque place a son dossier de sauvegarde : deux parties n'écrivent pas le
 * niveau atteint dans le même fichier, et la partie qui reprend une place
 * retrouve le sien.
 */
public class GameFactory implements IntFunction<GameSession> {
	private static final String SAVE_DIRECTORY = "ladybug.save.dir";
	/** De quoi amener une partie neuve à l'écran de présentation. */
	private static final int WARM_UP_BEATS = 500;

	private final ApplicationContext server;

	public GameFactory(ApplicationContext server) {
		this.server = server;
	}

	/** @param place le numéro de la place libre, à partir de 1 */
	@Override
	public GameSession apply(int place) {
		var context = new GenericApplicationContext();
		context.setParent(server);
		var saveDirectory = Path.of(server.getEnvironment().getRequiredProperty(SAVE_DIRECTORY), "game-" + place);
		context.getEnvironment().getPropertySources()
		        .addFirst(new MapPropertySource("game", Map.of(SAVE_DIRECTORY, saveDirectory.toString())));
		new XmlBeanDefinitionReader(context).loadBeanDefinitions("classpath:application-context.xml");
		new AnnotatedBeanDefinitionReader(context).register(GameConfiguration.class);
		context.refresh();
		start(context);
		return new GameSession(context);
	}

	/**
	 * La partie est menée jusqu'à la présentation avant que sa boucle parte : un
	 * nouvel arrivant ne voit pas les écrans de démarrage.
	 */
	private static void start(ApplicationContext context) {
		var model = context.getBean(GameModel.class);
		for (var beat = 0; beat < WARM_UP_BEATS && !model.isProgramPresentation(); beat++) {
			model.beat();
		}
		context.getBeanProvider(ScheduledGameLoop.class).ifAvailable(ScheduledGameLoop::start);
	}
}
