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
package com.kycox.game.engine.message;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** La file des messages passagers montrés au joueur, lus un par un. */
public class GameMessaging {

	private final List<String> messages;
	private final LadybugMessagesBundle ladybugMessagesBundle;

	public GameMessaging(LadybugMessagesBundle ladybugMessagesBundle) {
		this.ladybugMessagesBundle = ladybugMessagesBundle;
		messages = Collections.synchronizedList(new ArrayList<>());
	}

	public String get() {
		return messages.stream().findFirst().map(first -> {
			messages.removeFirst();
			return first;
		}).orElse("");
	}

	public void addMessage(String key) {
		messages.add(ladybugMessagesBundle.getMessage(key));
	}

	public void addGameInPause(boolean gameInPause) {
		addMessage(gameInPause ? "msg.gameInPause" : "msg.heyWeGo");
	}

	/** « manette 2 deconnectee : blub attend » (C57) : la partie est mise en pause. */
	public void addPadLost(int padNumber, String character) {
		addFormatted("msg.padLost", padNumber, displayedName(character));
	}

	private void addFormatted(String key, Object... arguments) {
		messages.add(MessageFormat.format(ladybugMessagesBundle.getMessage(key), arguments));
	}

	/** Ladybug a son nom dans chaque langue (« cox » en français) ; les fantômes gardent le leur. */
	private String displayedName(String character) {
		return "Ladybug".equals(character) ? ladybugMessagesBundle.getMessage("msg.ladybug")
		        : character.toLowerCase(Locale.ROOT);
	}

	/** Le fantôme d'un joueur n'a plus de vie : l'ordinateur le reprend (C50). */
	public void addGhostTakenOver(String ghost) {
		addFormatted("msg.ghostTakenOver", displayedName(ghost));
	}

	/** Le fantôme a regagné une vie : son joueur le dirige de nouveau. */
	public void addGhostReturned(String ghost) {
		addFormatted("msg.ghostReturned", displayedName(ghost));
	}

	public void addPlayerMode(boolean isMultiPlayer) {
		addMessage(isMultiPlayer ? "msg.twoPlayersMode" : "msg.onePlayerMode");
	}

	public void addSoundMode(boolean isActiveSound) {
		addMessage(isActiveSound ? "msg.soundOn" : "msg.soundOff");
	}

	public void addIamLadybug() {
		addMessage("msg.iAmLadybug");
	}

	public void addIamGhost() {
		addMessage("msg.iAmGhost");
	}

	public void addXboxLadybugConnected() {
		addMessage("msg.xboxLadybugConnection");
	}

	public void addXboxLadybugDisconnected() {
		addMessage("msg.xboxLadybugDisconnection");
	}

	public void addXboxGhostConnected() {
		addMessage("msg.xboxGhostConnection");
	}

	public void addXboxGhostDisconnected() {
		addMessage("msg.xboxGhostDisconnection");
	}
}