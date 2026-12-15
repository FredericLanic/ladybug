package com.kycox.game.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import com.kycox.game.Application;
import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.loop.SwingGameLoop;
import com.kycox.game.engine.view.MainFrame;
import com.kycox.game.tools.maths.DifficultyScale;

/**
 * Test 3.3 : le vrai contexte Spring du jeu (Spring Boot + application-context.xml)
 * se charge sans écran. Le profil « gui » n'est pas actif : ni fenêtre, ni vue,
 * ni clavier, ni son ; seulement le modèle.
 */
@SpringBootTest(classes = Application.class)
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
	void theModelIsThereButNoWindow() {
		assertThat(context.getBean(GameModel.class)).isNotNull();
		assertThat(context.getBeansOfType(MainFrame.class)).isEmpty();
		// pas de boucle du jeu non plus (4.1) : le test reste maître du temps
		assertThat(context.getBeansOfType(SwingGameLoop.class)).isEmpty();
		assertThat(context.getEnvironment().getActiveProfiles()).doesNotContain(GuiComponent.PROFILE);
	}
}
