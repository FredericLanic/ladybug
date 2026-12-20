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

/**
 * Le menu d'accueil du poste : l'écran ouvert, la ligne choisie et les
 * réglages. Il décide, il ne dessine rien et ne connaît aucune touche.
 *
 * <p>À n'appeler que sur le fil de l'affichage, où arrivent touches et manettes.
 */
public class DesktopMenu {

	public enum Screen {
		MAIN, SETTINGS, CREDITS
	}

	/** Les entrées de l'écran principal, de haut en bas. */
	public enum Entry {
		SOLO, LOCAL_MULTIPLAYER, WEB_MULTIPLAYER, SETTINGS, CREDITS
	}

	/** Les lignes de « Paramètres », de haut en bas. */
	public enum Row {
		LIT_LAMP, START_LEVEL, LADYBUG_COUNT, RETURN
	}

	private final MenuActions actions;
	private final int lastLevel;
	private final int maxLadybugs;
	private Screen screen = Screen.MAIN;
	private Entry selectedEntry = Entry.SOLO;
	private Row selectedRow = Row.LIT_LAMP;
	private MenuSettings settings = new MenuSettings(false, 1, 1);

	public DesktopMenu(MenuActions actions, int lastLevel, int maxLadybugs) {
		this.actions = actions;
		this.lastLevel = lastLevel;
		this.maxLadybugs = maxLadybugs;
	}

	public void apply(MenuCommand command) {
		switch (screen) {
		case MAIN -> applyOnMain(command);
		case SETTINGS -> applyOnSettings(command);
		case CREDITS -> applyOnCredits(command);
		}
	}

	public Screen screen() {
		return screen;
	}

	public Entry selectedEntry() {
		return selectedEntry;
	}

	public Row selectedRow() {
		return selectedRow;
	}

	public MenuSettings settings() {
		return settings;
	}

	/** « Multijoueur web » est annoncé, pas encore branché. */
	public boolean isAvailable(Entry entry) {
		return entry != Entry.WEB_MULTIPLAYER;
	}

	private void applyOnMain(MenuCommand command) {
		switch (command) {
		case UP -> moveEntry(-1);
		case DOWN -> moveEntry(1);
		case CONFIRM -> openSelectedEntry();
		case BACK -> actions.quit();
		case LEFT, RIGHT -> {
			// aucune valeur à changer sur cet écran
		}
		}
	}

	private void applyOnSettings(MenuCommand command) {
		switch (command) {
		case UP -> selectedRow = neighbour(Row.values(), selectedRow.ordinal(), -1);
		case DOWN -> selectedRow = neighbour(Row.values(), selectedRow.ordinal(), 1);
		case LEFT -> changeValue(-1);
		case RIGHT -> changeValue(1);
		case CONFIRM -> confirmRow();
		case BACK -> screen = Screen.MAIN;
		}
	}

	private void applyOnCredits(MenuCommand command) {
		if (command == MenuCommand.CONFIRM || command == MenuCommand.BACK) {
			screen = Screen.MAIN;
		}
	}

	private void moveEntry(int step) {
		do {
			selectedEntry = neighbour(Entry.values(), selectedEntry.ordinal(), step);
		} while (!isAvailable(selectedEntry));
	}

	/** La valeur suivante ou précédente, de 1 à {@code max}, en boucle. */
	private static int rotate(int value, int step, int max) {
		return Math.floorMod(value - 1 + step, max) + 1;
	}

	private static <T> T neighbour(T[] values, int index, int step) {
		return values[Math.floorMod(index + step, values.length)];
	}

	private void openSelectedEntry() {
		switch (selectedEntry) {
		case SOLO -> actions.playSolo(settings);
		case LOCAL_MULTIPLAYER -> actions.playLocalMultiplayer(settings);
		case SETTINGS -> openSettings();
		case CREDITS -> screen = Screen.CREDITS;
		case WEB_MULTIPLAYER -> {
			// le curseur ne s'y arrête pas
		}
		}
	}

	private void openSettings() {
		selectedRow = Row.LIT_LAMP;
		screen = Screen.SETTINGS;
	}

	private void confirmRow() {
		if (selectedRow == Row.RETURN) {
			screen = Screen.MAIN;
		} else {
			changeValue(1);
		}
	}

	private void changeValue(int step) {
		switch (selectedRow) {
		case LIT_LAMP -> settings = new MenuSettings(!settings.litLamp(), settings.startLevel(),
		        settings.ladybugCount());
		case START_LEVEL -> settings = new MenuSettings(settings.litLamp(),
		        rotate(settings.startLevel(), step, lastLevel), settings.ladybugCount());
		case LADYBUG_COUNT -> settings = new MenuSettings(settings.litLamp(), settings.startLevel(),
		        rotate(settings.ladybugCount(), step, maxLadybugs));
		case RETURN -> {
			// pas de valeur sur cette ligne
		}
		}
	}
}
