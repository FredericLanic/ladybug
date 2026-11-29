package com.kycox.game.constant.level.file;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import com.kycox.game.constant.contract.LevelStructure;
import com.kycox.game.engine.maze.ScreenBlock;
import com.kycox.game.tools.Position;

/**
 * Outil de test (étape 7B) : fabrique le {@link LevelFile} qui correspond à un
 * ancien niveau écrit en Java, pour vérifier que le nouveau chargement donne
 * exactement le même niveau.
 *
 * <p>Les anciens niveaux ne distinguent que mur et case libre : toute case libre
 * porte une gomme, d'où le {@code .} partout. Leurs méga-gommes sont tirées au
 * hasard, d'où {@code randomMegaGums}.
 */
final class LegacyLevelConverter {
	private LegacyLevelConverter() {
	}

	static LevelFile toLevelFile(String name, LevelStructure level) {
		var rows = new ArrayList<String>();
		var blocks = level.getLstBlocks();
		for (var y = 0; y < level.getNbrLines(); y++) {
			var row = new StringBuilder();
			for (var x = 0; x < level.getNbrBlocksByLine(); x++) {
				ScreenBlock block = blocks.get(y * level.getNbrBlocksByLine() + x);
				row.append(block.isNotAccessible() ? LevelFile.WALL : LevelFile.GUM);
			}
			rows.add(row.toString());
		}
		return new LevelFile(name, rows, level.getInitLadybugBlockPos(), level.getGhostRegenerateBlockPoint(),
		        pairs(level), List.of(), List.of(), level.getNbrMegaPoints());
	}

	/** Les téléportations des anciens niveaux sont écrites dans les deux sens : on garde une paire sur deux. */
	private static List<TeleportPair> pairs(LevelStructure level) {
		var pairs = new ArrayList<TeleportPair>();
		var seen = new HashSet<Position>();
		level.getTeleportPoints().forEach((from, to) -> {
			if (!seen.contains(to)) {
				pairs.add(new TeleportPair(from, to));
			}
			seen.add(from);
		});
		return pairs;
	}
}
