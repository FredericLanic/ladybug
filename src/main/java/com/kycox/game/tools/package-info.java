/**
 * La boîte à outils du jeu : ce que tout le monde utilise et qui ne connaît
 * rien du jeu lui-même.
 *
 * <p>On y trouve la {@link com.kycox.game.tools.Position} (une case ou un point de
 * l'écran), le hasard rejouable ({@code GameRandom}), les constantes générales
 * ({@code GameMainConstants}), les calculs de vitesse et de difficulté
 * ({@code tools.maths}) et les horloges du jeu ({@code tools.timer}).</p>
 *
 * <p><b>Sens des dépendances</b> : c'est la base de l'arbre. Ce paquet n'importe
 * presque rien du projet (seulement {@code launcher.GuiComponent}, pour
 * {@code Screen}) et tous les autres peuvent l'utiliser. La règle ArchUnit
 * {@code ArchitectureTest} interdit toute boucle entre paquets.</p>
 */
package com.kycox.game.tools;
