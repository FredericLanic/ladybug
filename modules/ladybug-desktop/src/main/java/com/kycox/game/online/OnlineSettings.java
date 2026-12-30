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
package com.kycox.game.online;

import com.kycox.game.client.ServerAddress;
import com.kycox.game.launcher.ConfigLocations;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Les réglages du jeu en ligne, propres à ce poste et jamais dans le dépôt : l'adresse du
 * serveur et son code d'accès. Seul le code de session se tape à l'écran.
 *
 * @param server     l'adresse du serveur ; vide si elle n'est pas réglée ou n'est pas une adresse
 * @param accessCode le code d'accès du serveur ; vide si le serveur est ouvert
 */
public record OnlineSettings(Optional<ServerAddress> server, String accessCode) {
	/** Propriété système (ou ligne de commande) qui donne l'adresse du serveur. */
	public static final String URL_PROPERTY = "ladybug.online.url";
	/** Variable d'environnement qui donne l'adresse du serveur, à défaut de la propriété. */
	public static final String URL_VARIABLE = "LADYBUG_ONLINE_URL";
	/** Propriété système ({@code -D}) qui donne le code d'accès. */
	public static final String ACCESS_CODE_PROPERTY = "ladybug.online.access.code";
	/** Variable d'environnement qui donne le code d'accès, à défaut de la propriété. */
	public static final String ACCESS_CODE_VARIABLE = "LADYBUG_ACCESS_CODE";
	/** Fichier du code d'accès, dans le dossier de travail ou son sous-dossier {@code config}. */
	public static final String ACCESS_CODE_FILE = "ladybug-access-code.txt";

	/**
	 * @param properties  les propriétés système
	 * @param environment les variables d'environnement
	 * @param workingDirectory où chercher le fichier du code d'accès
	 */
	public static OnlineSettings read(UnaryOperator<String> properties, Map<String, String> environment,
	        Path workingDirectory) {
		var url = Optional.ofNullable(properties.apply(URL_PROPERTY)).or(() -> Optional.ofNullable(environment.get(URL_VARIABLE)));
		var code = Optional.ofNullable(properties.apply(ACCESS_CODE_PROPERTY)).filter(text -> !text.isBlank())
		        .or(() -> Optional.ofNullable(environment.get(ACCESS_CODE_VARIABLE)))
		        .or(() -> accessCodeFile(workingDirectory)).orElse("");
		return new OnlineSettings(url.flatMap(OnlineSettings::addressOf), code.strip());
	}

	private static Optional<ServerAddress> addressOf(String text) {
		if (text.isBlank()) {
			return Optional.empty();
		}
		try {
			return Optional.of(ServerAddress.of(text));
		} catch (IllegalArgumentException e) {
			return Optional.empty();
		}
	}

	private static Optional<String> accessCodeFile(Path workingDirectory) {
		return ConfigLocations.findExternal(workingDirectory, ACCESS_CODE_FILE).map(path -> {
			try {
				return Files.readString(path);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
	}
}
