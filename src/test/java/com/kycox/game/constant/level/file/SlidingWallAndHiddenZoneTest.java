package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

class SlidingWallAndHiddenZoneTest {
	@Test
	@DisplayName("un mur glissant sépare deux cases voisines, dans les deux ordres")
	void slidingWallSeparatesNeighbours() {
		var wall = new SlidingWall(new Position(5, 3), new Position(5, 4));
		assertThat(wall.separates(new Position(5, 3), new Position(5, 4))).isTrue();
		assertThat(wall.separates(new Position(5, 4), new Position(5, 3))).isTrue();
		assertThat(wall.separates(new Position(5, 3), new Position(6, 3))).isFalse();
	}

	@Test
	@DisplayName("un mur glissant refuse deux cases non voisines")
	void slidingWallRejectsNonNeighbours() {
		assertThatThrownBy(() -> new SlidingWall(new Position(1, 1), new Position(2, 2)))
		        .isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new SlidingWall(new Position(1, 1), new Position(1, 1)))
		        .isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new SlidingWall(new Position(1, 1), new Position(3, 1)))
		        .isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	@DisplayName("une zone cachée range ses coins et contient ses bords")
	void hiddenZoneNormalisesCorners() {
		var zone = new HiddenZone(new Position(11, 2), new Position(7, 2));
		assertThat(zone.from()).isEqualTo(new Position(7, 2));
		assertThat(zone.to()).isEqualTo(new Position(11, 2));
		assertThat(zone.contains(new Position(7, 2))).isTrue();
		assertThat(zone.contains(new Position(11, 2))).isTrue();
		assertThat(zone.contains(new Position(9, 2))).isTrue();
		assertThat(zone.contains(new Position(12, 2))).isFalse();
		assertThat(zone.contains(new Position(9, 3))).isFalse();
	}
}
