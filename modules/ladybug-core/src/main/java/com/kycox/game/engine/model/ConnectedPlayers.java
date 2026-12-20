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
package com.kycox.game.engine.model;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.input.PlayerInput;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Qui joue quel personnage : un membre (un compte sur le serveur, un appareil
 * sur un poste) choisit un Ladybug ou un fantôme, et {@link #inputOf} dit où vont
 * ses directions. Un membre sans personnage regarde.
 *
 * <p>{@link PlayerInputs}, elle, associe les <b>appareils</b> d'un poste à leur
 * personnage pendant la partie. À n'appeler que sur le fil du jeu (voir
 * {@link GameLoop#submit(Runnable)}).
 */
public class ConnectedPlayers {
	/** Au plus 3 fantômes joués par des humains (C52). */
	static final int MAX_HUMAN_GHOSTS = 3;

	private final GhostsGroup ghostsGroup;
	private final LadybugsGroup ladybugs;
	private final PlayerInputs playerInputs;
	private final Map<String, String> characters = new LinkedHashMap<>();

	public ConnectedPlayers(GhostsGroup ghostsGroup, LadybugsGroup ladybugs, PlayerInputs playerInputs) {
		this.ghostsGroup = ghostsGroup;
		this.ladybugs = ladybugs;
		this.playerInputs = playerInputs;
	}

	/** Fantômes jouables par des humains : 3 au plus, et au moins un pour l'ordinateur. */
	public int maxHumanGhosts() {
		return humanGhostSeats(ghostsGroup.getGhosts().size());
	}

	/** La même règle pour qui ne connaît que le nombre de fantômes. */
	static int humanGhostSeats(int ghostCount) {
		return Math.max(0, Math.min(MAX_HUMAN_GHOSTS, ghostCount - 1));
	}

	/**
	 * Le membre prend ce personnage et libère l'ancien.
	 *
	 * @param member    le membre
	 * @param character le nom d'un Ladybug en jeu ({@link PlayerInputs#LADYBUG_NAME} pour le premier),
	 *                  le nom d'un fantôme, ou
	 *                  {@code null} pour regarder
	 * @return faux si le personnage est inconnu, déjà pris, ou s'il ne reste plus
	 *         de place pour un fantôme humain (le choix d'avant est gardé)
	 */
	public boolean choose(String member, String character) {
		if (character == null) {
			leave(member);
			return true;
		}
		if (!isAvailable(member, character)) {
			return false;
		}
		characters.put(member, character);
		return true;
	}

	/** Le membre ne joue plus. */
	public void leave(String member) {
		characters.remove(member);
	}

	/**
	 * La partie est finie : l'ordinateur reprend tous les fantômes, qui bougent
	 * tous à la présentation. Les choix des joueurs sont gardés.
	 */
	public void releaseGhosts() {
		ghostsGroup.setAllComputed();
	}

	/** Le personnage du membre ; vide s'il regarde ou n'est pas là. */
	public Optional<String> characterOf(String member) {
		return Optional.ofNullable(characters.get(member));
	}

	/** Les fantômes choisis, à donner à {@link GameModel#startWithHumanGhosts}. */
	public List<String> humanGhosts() {
		return characters.values().stream().filter(character -> !isLadybug(character)).toList();
	}

	/**
	 * La boîte aux lettres du personnage de ce membre ; vide s'il ne joue aucun personnage de la partie.
	 */
	public Optional<PlayerInput> inputOf(String member) {
		return characterOf(member).flatMap(character -> isLadybug(character) ? ladybugInput(character)
		        : playerInputs.ghost(character));
	}

	/** Vrai si l'ordinateur a repris ce fantôme parce que son joueur n'a plus de vie. */
	public boolean isGhostTakenOver(String character) {
		return ghostsGroup.getGhosts().stream().anyMatch(ghost -> ghost.getName().equals(character) && ghost.isTakenOver());
	}

	/** Vrai si ce personnage est un Ladybug en jeu (et non un fantôme). */
	public boolean isLadybug(String character) {
		return ladybugs.inPlayNamed(character).isPresent();
	}

	/** La boîte aux lettres du Ladybug de ce nom : chaque Ladybug a la sienne. */
	private Optional<PlayerInput> ladybugInput(String name) {
		return ladybugs.inPlayNamed(name).map(Ladybug::getPlayerInput);
	}

	private boolean isAvailable(String member, String character) {
		var taken = characters.entrySet().stream()
		        .anyMatch(entry -> !entry.getKey().equals(member) && entry.getValue().equals(character));
		if (taken) {
			return false;
		}
		if (isLadybug(character)) {
			// un Ladybug que l'ordinateur pilote n'est pas à prendre
			return !ladybugs.inPlayNamed(character).orElseThrow().isComputed();
		}
		var exists = ghostsGroup.getGhosts().stream().map(Ghost::getName).anyMatch(character::equals);
		var others = characters.entrySet().stream().filter(entry -> !entry.getKey().equals(member))
		        .filter(entry -> !isLadybug(entry.getValue())).count();
		return exists && others < maxHumanGhosts();
	}
}
