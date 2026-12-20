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
package com.kycox.game.engine.view.down;

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.engine.view.images.ImageUtils;
import jakarta.annotation.PostConstruct;
import lombok.Setter;
import com.kycox.game.launcher.GuiComponent;

import javax.swing.*;
import java.awt.*;
import java.io.Serial;
import java.util.List;

@GuiComponent
public class StatusGameView extends JPanel {
	@Serial
	private static final long serialVersionUID = 4546077700634533519L;
	@Setter
	private String currentProgramMessage;
	/** Les personnages des joueurs : les Ladybug, puis les fantômes humains. */
	private transient List<PlayerLives> players = List.of();
	@Setter
	private boolean inGame;
	@Setter
	private int score;
	private final Font smallFont = new Font("CrackMan", Font.BOLD, 14);

	/** Écart entre la fin d'un dessin et le début du joueur suivant (place du « x 3 »). */
	static final int SLOT_GAP = 30;
	/** Lignes et marge des textes calés à droite. */
	private static final int FIRST_LINE = 10;
	private static final int SECOND_LINE = 30;
	private static final int RIGHT_MARGIN = 5;

	/**
	 * Un joueur dans le bandeau : son dessin et ses vies restantes (20.4.3).
	 *
	 * @param image dessin du personnage
	 * @param lives vies restantes
	 */
	public record PlayerLives(Image image, int lives) {
	}

	/**
	 * Taille maximale du dessin de Ladybug (et du fantôme joueur) à côté des vies :
	 * celle d'une case, comme dans le labyrinthe (étape 2.8, demande de Frédéric).
	 */
	static final int MAX_IMAGE_SIZE = GameMainConstants.BLOCK_SIZE;

	/**
	 * Taille du dessin : toute la hauteur de la bande, au lieu de la moitié
	 * (avant 2.8 : 18 px dans une zone de 96), sans dépasser
	 * {@link #MAX_IMAGE_SIZE}.
	 */
	static int imageSize(int bandHeight, int delta) {
		return Math.max(1, Math.min(bandHeight - 2 * delta, MAX_IMAGE_SIZE));
	}

	/** Abscisse du joueur numéro {@code index}, chacun à la suite du précédent. */
	static int slotX(int index, int imageSize, int delta) {
		return delta + index * (imageSize + SLOT_GAP);
	}

	public void setPlayers(List<PlayerLives> players) {
		this.players = List.copyOf(players);
	}

	void display(Graphics g) {
		var delta = 2;
		var size = imageSize(getHeight(), delta);
		for (var index = 0; index < players.size(); index++) {
			var player = players.get(index);
			displayNbrLifes(g, ImageUtils.resizeImage(player.image(), size, size), player.lives(),
			        slotX(index, size, delta), 0);
		}
		if (inGame) {
			displayScore(g, "Score: " + score, slotX(players.size(), size, delta));
		}
		displayMessageToRight(g, currentProgramMessage);
	}

	/**
	 * Le score au milieu du bandeau ; quand les joueurs arrivent jusque-là, il passe
	 * à droite, sous le message.
	 */
	private void displayScore(Graphics g, String text, int playersEnd) {
		g.setFont(smallFont);
		g.setColor(Color.WHITE);
		var width = getFontMetrics(smallFont).stringWidth(text);
		var centered = (getWidth() - width) / 2;
		if (centered >= playersEnd) {
			g.drawString(text, centered, getHeight() / 4);
		} else {
			g.drawString(text, getWidth() - width - RIGHT_MARGIN, SECOND_LINE);
		}
	}

	private void displayMessageToRight(Graphics g, String message) {
		// rien à afficher avant le premier battement du jeu : depuis l'étape 4.1, la
		// fenêtre est dessinée une première fois avant que la boucle ne démarre
		if (message == null) {
			return;
		}
		g.setFont(smallFont);
		g.setColor(Color.WHITE);
		var metr = getFontMetrics(smallFont);
		var coordX = getWidth() - metr.stringWidth(message) - RIGHT_MARGIN;
		g.drawString(message, coordX, FIRST_LINE);
	}

	private void displayNbrLifes(Graphics g, Image imageBody, int nbrLifes, int x, int y) {
		g.drawImage(imageBody, x, y, this);
		g.setColor(Color.YELLOW);
		g.setFont(smallFont);
		var coordX = x + imageBody.getWidth(null);
		var coordY = y + imageBody.getHeight(null) / 2 + smallFont.getSize() / 2;
		g.drawString("x " + nbrLifes, coordX, coordY);
	}

	@PostConstruct
	public void init() {
		setBackground(Color.BLACK);
	}

	@Override
	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		display(g);
	}
}
