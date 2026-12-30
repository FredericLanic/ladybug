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
package com.kycox.game.assembly;

import java.nio.file.Path;

import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.model.SnapshotPublisher;

/**
 * Ce que seul l'appelant connaît, selon la machine qui fait tourner le jeu.
 *
 * @param saveDirectory    le dossier où garder le dernier niveau atteint
 * @param workingDirectory le dossier dont le sous-dossier {@code levels} remplace
 *                         les niveaux livrés avec le jeu, s'il existe
 * @param messages         les textes affichés par la partie
 * @param publisher        le destinataire de la photo de chaque battement
 */
public record AssemblySettings(Path saveDirectory, Path workingDirectory, LadybugMessagesBundle messages,
        SnapshotPublisher publisher) {
}
