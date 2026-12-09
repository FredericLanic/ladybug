/**
 * Les personnages : Ladybug et les fantômes.
 *
 * <ul>
 *   <li>{@link com.kycox.game.body.Body} : ce que tous ont en commun (position,
 *       direction, vitesse) ; {@code UserBody} ajoute l'ordre d'un joueur ;</li>
 *   <li>{@code ladybug} : Ladybug ;</li>
 *   <li>{@code ghost} : les fantômes et leurs stratégies de déplacement
 *       ({@code ChaseStrategy}, {@code AmbushStrategy}, {@code WanderStrategy}),
 *       réglés dans {@code application-context.xml} ;</li>
 *   <li>{@code action} : ce qu'un personnage sait faire (se déplacer, manger),
 *       issu de l'ancien {@code engine.bodyaction}.</li>
 * </ul>
 *
 * <p><b>Sens des dépendances</b> : ce paquet utilise {@code maze}, {@code input},
 * {@code constant} et {@code tools}, jamais {@code engine}. C'est {@code engine}
 * qui les pilote, pas l'inverse.</p>
 */
package com.kycox.game.body;
