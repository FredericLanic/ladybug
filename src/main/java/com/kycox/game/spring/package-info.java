/**
 * Les adaptateurs Spring du bureau : ce qui relie le cœur du jeu à Spring sans que
 * le cœur le sache (étape 8.5c).
 *
 * <ul>
 *   <li>{@code SpringMessagesBundle} lit les textes avec le {@code MessageSource} de
 *       Spring ;</li>
 *   <li>{@code LevelsConfiguration} assemble les niveaux et la sauvegarde du dernier
 *       niveau ({@code ladybug.save.dir}) ;</li>
 *   <li>{@code GamePropertiesConfiguration} lit {@code ladybug.properties} et en fait
 *       les réglages du jeu.</li>
 * </ul>
 *
 * <p>D'autres adaptateurs viendront ici au fil de 8.5c (assemblage des objets du jeu) ;
 * ce paquet deviendra celui du module {@code ladybug-desktop} (8.5d).</p>
 *
 * <p><b>Sens des dépendances</b> : il utilise le cœur ({@code engine.message}) ;
 * aucun paquet du cœur ne l'importe.</p>
 */
package com.kycox.game.spring;
