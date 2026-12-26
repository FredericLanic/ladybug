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
package com.kycox.game.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import org.springframework.context.ConfigurableApplicationContext;

import com.kycox.game.engine.controller.ConnectedPads;
import com.kycox.game.Application;
import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.input.InputSource;
import com.kycox.game.engine.loop.SwingGameLoop;
import com.kycox.game.engine.view.MainFrame;
import com.kycox.game.tools.maths.DifficultyScale;

/**
 * Test 3.3 : le vrai contexte Spring du jeu (Spring Boot + application-context.xml)
 * se charge sans écran. Le profil « gui » n'est pas actif : ni fenêtre, ni vue,
 * ni clavier, ni son ; seulement le modèle.
 */
@SpringBootTest(classes = Application.class)
@Tag("integration")
class SpringContextTest {
	@Autowired
	private ApplicationContext context;
	@Autowired
	private GhostsGroup ghostsGroup;

	@Test
	void theXmlCreatesTheFourGhosts() {
		assertThat(ghostsGroup.getGhosts()).extracting(Ghost::getName)
		        .containsExactly("Zorg", "Krok", "Blub", "Fizz");
	}

	@Test
	void theFourLadybugsHaveUniqueNamesAndColors() {
		var ladybugs = context.getBeansOfType(Ladybug.class).values();
		assertThat(ladybugs).extracting(Ladybug::getName).containsExactlyInAnyOrder("Ladybug", "Paprika", "Pickle",
		        "Bubulle");
		assertThat(ladybugs).extracting(Ladybug::getColor).containsExactlyInAnyOrder(LadybugColor.values());
	}

	@Test
	void theBlueLadybugIsThePrimaryOneAndAloneInTheGroup() {
		assertThat(context.getBean(Ladybug.class).getName()).isEqualTo("Ladybug");
		assertThat(context.getBean(LadybugsGroup.class).getLadybugs()).extracting(Ladybug::getName)
		        .containsExactly("Ladybug");
	}

	@Test
	void theXmlEndsTheGameAtLevelThirty() {
		// I24 : la difficulté plafonne au niveau 30, et le niveau 30 réussi gagne la partie
		assertThat(context.getBean(DifficultyScale.class)).isEqualTo(new DifficultyScale(30, 30));
	}

	@Test
	void theLocalRoomCanBeBuiltFromTheGameBeans() {
		// les manettes branchées sont un composant d'écran, absent d'un contexte sans fenêtre
		((ConfigurableApplicationContext) context).getBeanFactory().registerSingleton("connectedPads",
		        new ConnectedPads());
		var room = context.getAutowireCapableBeanFactory().createBean(LocalRoom.class);

		room.join(InputSource.KEYBOARD_ARROWS);

		assertThat(room.seats()).extracting(LocalRoom.Seat::character).containsExactly("Ladybug");
	}

	@Test
	void theModelIsThereButNoWindow() {
		assertThat(context.getBean(GameModel.class)).isNotNull();
		assertThat(context.getBeansOfType(MainFrame.class)).isEmpty();
		// pas de boucle du jeu non plus (4.1) : le test reste maître du temps
		assertThat(context.getBeansOfType(SwingGameLoop.class)).isEmpty();
		assertThat(context.getEnvironment().getActiveProfiles()).doesNotContain(GuiComponent.PROFILE);
	}
}
