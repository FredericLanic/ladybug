package com.kycox.game.constant.level.file;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.kycox.game.constant.contract.LevelStructure;
import com.kycox.game.engine.maze.MazeBorderCalculator;
import com.kycox.game.engine.maze.ScreenBlock;
import com.kycox.game.tools.Position;

/**
 * Un niveau lu dans un fichier, présenté au jeu sous la forme qu'il connaît
 * déjà, {@link LevelStructure} (étape 7B, pattern <b>Adapter</b>).
 *
 * <p>Ainsi {@code ManageLevel} et {@code Maze} ne changent pas : ils reçoivent
 * un {@code FileLevel} là où ils recevaient une classe écrite à la main.
 *
 * <p>Les bordures de chaque case sont calculées par {@link MazeBorderCalculator}
 * (étape 7C). Les indicateurs gardent leurs particularités : toute case qui n'est
 * pas un mur compte comme « accessible » ; seules les cases {@code .} et
 * {@code o} portent une gomme.
 *
 * <p>Les méga-gommes : celles écrites {@code o} dans la grille sont posées ici,
 * celles de {@code megagums: N} sont tirées au hasard par {@code Maze} en début
 * de partie (c'est {@link #getNbrMegaPoints()}).
 */
public final class FileLevel implements LevelStructure {
	private static final int NOT_ACCESSIBLE_POINT = 128;
	private static final int POINT = 16;

	private final LevelFile file;

	public FileLevel(LevelFile file) {
		this.file = file;
	}

	/** Le niveau lu dans le fichier, pour qui veut connaître son nom ou sa grille. */
	public LevelFile file() {
		return file;
	}

	@Override
	public java.util.Set<Position> getHiddenCells() {
		return file.hiddenZones().stream().flatMap(zone -> zone.cells().stream())
		        .collect(java.util.stream.Collectors.toUnmodifiableSet());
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
		var borders = new MazeBorderCalculator(file.width(), file.height(), file::isWall);
		for (var y = 0; y < file.height(); y++) {
			for (var x = 0; x < file.width(); x++) {
				var position = new Position(x, y);
				var block = new ScreenBlock(flagsOf(position), borders.bordersOf(position));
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
	public List<Position> getDoors() {
		return file.doors();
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

	private boolean isGum(Position p) {
		var c = file.cellAt(p);
		return c == LevelFile.GUM || c == LevelFile.MEGA_GUM;
	}

	/** Les indicateurs de la case (hors bordures) : « non accessible » pour un mur, gomme pour une case à gommes. */
	private int flagsOf(Position p) {
		if (file.isWall(p)) {
			return NOT_ACCESSIBLE_POINT;
		}
		return isGum(p) ? POINT : 0;
	}
}
