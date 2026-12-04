package com.kycox.game.testutil;

/**
 * Limite la fuite du robot : un fantôme qui reste à quelques cases (sans pouvoir
 * suivre Ladybug à travers un téléporteur) l'enfermait dans une fuite sans fin
 * entre les deux bouts d'un tunnel (marathon, niveau 32, 04/12/2026).
 *
 * <p>Après {@value #MAX_FLEE_DECISIONS} décisions de fuite sans que le score
 * bouge, la fuite est interdite jusqu'à la prochaine gomme mangée : le robot
 * retourne manger, au risque de mourir (le marathon sait compter les morts).
 */
final class FleeLimiter {
	static final int MAX_FLEE_DECISIONS = 40;

	private int fleeDecisions;
	private int lastScore = -1;

	/**
	 * À appeler à chaque décision où le robot voudrait fuir.
	 *
	 * @param score le score actuel de la partie
	 * @return vrai si le robot peut fuir, faux s'il doit retourner manger
	 */
	boolean mayFlee(int score) {
		if (score != lastScore) {
			lastScore = score;
			fleeDecisions = 0;
		}
		return ++fleeDecisions <= MAX_FLEE_DECISIONS;
	}
}
