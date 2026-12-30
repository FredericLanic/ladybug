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
package com.kycox.game.engine.view.map.rendering;

import com.kycox.game.tools.Position;
import com.kycox.game.engine.view.images.LevelImagesRedLines;
import com.kycox.game.tools.Utils;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.presentation.OutlineBlock;
import com.kycox.game.presentation.MazeOutline;

import java.awt.*;

@GuiComponent
public class TilesRenderingRedLines implements Rendering {

	@Override
	public void displayScreenBlockBorders(Graphics2D g2d, MazeOutline outline, int x, int y) {
		var screenBlock = outline.getBlock(Utils.convertGraphicPointToBlockPoint(new Position(x, y)));
		displayScreenBlock(g2d, screenBlock, x, y);
	}

	private void displayScreenBlock(Graphics2D g2d, OutlineBlock screenBlock, int x, int y) {
		if (!screenBlock.isBorderRight() && screenBlock.isBorderLeft() && screenBlock.isBorderUp()  && screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.NO_RIGHT_LEFT_UP_DOWN.getImage(), x, y, null);
		} else if (screenBlock.isBorderRight() && !screenBlock.isBorderLeft() && screenBlock.isBorderUp()  && screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.RIGHT_NO_LEFT_UP_DOWN.getImage(), x, y, null);
		} else if (screenBlock.isBorderRight() && screenBlock.isBorderLeft() && screenBlock.isBorderUp()  && screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.RIGHT_LEFT_UP_DOWN.getImage(), x, y, null);
		} else if (screenBlock.isBorderRight() && screenBlock.isBorderLeft() && screenBlock.isBorderUp()  && !screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.RIGHT_LEFT_UP_NO_DOWN.getImage(), x, y, null);
		} else if (screenBlock.isBorderRight() && screenBlock.isBorderLeft() && !screenBlock.isBorderUp()  && screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.RIGHT_LEFT_NO_UP_DOWN.getImage(), x, y, null);
		} else if (screenBlock.isBorderRight() && screenBlock.isBorderLeft() && !screenBlock.isBorderUp()  && !screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.RIGHT_LEFT_NO_UP_NO_DOWN.getImage(), x, y, null);
		} else if (!screenBlock.isBorderRight() && !screenBlock.isBorderLeft() && screenBlock.isBorderUp()  && screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.NO_RIGHT_NO_LEFT_UP_DOWN.getImage(), x, y, null);
		} else if (screenBlock.isBorderRight() && !screenBlock.isBorderLeft() && screenBlock.isBorderUp()  && !screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.RIGHT_NO_LEFT_UP_NO_DOWN.getImage(), x, y, null);
		} else if (!screenBlock.isBorderRight() && screenBlock.isBorderLeft() && screenBlock.isBorderUp()  && !screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.NO_RIGHT_LEFT_UP_NO_DOWN.getImage(), x, y, null);
		} else if (!screenBlock.isBorderRight() && screenBlock.isBorderLeft() && !screenBlock.isBorderUp()  && screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.NO_RIGHT_LEFT_NO_UP_DOWN.getImage(), x, y, null);
		} else if (screenBlock.isBorderRight() && !screenBlock.isBorderLeft() && !screenBlock.isBorderUp()  && screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.RIGHT_NO_LEFT_NO_UP_DOWN.getImage(), x, y, null);
		} else if (!screenBlock.isBorderRight() && !screenBlock.isBorderLeft() && screenBlock.isBorderUp()  && !screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.NO_RIGHT_NO_LEFT_UP_NO_DOWN.getImage(), x, y, null);
		} else if (!screenBlock.isBorderRight() && !screenBlock.isBorderLeft() && !screenBlock.isBorderUp()  && screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.NO_RIGHT_NO_LEFT_NO_UP_DOWN.getImage(), x, y, null);
		} else if (screenBlock.isBorderRight() && !screenBlock.isBorderLeft() && !screenBlock.isBorderUp()  && !screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.RIGHT_NO_LEFT_NO_UP_NO_DOWN.getImage(), x, y, null);
		} else if (!screenBlock.isBorderRight() && screenBlock.isBorderLeft() && !screenBlock.isBorderUp()  && !screenBlock.isBorderDown()) {
			g2d.drawImage(LevelImagesRedLines.NO_RIGHT_LEFT_NO_UP_NO_DOWN.getImage(), x, y, null);
		} else if (screenBlock.isNotAccessible()) {
			g2d.drawImage(LevelImagesRedLines.NO_RIGHT_NO_LEFT_NO_UP_NO_DOWN.getImage(), x, y, null);
		}
	}
}
