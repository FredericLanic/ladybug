package com.kycox.game.tools.maths;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Random;
import java.util.Set;

/**
 * Qui a le pouvoir d'ouvrir les portes à un niveau donné (étape 7 bis.1). Le
 * pouvoir vient peu à peu : personne au début, puis Ladybug, puis de plus en
 * plus de fantômes. Réglée dans le XML, comme {@link DifficultyScale}.
 *
 * <p>Les fantômes sont tirés au sort <b>avec une graine qui vient du numéro du
 * niveau</b> : le même niveau donne toujours les mêmes fantômes, ce qui garde les
 * tests, le golden master et le robot reproductibles.</p>
 *
 * @param ladybugFromLevel      premier niveau où Ladybug a le pouvoir (au moins 1)
 * @param ghostsFromLevel       premier niveau où un fantôme a le pouvoir (au moins 1)
 * @param levelsPerExtraGhost   nombre de niveaux avant d'ajouter un fantôme de plus (au moins 1)
 */
public record DoorPowerPolicy(int ladybugFromLevel, int ghostsFromLevel, int levelsPerExtraGhost) {
	/** Réglage de Frédéric : Ladybug dès le niveau 4, un premier fantôme au 9, un de plus tous les 3 niveaux. */
	public static final DoorPowerPolicy DEFAULT = new DoorPowerPolicy(4, 9, 3);

	/**
	 * Les personnages qui ont le pouvoir à un niveau.
	 *
	 * @param ladybug vrai si Ladybug l'a
	 * @param ghosts  noms des fantômes qui l'ont
	 */
	public record Bearers(boolean ladybug, Set<String> ghosts) {
	}

	public DoorPowerPolicy {
		if (ladybugFromLevel < 1 || ghostsFromLevel < 1 || levelsPerExtraGhost < 1) {
			throw new IllegalArgumentException("Les niveaux du pouvoir doivent valoir au moins 1 : " + ladybugFromLevel
			        + ", " + ghostsFromLevel + ", " + levelsPerExtraGhost);
		}
	}

	/**
	 * @param numLevel   numéro du niveau en cours
	 * @param ghostNames noms de tous les fantômes du jeu
	 */
	public Bearers bearersAt(int numLevel, Collection<String> ghostNames) {
		var ladybug = numLevel >= ladybugFromLevel;
		if (numLevel < ghostsFromLevel || ghostNames.isEmpty()) {
			return new Bearers(ladybug, Set.of());
		}
		var count = Math.min(ghostNames.size(), 1 + (numLevel - ghostsFromLevel) / levelsPerExtraGhost);
		var shuffled = new ArrayList<>(ghostNames.stream().sorted().toList());
		Collections.shuffle(shuffled, new Random(numLevel));
		return new Bearers(ladybug, Set.copyOf(shuffled.subList(0, count)));
	}
}
