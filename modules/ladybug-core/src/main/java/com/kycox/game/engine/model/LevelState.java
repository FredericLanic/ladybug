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

import java.util.Arrays;
import java.util.Objects;

import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.constant.sounds.LevelMusic;
import com.kycox.game.snapshot.OpeningStep;
import com.kycox.game.tools.GameRandom;
import com.kycox.game.tools.maths.DifficultyScale;
import com.kycox.game.tools.maths.LitLampMode;
import lombok.Getter;

/**
 * Ce que le jeu décide pour le niveau en cours, en plus du labyrinthe : le mode
 * lampe (cercle de lumière autour des joueurs) et le style de dessin des murs.
 *
 * <p>Étape 4.5 : ces deux choix vivaient dans le labyrinthe ({@code Maze}),
 * alors qu'ils ne décrivent pas sa forme. Ils font partie de l'état partagé du
 * jeu : en réseau (étape 9), l'hôte les décidera pour tous les joueurs. À ne pas
 * confondre avec les préférences propres à chaque poste
 * ({@code LocalPreferences}).</p>
 */
public class LevelState {
	/** Réglée dans le XML ; l'échelle historique si le jeu n'est pas démarré par Spring. */
	private final DifficultyScale difficultyScale;
	@Getter
	private boolean litLampMode = false;
	/** La lampe demandée pour chaque niveau de cette partie (« Paramètres » du web). */
	private LampRule lampRule = LampRule.DRAWN;
	@Getter
	private LevelRendering levelRendering = LevelRendering.getDefaultLevelRendering();

	/** La musique tirée pour le niveau ; {@code null} tant qu'aucun niveau n'a commencé. */
	private LevelMusic levelMusic;

	/** L'étape du départ à écrire, tant que le premier niveau commence. */
	@Getter
	private OpeningStep openingStep = OpeningStep.NONE;
	/** Une partie vient d'être lancée : son premier niveau commence par les étapes du départ. */
	private boolean openingRequested = false;

	/**
	 * Propriété système qui impose le mode lampe à chaque niveau, pour tester ou
	 * filmer : {@code -Dladybug.litLamp=true} (allumée) ou {@code false} (éteinte).
	 */
	public static final String LIT_LAMP_PROPERTY = "ladybug.litLamp";

	/** Le premier niveau où le solo peut allumer la lampe. */
	private static final int FIRST_DRAWN_LAMP_LEVEL = 4;

	/** L'état du niveau avec l'échelle de difficulté historique. */
	public LevelState() {
		this(DifficultyScale.DEFAULT);
	}

	/**
	 * @param difficultyScale l'échelle de difficulté, réglée dans le XML (étape 8.5c-4 : donnée par
	 *                        {@code spring.GameModelConfiguration}, plus injectée par Spring dans le champ)
	 */
	public LevelState(DifficultyScale difficultyScale) {
		this.difficultyScale = difficultyScale;
	}

	/** La musique d'ambiance du niveau en cours. */
	public LevelMusic getLevelMusic() {
		return Objects.requireNonNullElse(levelMusic, LevelMusic.JOYFUL_JUNGLE);
	}

	/** Tire au hasard la musique du niveau qui commence, jamais celle du niveau précédent. */
	public void drawLevelMusic() {
		var candidates = Arrays.stream(LevelMusic.values()).filter(music -> music != levelMusic).toList();
		levelMusic = candidates.get(GameRandom.nextMusicInt(candidates.size()));
	}

	/**
	 * Fixe le mode lampe du niveau selon la règle choisie ({@link LampRule}). Quand le mode est
	 * tiré au hasard, {@value #LIT_LAMP_PROPERTY} ({@code true} ou {@code false}) l'impose.
	 */
	public void drawLitLampMode(int numLevel) {
		litLampMode = switch (lampRule) {
			case ALWAYS -> true;
			case NEVER -> false;
			case DRAWN_FROM_LEVEL_4 -> numLevel >= FIRST_DRAWN_LAMP_LEVEL && drawnLamp(numLevel);
			case DRAWN -> drawnLamp(numLevel);
		};
	}

	/** Le tirage au hasard, plus souvent allumé dans les niveaux avancés. */
	private boolean drawnLamp(int numLevel) {
		var forced = System.getProperty(LIT_LAMP_PROPERTY);
		if ("true".equalsIgnoreCase(forced) || "false".equalsIgnoreCase(forced)) {
			return Boolean.parseBoolean(forced);
		}
		return LitLampMode.isLitLampMode(numLevel, difficultyScale);
	}

	/** Demande les étapes du départ pour le prochain niveau : une partie commence. */
	public void requestOpening() {
		openingRequested = true;
	}

	/** @return vrai, une seule fois, si le niveau qui commence est le premier de la partie */
	public boolean takeOpeningRequest() {
		var requested = openingRequested;
		openingRequested = false;
		return requested;
	}

	/** @param step l'étape du départ à écrire maintenant */
	public void showOpening(OpeningStep step) {
		openingStep = step;
	}

	/** @param rule quand la lampe s'allume dans la partie à venir */
	public void chooseLampRule(LampRule rule) {
		lampRule = rule;
	}

	/** Le dernier niveau de la partie. */
	public int lastLevel() {
		return difficultyScale.lastLevel();
	}

	/** Touche F6 : allume ou éteint la lampe. */
	public void toggleLitLampMode() {
		litLampMode = !litLampMode;
	}

	/**
	 * Choisit le style de dessin des murs : au hasard pendant une partie, le style
	 * par défaut sur l'écran de présentation.
	 */
	public void drawLevelRendering(boolean isInGame) {
		levelRendering = isInGame ? LevelRendering.getRandomizeLevelRendering()
		        : LevelRendering.getDefaultLevelRendering();
	}
}
