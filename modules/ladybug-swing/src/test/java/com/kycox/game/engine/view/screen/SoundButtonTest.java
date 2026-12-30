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
package com.kycox.game.engine.view.screen;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

import com.kycox.game.menu.ClickZones;
import com.kycox.game.preferences.LocalPreferences;

/** Le haut-parleur du menu : ce qu'il montre et ce que fait un clic. */
class SoundButtonTest {
	private final BufferedImage image = new BufferedImage(60, 50, BufferedImage.TYPE_INT_RGB);
	private final LocalPreferences preferences = new LocalPreferences();
	private final ClickZones zones = new ClickZones();
	private final SoundButton button = new SoundButton(
	        new CenteredText(new Font(Font.DIALOG, Font.PLAIN, 12), font -> image.createGraphics().getFontMetrics(font)),
	        preferences, preferences::toggleSound, zones);

	private boolean showsRed() {
		zones.clear();
		var g2d = image.createGraphics();
		g2d.setColor(Color.black);
		g2d.fillRect(0, 0, image.getWidth(), image.getHeight());
		button.draw(g2d);
		g2d.dispose();
		for (var x = 0; x < image.getWidth(); x++) {
			for (var y = 0; y < image.getHeight(); y++) {
				var color = new Color(image.getRGB(x, y));
				if (color.getRed() > 200 && color.getGreen() < 60 && color.getBlue() < 60) {
					return true;
				}
			}
		}
		return false;
	}

	@Test
	void aClickCutsTheSoundAndShowsTheCross() {
		assertThat(showsRed()).isFalse();

		var clicked = zones.click(SoundButton.BOUNDS.x() + 1, SoundButton.BOUNDS.y() + 1);

		assertThat(clicked).isTrue();
		assertThat(preferences.isSoundActive()).isFalse();
		assertThat(showsRed()).isTrue();
	}

	/** La poursuite du menu passe sous le bouton : elle ne doit pas se voir à travers. */
	@Test
	void theButtonHidesWhatPassesBehindIt() {
		var g2d = image.createGraphics();
		g2d.setColor(Color.green);
		g2d.fillRect(0, 0, image.getWidth(), image.getHeight());

		button.draw(g2d);
		g2d.dispose();

		var insideTheButton = new Color(image.getRGB(SoundButton.BOUNDS.x() + 4, SoundButton.BOUNDS.y() + 4));
		assertThat(insideTheButton).isEqualTo(Color.black);
	}

	@Test
	void aSecondClickBringsTheSoundBack() {
		showsRed();

		zones.click(SoundButton.BOUNDS.x() + 1, SoundButton.BOUNDS.y() + 1);
		zones.click(SoundButton.BOUNDS.x() + 1, SoundButton.BOUNDS.y() + 1);

		assertThat(preferences.isSoundActive()).isTrue();
	}
}
