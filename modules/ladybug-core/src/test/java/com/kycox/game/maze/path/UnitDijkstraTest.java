package com.kycox.game.maze.path;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

/** Une case du plus court chemin : elle se souvient d'où l'on vient pour refaire le trajet. */
class UnitDijkstraTest {

	private static UnitDijkstra cell(int x, int y, int distance, UnitDijkstra previous) {
		var cell = new UnitDijkstra(null);
		cell.setCoordinate(new Position(x, y));
		cell.setDistance(distance);
		cell.setPreviousUnitDijkstra(previous);
		return cell;
	}

	@Test
	@DisplayName("le chemin se refait du départ jusqu'à la case, et toString le remonte")
	void theWayGoesFromTheStartToTheCell() {
		var start = cell(1, 1, 0, null);
		var middle = cell(2, 1, 1, start);
		var end = cell(2, 2, 2, middle);

		assertThat(end.getShorterWay()).containsExactly(new Position(1, 1), new Position(2, 1), new Position(2, 2));
		assertThat(end).hasToString("coord: (2,2)\ncoord: (2,1)\ncoord: (1,1)\n");
	}

	@Test
	@DisplayName("atteignable : la case de départ, ou une case qui a un précédent")
	void reachableCells() {
		var start = cell(1, 1, 0, null);

		assertThat(start.isReachable()).isTrue();
		assertThat(cell(2, 1, 1, start).isReachable()).isTrue();
		assertThat(new UnitDijkstra(null).isReachable()).isFalse();
	}
}
