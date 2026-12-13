package com.kycox.game.body;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.testutil.Ghosts;

/**
 * Tests de {@link GhostsGroup} : qui joue quel fantôme (humain ou ordinateur).
 * <p>
 * Ces tests complètent {@link HumanGhostsTest}, qui couvre le choix des
 * fantômes humains et la règle C50. Ici : le retour à l'ordinateur (C57, la
 * manette perdue) et le mode un joueur.
 */
class GhostsGroupTest {
	private final Ghost krok = Ghosts.named("Krok");
	private final Ghost fizz = Ghosts.named("Fizz");
	private final GhostsGroup group = new GhostsGroup();

	@BeforeEach
	void setUp() {
		group.setGhosts(List.of(krok, fizz));
		// départ commun : les deux fantômes sont humains
		krok.setComputed(false);
		fizz.setComputed(false);
	}

	@Test
	@DisplayName("giveBackToComputer rend à l'ordinateur le fantôme nommé, et lui seul")
	void giveBackToComputerOnlyTheNamedGhost() {
		group.giveBackToComputer("Fizz");

		assertThat(fizz.isComputed()).isTrue();
		assertThat(krok.isComputed()).isFalse();
	}

	@Test
	@DisplayName("giveBackToComputer avec un nom inconnu ne change rien")
	void giveBackToComputerUnknownNameChangesNothing() {
		group.giveBackToComputer("Personne");

		assertThat(krok.isComputed()).isFalse();
		assertThat(fizz.isComputed()).isFalse();
	}

	@Test
	@DisplayName("setAllComputed rend tous les fantômes à l'ordinateur (mode un joueur)")
	void setAllComputedGivesEveryGhostToTheComputer() {
		group.setAllComputed();

		assertThat(krok.isComputed()).isTrue();
		assertThat(fizz.isComputed()).isTrue();
		assertThat(group.getHumanGhosts()).isEmpty();
	}

	@Test
	@DisplayName("setFear(true) effraie tous les fantômes, sauf celui qui est en train de mourir")
	void fearScaresEveryoneButTheDyingGhost() {
		fizz.setStatus(GhostStatus.DYING);

		group.setFear(true);

		assertThat(krok.getStatus()).isEqualTo(GhostStatus.SCARED);
		assertThat(fizz.getStatus()).isEqualTo(GhostStatus.DYING);
	}

	@Test
	@DisplayName("setFear(false) remet les fantômes effrayés en normal, sauf celui qui est en train de mourir")
	void endOfFearRestoresNormalExceptTheDyingGhost() {
		krok.setStatus(GhostStatus.SCARED);
		fizz.setStatus(GhostStatus.DYING);

		group.setFear(false);

		assertThat(krok.getStatus()).isEqualTo(GhostStatus.NORMAL);
		assertThat(fizz.getStatus()).isEqualTo(GhostStatus.DYING);
	}

	@Test
	@DisplayName("setFlashActive fait clignoter les fantômes effrayés, et eux seuls")
	void flashOnlyConcernsScaredGhosts() {
		krok.setStatus(GhostStatus.SCARED);
		fizz.setStatus(GhostStatus.NORMAL);

		group.setFlashActive();

		assertThat(krok.getStatus()).isEqualTo(GhostStatus.FLASH);
		assertThat(fizz.getStatus()).isEqualTo(GhostStatus.NORMAL);
	}
}
