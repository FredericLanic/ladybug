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
package com.kycox.game.launcher;

import java.awt.GraphicsEnvironment;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import javax.swing.JOptionPane;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;

/**
 * Échec du démarrage (décision C27) : un XML externe invalide (faute de frappe,
 * fantôme mal câblé) ne doit pas être remplacé en silence par celui du jar.
 * On l'explique clairement, dans les logs et dans une boîte de dialogue, puis
 * le jeu s'arrête.
 */
public final class StartupFailure {
	private static final Logger logger = LoggerFactory.getLogger(StartupFailure.class);

	/** Affiche le message à l'écran ; remplacé par les tests, pour qu'aucune fenêtre ne s'ouvre. */
	static Consumer<String> dialog = message -> JOptionPane.showMessageDialog(null, message, "Ladybug",
	        JOptionPane.ERROR_MESSAGE);
	/** Arrête le programme ; remplacé par les tests, qui ne doivent pas arrêter Maven. */
	static IntConsumer exit = System::exit;

	/** Explique l'échec et arrête le jeu (code de sortie 1). */
	public static void reportAndExit(Throwable failure, String springXml) {
		var message = describe(failure, springXml);
		logger.error(message.replace("\n\n", " ").replace('\n', ' '));
		if (!GraphicsEnvironment.isHeadless()) {
			dialog.accept(message);
		}
		exit.accept(1);
	}

	/**
	 * Le message dans la langue du poste. Spring n'a pas démarré : les textes sont lus
	 * directement dans les fichiers de messages.
	 */
	static String describe(Throwable failure, String springXml) {
		var texts = ResourceBundle.getBundle("messages");
		// ex. « java.lang.ClassNotFoundException: com.kycox.game.body.ghost.Zorge »
		var cause = NestedExceptionUtils.getMostSpecificCause(failure).toString();
		var message = texts.getString("startup.failed") + "\n\n"
		        + texts.getString("startup.springXml") + springXml + "\n"
		        + texts.getString("startup.cause") + cause;
		if (springXml.startsWith("file:")) {
			message += "\n\n" + texts.getString("startup.fixFile");
		}
		return message;
	}

	private StartupFailure() {
	}
}
