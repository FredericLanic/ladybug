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
package com.kycox.game.menu;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * La saisie du code d'une session : quatre cases. Au clavier, une lettre remplit la case
 * et avance ; à la manette, une molette : haut et bas changent la lettre, gauche et droite
 * changent de case.
 *
 * <p>Ne connaît ni touche ni écran : le menu lui transmet des commandes et des caractères.
 */
public class CodeEntry {
	/** Les lettres et chiffres que le serveur met dans un code (sans O, 0, I ni 1, qui se confondent). */
	public static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	/** Le nombre de cases : celui d'un code que le serveur crée. */
	public static final int LENGTH = 4;
	/** Le contenu d'une case où rien n'a été mis. */
	public static final char EMPTY = '_';

	/** Le code dans un lien d'invitation (« …/?session=AB23 »). */
	private static final Pattern INVITATION = Pattern.compile("[?&]session=([^&#]*)");

	private final char[] cells = new char[LENGTH];
	private int cursor;

	public CodeEntry() {
		clear();
	}

	/** Vide les cases et remet le curseur sur la première. */
	public final void clear() {
		Arrays.fill(cells, EMPTY);
		cursor = 0;
	}

	/** La molette : haut et bas changent la lettre, gauche et droite la case ; le reste est sans effet. */
	public void apply(MenuCommand command) {
		switch (command) {
		case UP -> turnWheel(1);
		case DOWN -> turnWheel(-1);
		case LEFT -> moveCursor(-1);
		case RIGHT -> moveCursor(1);
		case CONFIRM, BACK -> {
			// valider et revenir se décident dans le menu
		}
		}
	}

	/** Met le caractère dans la case et avance ; un caractère qui ne peut pas être dans un code est ignoré. */
	public void type(char typed) {
		var letter = Character.toUpperCase(typed);
		if (LETTERS.indexOf(letter) < 0) {
			return;
		}
		cells[cursor] = letter;
		moveCursor(1);
	}

	/**
	 * Remplace le code par celui d'un texte collé : le code seul ou le lien d'invitation entier. Un texte qui ne
	 * donne pas un code complet ne change rien.
	 */
	public void paste(String text) {
		var invitation = INVITATION.matcher(text);
		var pasted = (invitation.find() ? invitation.group(1) : text).strip().toUpperCase(Locale.ROOT);
		if (isCode(pasted)) {
			clear();
			pasted.chars().forEach(letter -> type((char) letter));
		}
	}

	private static boolean isCode(String text) {
		return text.length() == LENGTH && text.chars().allMatch(letter -> LETTERS.indexOf(letter) >= 0);
	}

	/** Efface la case du curseur, ou recule d'une case et l'efface si elle est déjà vide. */
	public void erase() {
		if (cells[cursor] == EMPTY) {
			moveCursor(-1);
		}
		cells[cursor] = EMPTY;
	}

	/** @return les cases, avec {@value #EMPTY} pour celles qui sont vides */
	public String cells() {
		return new String(cells);
	}

	/** @return le code tapé, à envoyer au serveur ; à n'appeler que si {@link #isComplete()} */
	public String text() {
		return cells().toUpperCase(Locale.ROOT);
	}

	public boolean isComplete() {
		return cells().indexOf(EMPTY) < 0;
	}

	/** @return le numéro de la case du curseur, de 0 à {@code LENGTH - 1} */
	public int cursor() {
		return cursor;
	}

	private void turnWheel(int step) {
		var current = LETTERS.indexOf(cells[cursor]);
		var next = current < 0 ? (step > 0 ? 0 : LETTERS.length() - 1) : Math.floorMod(current + step, LETTERS.length());
		cells[cursor] = LETTERS.charAt(next);
	}

	private void moveCursor(int step) {
		cursor = Math.clamp(cursor + step, 0, LENGTH - 1);
	}
}
