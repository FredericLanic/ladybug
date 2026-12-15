package com.kycox.game.engine.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.input.PlayerInput;

/**
 * Qui joue quoi quand les joueurs sont connectés par le réseau (étape W2a) : un
 * compte choisit Ladybug ou un fantôme, et {@link #inputOf} dit où vont ses
 * directions. Un compte sans personnage regarde.
 *
 * <p>Pendant du {@link Lobby} et des {@link PlayerInputs}, qui associent des
 * <b>appareils</b> branchés au poste. À n'appeler que sur le fil du jeu (voir
 * {@link GameLoop#submit(Runnable)}).
 */
public class ConnectedPlayers {
	private final GhostsGroup ghostsGroup;
	private final LadybugsGroup ladybugs;
	private final PlayerInputs playerInputs;
	private final Lobby lobby;
	private final Map<String, String> characters = new LinkedHashMap<>();

	public ConnectedPlayers(GhostsGroup ghostsGroup, LadybugsGroup ladybugs, PlayerInputs playerInputs, Lobby lobby) {
		this.ghostsGroup = ghostsGroup;
		this.ladybugs = ladybugs;
		this.playerInputs = playerInputs;
		this.lobby = lobby;
	}

	/**
	 * Le compte prend ce personnage et libère l'ancien.
	 *
	 * @param account   le compte connecté
	 * @param character le nom d'un Ladybug en jeu ({@link PlayerInputs#LADYBUG} pour le premier), le nom d'un fantôme, ou
	 *                  {@code null} pour regarder
	 * @return faux si le personnage est inconnu, déjà pris, ou s'il ne reste plus
	 *         de place pour un fantôme humain (le choix d'avant est gardé)
	 */
	public boolean choose(String account, String character) {
		if (character == null) {
			leave(account);
			return true;
		}
		if (!isAvailable(account, character)) {
			return false;
		}
		characters.put(account, character);
		return true;
	}

	/** Le compte ne joue plus. */
	public void leave(String account) {
		characters.remove(account);
	}

	/**
	 * La partie est finie : l'ordinateur reprend tous les fantômes, qui bougent
	 * tous à la présentation. Les choix des joueurs sont gardés.
	 */
	public void releaseGhosts() {
		ghostsGroup.setAllComputed();
	}

	/** Le personnage du compte ; vide s'il regarde ou n'est pas connecté. */
	public Optional<String> characterOf(String account) {
		return Optional.ofNullable(characters.get(account));
	}

	/** Les fantômes choisis, à donner à {@link GameModel#startWithHumanGhosts}. */
	public List<String> humanGhosts() {
		return characters.values().stream().filter(character -> !isLadybug(character)).toList();
	}

	/**
	 * La boîte aux lettres du personnage de ce compte, que le contrôleur réseau
	 * remplit ; vide s'il ne joue aucun personnage de la partie.
	 */
	public Optional<PlayerInput> inputOf(String account) {
		return characterOf(account).flatMap(character -> isLadybug(character) ? ladybugInput(character)
		        : playerInputs.ghost(character));
	}

	/** Vrai si l'ordinateur a repris ce fantôme parce que son joueur n'a plus de vie. */
	public boolean isGhostTakenOver(String character) {
		return ghostsGroup.getGhosts().stream().anyMatch(ghost -> ghost.getName().equals(character) && ghost.isTakenOver());
	}

	/** Vrai si ce personnage est un Ladybug en jeu (et non un fantôme). */
	public boolean isLadybug(String character) {
		return ladybugs.getLadybugs().stream().anyMatch(ladybug -> ladybug.getName().equals(character));
	}

	/** La boîte aux lettres du Ladybug de ce nom : chaque Ladybug a la sienne. */
	private Optional<PlayerInput> ladybugInput(String name) {
		return ladybugs.getLadybugs().stream().filter(ladybug -> ladybug.getName().equals(name)).findFirst()
		        .map(ladybug -> ladybug.getPlayerInput());
	}

	private boolean isAvailable(String account, String character) {
		var taken = characters.entrySet().stream()
		        .anyMatch(entry -> !entry.getKey().equals(account) && entry.getValue().equals(character));
		if (taken) {
			return false;
		}
		if (isLadybug(character)) {
			// un Ladybug que l'ordinateur pilote n'est pas à prendre
			return ladybugs.getLadybugs().stream().noneMatch(l -> l.getName().equals(character) && l.isComputed());
		}
		var exists = ghostsGroup.getGhosts().stream().map(Ghost::getName).anyMatch(character::equals);
		var others = characters.entrySet().stream().filter(entry -> !entry.getKey().equals(account))
		        .filter(entry -> !isLadybug(entry.getValue())).count();
		return exists && others < lobby.maxHumanGhosts();
	}
}
