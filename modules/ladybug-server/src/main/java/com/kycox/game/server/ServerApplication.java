/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.kycox.game.server;

import java.nio.file.Path;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

/**
 * Lancement du serveur : un serveur web pour le WebSocket (étape W3). Chaque
 * partie charge ensuite le même XML que le jeu de bureau, sans fenêtre, son ni
 * manette ({@link GameFactory}).
 */
@SpringBootApplication
public class ServerApplication {

	public static void main(String[] args) {
		builder().run(args);
	}

	/**
	 * Le lancement, sans le démarrer. Le niveau sauvegardé va dans un dossier propre
	 * au serveur : lancé sur le même poste, il n'écrase pas celui du jeu de bureau.
	 *
	 * <p>Tant qu'il n'y a pas de comptes (W5), le serveur n'écoute que sur ce poste
	 * ({@code localhost}).
	 *
	 * <p>La page est redemandée à chaque fois ({@code no-cache}) : après une mise à
	 * jour, un navigateur qui garde l'ancienne réclamerait un script disparu.
	 */
	static SpringApplicationBuilder builder() {
		var saveDirectory = Path.of(System.getProperty("java.io.tmpdir"), "ladybug-server");
		return new SpringApplicationBuilder(ServerApplication.class).web(WebApplicationType.SERVLET)
		        .properties("ladybug.save.dir=" + saveDirectory, "server.address=localhost",
		                "spring.web.resources.cache.cachecontrol.no-cache=true");
	}
}
