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
package com.kycox.game.engine.controller;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.engine.model.SnapshotPublisher;
import com.kycox.game.launcher.GuiComponent;

/**
 * Relie les parties du serveur au poste : leurs photos sont annoncées comme celles du jeu local,
 * pour que les vues, les sons et les vibrations n'aient rien à changer.
 */
@GuiComponent
public class RemoteGames implements OnlineGames {
	private final SnapshotPublisher publisher;
	private final GameModelForController model;
	private final GameMessaging messaging;

	public RemoteGames(SnapshotPublisher publisher, GameModelForController model, GameMessaging messaging) {
		this.publisher = publisher;
		this.model = model;
		this.messaging = messaging;
	}

	@Override
	public OnlineGame open(OnlineSession session) {
		return new OnlineGame(session, snapshot -> publisher.publish(model, snapshot), messaging,
		        System::currentTimeMillis);
	}
}
