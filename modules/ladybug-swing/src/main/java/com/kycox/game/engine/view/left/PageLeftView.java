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
package com.kycox.game.engine.view.left;

import java.awt.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;

import org.springframework.context.ApplicationListener;

import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.view.ghost.GhostPalette;
import com.kycox.game.engine.view.images.MainGraphicStructure;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.Position;

@GuiComponent
public class PageLeftView extends JPanel implements ApplicationListener<EventGameModel>, MainGraphicStructure {
	/** La photo du dernier battement (4.6). */
	private transient GameSnapshot snapshot;
	/** Réglages de ce poste : le mode debug (4.5). */
	private final transient LocalPreferences localPreferences;

	public PageLeftView(LocalPreferences localPreferences) {
		this.localPreferences = localPreferences;
	}

	@Override
	public void paintComponent(Graphics g) {
		// le fond noir est toujours peint, même avant le premier battement : sinon la
		// zone restait blanche tant que rien ne la redessinait (4.1)
		setFocusable(false);
		setBackground(Color.BLACK);
		super.paintComponent(g);
		if (snapshot != null && localPreferences.isDebugMode()) {
			draw(g);
		}
	}

	private void draw(Graphics g) {
		var g2d = (Graphics2D) g;
		snapshot.playerLadybug().ifPresent(ladybug -> {
			drawLadybugInfos(g2d, ladybug);
			drawGhostsInfos(g2d, snapshot.ghosts(), ladybug);
		});
	}

	private void drawGhostsInfos(Graphics2D g2d, List<GhostSnapshot> ghosts, LadybugSnapshot ladybug) {
		AtomicInteger y = new AtomicInteger(250);

		ghosts.forEach(
			ghost -> {
				g2d.setColor(GhostPalette.of(ghost.color()));

				g2d.drawString(ghost.name(), 10  , y.getAndAdd(20));
				g2d.setColor(Color.WHITE);
				g2d.drawString("pos: " + shortPosition(ghost.position()), 20, y.getAndAdd(20));
				g2d.drawString("status: " + ghost.status(), 20, y.getAndAdd(20));

				if (ghost.speedIndex() >= ladybug.speedIndex()) {
					g2d.setColor(Color.RED);
				} else if (ghost.speedIndex() == ladybug.speedIndex() - 1) {
					g2d.setColor(Color.ORANGE);
				} else if (ghost.speedIndex() == ladybug.speedIndex() - 2) {
					g2d.setColor(Color.YELLOW);
				}
				g2d.drawString("speed index: " + ghost.speedIndex(), 20, y.getAndAdd(20));

				g2d.setColor(Color.WHITE);
				if (ghost.moveStyle() == Ghost.MoveStyle.MOVE_TO) {
					g2d.setColor(Color.RED);
				}
				g2d.drawString("style: " + ghost.moveStyle(), 20, y.getAndAdd(20));
			}
		);
	}

	private void drawLadybugInfos(Graphics2D g2d, LadybugSnapshot ladybug) {
		int y = 10;

		g2d.setColor(Color.WHITE);
		g2d.drawString(ladybug.name(), 10, y+=20);
		g2d.drawString("pos: " + shortPosition(ladybug.position()), 20, y+=20);
		g2d.drawString("view: " + ladybug.viewDirection(), 20, y+=20);
		g2d.drawString("status: " + ladybug.status(), 20, y+=20);
		g2d.drawString("speed index: " + ladybug.speedIndex(), 20, y+=20);
	}

	/**
	 * Position en pixels sous la forme « x,y » : la forme complète
	 * {@code Position[x=…, y=…]} dépassait de la bande gauche, qui est plus
	 * étroite depuis la zone de jeu de 21 cases (7F-0).
	 */
	private static String shortPosition(Position position) {
		return position.x() + "," + position.y();
	}

	@Override
	public void setPreferredSize(Dimension preferredSize) {
		super.setPreferredSize(preferredSize);
	}

	@Override
	public void onApplicationEvent(EventGameModel event) {
		snapshot = event.getSnapshot();
		repaint();
	}
}