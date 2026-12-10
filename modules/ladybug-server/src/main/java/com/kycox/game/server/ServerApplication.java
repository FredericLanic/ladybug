package com.kycox.game.server;

import java.nio.file.Path;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.ImportResource;

/**
 * Lancement du serveur : le même XML que le jeu de bureau, sans fenêtre, son ni
 * manette (étape W2b). Le WebSocket viendra en W3.
 */
@SpringBootApplication
@ImportResource("classpath:application-context.xml")
public class ServerApplication {

	public static void main(String[] args) {
		builder().run(args);
	}

	/**
	 * Le lancement, sans le démarrer. Le niveau sauvegardé va dans un dossier propre
	 * au serveur : lancé sur le même poste, il n'écrase pas celui du jeu de bureau.
	 */
	static SpringApplicationBuilder builder() {
		var saveDirectory = Path.of(System.getProperty("java.io.tmpdir"), "ladybug-server");
		return new SpringApplicationBuilder(ServerApplication.class).web(WebApplicationType.NONE)
		        .properties("ladybug.save.dir=" + saveDirectory);
	}
}
