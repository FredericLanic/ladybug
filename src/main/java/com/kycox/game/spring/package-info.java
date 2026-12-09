/**
 * Les adaptateurs Spring du bureau : ce qui relie le cœur du jeu à Spring sans que
 * le cœur le sache (étape 8.5c).
 *
 * <p>{@code SpringMessagesBundle} lit les textes avec le {@code MessageSource} de
 * Spring. D'autres adaptateurs viendront ici au fil de 8.5c (configuration,
 * assemblage des objets du jeu) ; ce paquet deviendra celui du module
 * {@code ladybug-desktop} (8.5d).</p>
 *
 * <p><b>Sens des dépendances</b> : il utilise le cœur ({@code engine.message}) ;
 * aucun paquet du cœur ne l'importe.</p>
 */
package com.kycox.game.spring;
