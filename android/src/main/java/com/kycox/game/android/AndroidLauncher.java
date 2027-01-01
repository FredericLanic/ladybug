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
package com.kycox.game.android;

import java.util.Locale;

import android.os.Bundle;
import android.view.WindowManager.LayoutParams;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.kycox.game.libgdx.BundleMessages;
import com.kycox.game.libgdx.LadybugGame;
import com.kycox.game.libgdx.ScreenKeeper;
import com.kycox.game.libgdx.scene.GameSession;

/** Ouvre le jeu libGDX sur Android. */
public final class AndroidLauncher extends AndroidApplication {
	@Override
	protected void onCreate(Bundle state) {
		super.onCreate(state);
		var saveDirectory = getFilesDir().toPath();
		var session = new GameSession(saveDirectory, saveDirectory, new BundleMessages(Locale.getDefault()),
		        System::nanoTime);
		initialize(new LadybugGame(session, screenKeeper()), configuration());
	}

	/** La fenêtre ne se règle que depuis le fil de l'interface, pas depuis celui du jeu. */
	private ScreenKeeper screenKeeper() {
		return new ScreenKeeper() {
			@Override
			public void keepOn() {
				runOnUiThread(() -> getWindow().addFlags(LayoutParams.FLAG_KEEP_SCREEN_ON));
			}

			@Override
			public void release() {
				runOnUiThread(() -> getWindow().clearFlags(LayoutParams.FLAG_KEEP_SCREEN_ON));
			}
		};
	}

	private static AndroidApplicationConfiguration configuration() {
		var configuration = new AndroidApplicationConfiguration();
		configuration.useImmersiveMode = true;
		// le pochoir et le lissage dont l'intro a besoin
		configuration.stencil = 8;
		configuration.numSamples = 4;
		configuration.useAccelerometer = false;
		configuration.useCompass = false;
		// le jeu se place lui-même sous l'encoche, sur toutes les versions d'Android
		configuration.renderUnderCutout = true;
		return configuration;
	}
}
