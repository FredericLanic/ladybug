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
		MAIN, SETTINGS, CREDITS, ONLINE, ONLINE_CODE, ONLINE_STATUS
	}

	/** Les entrées de l'écran principal, de haut en bas : celles de la page web, puis le jeu sur ce poste. */
	public enum Entry {
		SOLO, WEB_MULTIPLAYER, LOCAL_MULTIPLAYER, SETTINGS, CREDITS
	}

	/** Les lignes de « Paramètres », de haut en bas. */
	public enum Row {
		LIT_LAMP, START_LEVEL, LADYBUG_COUNT, RETURN
	}

	/** Les deux cadres qui s'ouvrent sous « Multijoueur », de haut en bas : créer une session, en rejoindre une. */
	public enum OnlineEntry {
		CREATE, JOIN
	}

	/** Le nombre de joueurs attendus qu'on propose en créant une session : de 1 à ce maximum, comme sur la page web. */
	public static final int MAX_ONLINE_PLAYERS = 4;
	private static final int DEFAULT_ONLINE_PLAYERS = 2;

	private final MenuActions actions;
	private final int lastLevel;
	private final int maxLadybugs;
	private Screen screen = Screen.MAIN;
	private Entry selectedEntry = Entry.SOLO;
	private Row selectedRow = Row.LIT_LAMP;
	private MenuSettings settings = new MenuSettings(false, 1, 1);
	private OnlineEntry selectedOnlineEntry = OnlineEntry.CREATE;
	private int onlinePlayers = DEFAULT_ONLINE_PLAYERS;
	private final CodeEntry code = new CodeEntry();
	private OnlineProgress progress = OnlineProgress.CONNECTING;
	private boolean roomSettingsOpen;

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
		case ONLINE -> applyOnOnline(command);
		case ONLINE_CODE -> applyOnOnlineCode(command);
		case ONLINE_STATUS -> applyOnOnlineStatus(command);
		}
	}

	/** La souris est sur une entrée de l'écran principal : elle devient l'entrée choisie, si elle peut l'être. */
	public void hover(Entry entry) {
		if (screen == Screen.MAIN && isAvailable(entry)) {
			selectedEntry = entry;
		}
	}

	/**
	 * Un clic sur une entrée de l'écran principal : la choisir, puis la valider. Quand un cadre est ouvert sous le menu
	 * (« en ligne » ou « Paramètres »), le clic le referme d'abord ; sur l'entrée qui l'a ouvert, il ne fait que cela.
	 */
	public void click(Entry entry) {
		if (hasFormOpenUnderTheMenu() && isAvailable(entry)) {
			var closesOnly = entry == openedBy(screen);
			screen = Screen.MAIN;
			if (closesOnly) {
				return;
			}
		}
		hover(entry);
		if (screen == Screen.MAIN && selectedEntry == entry) {
			apply(MenuCommand.CONFIRM);
		}
	}

	private boolean hasFormOpenUnderTheMenu() {
		return screen == Screen.ONLINE || screen == Screen.SETTINGS;
	}

	/** L'entrée du menu qui ouvre cet écran. */
	private static Entry openedBy(Screen formScreen) {
		return formScreen == Screen.ONLINE ? Entry.WEB_MULTIPLAYER : Entry.SETTINGS;
	}

	/** La souris est sur une ligne de « Paramètres » : elle devient la ligne choisie. */
	public void hover(Row row) {
		if (screen == Screen.SETTINGS) {
			selectedRow = row;
		}
	}

	/** Un clic sur une ligne de « Paramètres » : la choisir, puis la valider (la valeur suivante, ou le retour). */
	public void click(Row row) {
		hover(row);
		if (screen == Screen.SETTINGS) {
			apply(MenuCommand.CONFIRM);
		}
	}

	/** La souris est sur un cadre « en ligne » : il devient le cadre choisi. */
	public void hover(OnlineEntry entry) {
		if (screen == Screen.ONLINE) {
			selectedOnlineEntry = entry;
		}
	}

	/** Un clic sur le bouton d'un cadre « en ligne » : le choisir, puis le valider. */
	public void click(OnlineEntry entry) {
		hover(entry);
		if (screen == Screen.ONLINE) {
			apply(MenuCommand.CONFIRM);
		}
	}

	/** Un clic sur le nombre de joueurs du cadre « créer » : le cadre est choisi et le nombre passe au suivant. */
	public void clickPlayers() {
		if (screen == Screen.ONLINE) {
			selectedOnlineEntry = OnlineEntry.CREATE;
			changeOnlinePlayers(1);
		}
	}

	/** Un clic sur le champ du code du cadre « rejoindre » : le cadre est choisi, les touches vont dans le code. */
	public void clickCode() {
		hover(OnlineEntry.JOIN);
	}

	/** Un clic sur « Retour » des crédits : revenir à l'écran principal. */
	public void clickReturnOnCredits() {
		if (screen == Screen.CREDITS) {
			apply(MenuCommand.CONFIRM);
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

	public OnlineEntry selectedOnlineEntry() {
		return selectedOnlineEntry;
	}

	/** Le nombre de joueurs attendus que demandera « Créer ». */
	public int onlinePlayers() {
		return onlinePlayers;
	}

	/** Le code en cours de saisie, pour l'écran. */
	public CodeEntry code() {
		return code;
	}

	/** Où en est la connexion ; sens seulement sur l'écran d'état. */
	public OnlineProgress progress() {
		return progress;
	}

	/** « Multijoueur web » se choisit quand le poste sait se connecter. */
	public boolean isAvailable(Entry entry) {
		return entry != Entry.WEB_MULTIPLAYER || actions.isOnlineAvailable();
	}

	/** @return vrai quand les touches tapées vont dans le code et non dans le menu */
	public boolean isEnteringCode() {
		return screen == Screen.ONLINE_CODE || (screen == Screen.ONLINE && selectedOnlineEntry == OnlineEntry.JOIN);
	}

	/** Une lettre ou un chiffre tapé au clavier, pour le code. */
	public void type(char typed) {
		if (isEnteringCode()) {
			code.type(typed);
		}
	}

	/** Retour arrière dans le code. */
	public void erase() {
		if (isEnteringCode()) {
			code.erase();
		}
	}

	/**
	 * L'avancement de la connexion, annoncé par ceux qui se connectent. Sans effet une fois la
	 * connexion abandonnée : une réponse tardive ne change pas l'écran.
	 */
	public void showProgress(OnlineProgress newProgress) {
		if (screen == Screen.ONLINE_STATUS) {
			progress = newProgress;
		}
	}

	/** La salle du serveur est quittée : le menu reprend sur l'écran « en ligne ». */
	public void backToOnlineScreen() {
		screen = Screen.ONLINE;
		roomSettingsOpen = false;
	}

	/** @return vrai quand les réglages sont ouverts sous le menu de la salle du serveur */
	public boolean isRoomSettingsOpen() {
		return roomSettingsOpen;
	}

	/** Un clic sur « Paramètres » dans la salle du serveur : ouvrir ou refermer les réglages (la souris seule). */
	public void toggleRoomSettings() {
		roomSettingsOpen = !roomSettingsOpen;
	}

	/**
	 * Un clic sur une ligne des réglages de la salle : la lampe et le niveau passent à la valeur suivante, et la salle
	 * en est prévenue. Les autres lignes n'ont rien à régler ici (le nombre de Ladybug a sa place dans la salle).
	 */
	public void clickRoomRow(Row row) {
		if (row == Row.LIT_LAMP || row == Row.START_LEVEL) {
			selectedRow = row;
			changeValue(1);
			actions.changeRoomSettings(settings);
		}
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
		case WEB_MULTIPLAYER -> openOnline();
		}
	}

	private void openOnline() {
		selectedOnlineEntry = OnlineEntry.CREATE;
		code.clear();
		screen = Screen.ONLINE;
	}

	private void applyOnOnline(MenuCommand command) {
		switch (command) {
		case UP -> selectedOnlineEntry = neighbour(OnlineEntry.values(), selectedOnlineEntry.ordinal(), -1);
		case DOWN -> selectedOnlineEntry = neighbour(OnlineEntry.values(), selectedOnlineEntry.ordinal(), 1);
		case LEFT -> changeValueOnOnline(command, -1);
		case RIGHT -> changeValueOnOnline(command, 1);
		case CONFIRM -> openSelectedOnlineEntry();
		case BACK -> screen = Screen.MAIN;
		}
	}

	/** Gauche et droite changent le nombre de joueurs du cadre « créer », ou déplacent le curseur du code. */
	private void changeValueOnOnline(MenuCommand command, int step) {
		if (selectedOnlineEntry == OnlineEntry.CREATE) {
			changeOnlinePlayers(step);
		} else {
			code.apply(command);
		}
	}

	private void changeOnlinePlayers(int step) {
		onlinePlayers = rotate(onlinePlayers, step, MAX_ONLINE_PLAYERS);
	}

	/** « Rejoindre » part avec le code tapé ; un code incomplet ouvre la saisie lettre par lettre (la manette). */
	private void openSelectedOnlineEntry() {
		switch (selectedOnlineEntry) {
		case CREATE -> {
			connecting();
			actions.createOnline(settings, onlinePlayers, this::showProgress);
		}
		case JOIN -> {
			if (code.isComplete()) {
				joinWithTheCode();
			} else {
				screen = Screen.ONLINE_CODE;
			}
		}
		}
	}

	private void applyOnOnlineCode(MenuCommand command) {
		switch (command) {
		case CONFIRM -> joinWithTheCode();
		case BACK -> screen = Screen.ONLINE;
		case UP, DOWN, LEFT, RIGHT -> code.apply(command);
		}
	}

	/** Un code incomplet ne part pas : le curseur reste dans le code. */
	private void joinWithTheCode() {
		if (code.isComplete()) {
			connecting();
			actions.joinOnline(code.text(), this::showProgress);
		}
	}

	private void connecting() {
		progress = OnlineProgress.CONNECTING;
		screen = Screen.ONLINE_STATUS;
		roomSettingsOpen = false;
	}

	/** Échap abandonne la connexion ; valider ne fait que fermer un échec. */
	private void applyOnOnlineStatus(MenuCommand command) {
		if (command == MenuCommand.BACK) {
			actions.cancelOnline();
			screen = Screen.ONLINE;
		} else if (command == MenuCommand.CONFIRM && progress.isFailure()) {
			screen = Screen.ONLINE;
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
