package com.kycox.game.constant.level.file;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.kycox.game.constant.contract.LevelStructure;
import com.kycox.game.engine.maze.ScreenBlock;
import com.kycox.game.tools.Position;

/**
 * Un niveau lu dans un fichier, présenté au jeu sous la forme qu'il connaît
 * déjà, {@link LevelStructure} (étape 7B, pattern <b>Adapter</b>).
 *
 * <p>Ainsi {@code ManageLevel} et {@code Maze} ne changent pas : ils reçoivent
 * un {@code FileLevel} là où ils recevaient une classe écrite à la main.
 *
 * <p>Le calcul des bordures de chaque case est recopié tel quel de l'ancien
 * code des niveaux écrits en Java (supprimé en 7B) : l'étape 7C le refera, ici on ne
 * change aucun comportement. Il garde ses particularités : toute case qui n'est
 * pas un mur compte comme « accessible » ; seules les cases {@code .} et
 * {@code o} portent une gomme.
 *
 * <p>Les méga-gommes : celles écrites {@code o} dans la grille sont posées ici,
 * celles de {@code megagums: N} sont tirées au hasard par {@code Maze} en début
 * de partie (c'est {@link #getNbrMegaPoints()}).
 */
public final class FileLevel implements LevelStructure {
	private static final int DOWN = 8;
	private static final int LEFT = 1;
	private static final int NOT_ACCESSIBLE_POINT = 128;
	private static final int POINT = 16;
	private static final int RIGHT = 4;
	private static final int UP = 2;

	private final LevelFile file;

	public FileLevel(LevelFile file) {
		this.file = file;
	}

	/** Le niveau lu dans le fichier, pour qui veut connaître son nom ou sa grille. */
	public LevelFile file() {
		return file;
	}

	@Override
	public Position getGhostRegenerateBlockPoint() {
		return file.ghostRegen();
	}

	@Override
	public Position getInitLadybugBlockPos() {
		return file.ladybugStart();
	}

	@Override
	public List<ScreenBlock> getLstBlocks() {
		var blocks = new ArrayList<ScreenBlock>();
		for (var y = 0; y < file.height(); y++) {
			for (var x = 0; x < file.width(); x++) {
				var position = new Position(x, y);
				var block = new ScreenBlock(screenBlockValue(position));
				block.setCoordinate(position);
				if (file.cellAt(position) == LevelFile.MEGA_GUM) {
					block.addMegaPoint();
				}
				blocks.add(block);
			}
		}
		return blocks;
	}

	@Override
	public int getNbrBlocksByLine() {
		return file.width();
	}

	@Override
	public int getNbrLines() {
		return file.height();
	}

	/** Nombre de méga-gommes tirées <b>au hasard</b> ; celles de la grille ({@code o}) sont déjà posées. */
	@Override
	public int getNbrMegaPoints() {
		return file.randomMegaGums();
	}

	@Override
	public Map<Position, Position> getTeleportPoints() {
		return file.teleportMap();
	}

	/** Vrai si la case est dans la grille et n'est pas un mur. */
	private boolean isOpen(int x, int y) {
		return file.isInside(new Position(x, y)) && !file.isWall(new Position(x, y));
	}

	private boolean isGum(Position p) {
		var c = file.cellAt(p);
		return c == LevelFile.GUM || c == LevelFile.MEGA_GUM;
	}

	private int screenBlockValue(Position p) {
		var x = p.x();
		var y = p.y();
		var value = 0;
		// Bord de la grille : une bordure, quelle que soit la case
		if (y == 0) {
			value += UP;
		}
		if (y == file.height() - 1) {
			value += DOWN;
		}
		if (x == 0) {
			value += LEFT;
		}
		if (x == file.width() - 1) {
			value += RIGHT;
		}
		if (file.isWall(p)) {
			// un mur a une bordure vers chaque voisin libre
			value += NOT_ACCESSIBLE_POINT;
			value += isOpen(x, y - 1) ? UP : 0;
			value += isOpen(x, y + 1) ? DOWN : 0;
			value += isOpen(x - 1, y) ? LEFT : 0;
			value += isOpen(x + 1, y) ? RIGHT : 0;
		} else {
			// une case libre a une bordure vers chaque voisin mur
			value += isGum(p) ? POINT : 0;
			value += isWallInside(x, y - 1) ? UP : 0;
			value += isWallInside(x, y + 1) ? DOWN : 0;
			value += isWallInside(x - 1, y) ? LEFT : 0;
			value += isWallInside(x + 1, y) ? RIGHT : 0;
		}
		return value;
	}

	/** Vrai si la case est dans la grille et est un mur. */
	private boolean isWallInside(int x, int y) {
		return file.isInside(new Position(x, y)) && file.isWall(new Position(x, y));
	}
}
