package com.kycox.game.constant.level.file;

import com.kycox.game.tools.Position;

/**
 * Une paire de téléporteurs : entrer dans l'un fait ressortir par l'autre, et
 * inversement (étape 7.1).
 *
 * <p>Le fichier de niveau écrit la paire une seule fois ({@code 0,7 <-> 14,7}) ;
 * c'est le chargeur qui la déroule dans les deux sens, alors que les anciennes
 * classes de niveau l'écrivaient deux fois.
 *
 * @param first  un des deux téléporteurs
 * @param second l'autre téléporteur
 */
public record TeleportPair(Position first, Position second) {
}
