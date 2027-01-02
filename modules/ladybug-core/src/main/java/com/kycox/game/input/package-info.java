/**
 * Les ordres des joueurs, vus du jeu : peu importe que l'ordre vienne d'un
 * clavier, d'une manette ou du réseau.
 *
 * <p>{@link com.kycox.game.input.PlayerInput} garde l'ordre demandé par un
 * joueur pour un personnage ; {@link com.kycox.game.input.InputSource} dit d'où
 * il vient. Seuls les contrôleurs ({@code engine.controller} sur le bureau,
 * {@code server.controller} sur le serveur) écrivent dans un {@code PlayerInput} :
 * {@code ArchitectureTest} et {@code ServerArchitectureTest} le vérifient.
 * Le tableau « qui joue quel personnage » est {@code engine.model.PlayerInputs} (il connaît Ladybug et les fantômes : le mettre ici créerait un cycle {@code body} ↔ {@code input}).</p>
 *
 * <p><b>Sens des dépendances</b> : ce paquet n'utilise que {@code tools}. Il est
 * lu par {@code body} (le personnage consulte son ordre) et écrit par
 * {@code engine}.</p>
 */
package com.kycox.game.input;
