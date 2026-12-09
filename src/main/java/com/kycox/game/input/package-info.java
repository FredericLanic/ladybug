/**
 * Les ordres des joueurs, vus du jeu : peu importe que l'ordre vienne d'un
 * clavier, d'une manette ou, plus tard, du réseau.
 *
 * <p>{@link com.kycox.game.input.PlayerInput} garde l'ordre demandé par un
 * joueur pour un personnage ; {@link com.kycox.game.input.InputSource} dit d'où
 * il vient. Seuls les contrôleurs ({@code engine.controller}) écrivent dans un
 * {@code PlayerInput} : c'est une règle vérifiée par {@code ArchitectureTest}.
 * Le tableau « qui joue quel personnage » est {@code engine.model.PlayerInputs} (il connaît Ladybug et les fantômes : le mettre ici créerait un cycle {@code body} ↔ {@code input}).</p>
 *
 * <p><b>Sens des dépendances</b> : ce paquet n'utilise que {@code tools}. Il est
 * lu par {@code body} (le personnage consulte son ordre) et écrit par
 * {@code engine}.</p>
 */
package com.kycox.game.input;
