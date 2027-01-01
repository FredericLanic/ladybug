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
package com.kycox.game.constant.sounds;

/**
 * Enumération des sons à écouter dans le jeu : de simples noms de sons, avec le nom de leur
 * fichier {@code .wav}.
 *
 * <p>Le modèle du jeu ({@code NewSounds}) et la photo de la partie n'utilisent que ces noms. Le
 * chargement et la lecture des {@code Clip} sont faits côté vue, par
 * {@code engine.view.sound.SoundClips} (étape 8.5b-3a) : le futur cœur ne connaît pas
 * {@code javax.sound}.
 */
public enum Sounds {
	COMMON_TELEPORT("common_teleport.wav"), GAME_BEGIN_LEVEL("game_begin_level.wav"),
	JOYFUL_JUNGLE_1("joyful_jungle_1.wav"), JOYFUL_JUNGLE_2("joyful_jungle_2.wav"),
	JOYFUL_JUNGLE_3("joyful_jungle_3.wav"), JOYFUL_JUNGLE_4("joyful_jungle_4.wav"),
	SKY_BLUE_STREET_1("sky_blue_street_1.wav"), SKY_BLUE_STREET_2("sky_blue_street_2.wav"),
	SKY_BLUE_STREET_3("sky_blue_street_3.wav"), SKY_BLUE_STREET_4("sky_blue_street_4.wav"),
	PURE_RACEWAY_1("pure_raceway_1.wav"), PURE_RACEWAY_2("pure_raceway_2.wav"),
	PURE_RACEWAY_3("pure_raceway_3.wav"), PURE_RACEWAY_4("pure_raceway_4.wav"),
	GHOST_EATEN("ghost_eaten.wav"), GHOST_REGENERATE("ghost_regenerate.wav"), GHOST_SCARED("ghost_scared.wav"),
	GHOST_SURVIVOR("ghost_survivor.wav"), LADYBUG_CHOMP("ladybug_chomp.wav"), LADYBUG_EAT_FRUIT("ladybug_eatfruit.wav"),
	LADYBUG_EAT_GHOST("ladybug_eatghost.wav"), LADYBUG_EXTRA_PAC("ladybug_extralife.wav"),
	LADYBUG_INTERMISSION("ladybug_intermission.wav"), LADYBUG_IS_DYING("ladybug_death.wav"),
	MENU_MUSIC("menu_music.wav");

	private final String fileName;

	Sounds(String fileName) {
		this.fileName = fileName;
	}

	/** Nom du fichier {@code .wav}, dans {@code sound/wav/}. */
	public String getFileName() {
		return fileName;
	}
}
