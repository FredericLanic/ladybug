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
package com.kycox.game.protocol;

import java.util.List;
import java.util.stream.Stream;

import com.kycox.game.body.ghost.Ghost.MoveStyle;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.MessageType;
import com.kycox.game.snapshot.ScoreMessageSnapshot;
import com.kycox.game.tools.Position;

/** Un exemple de chaque message, pour les tests du protocole. */
final class SampleMessages {

	private SampleMessages() {
	}

	static Stream<ClientMessage> client() {
		return Stream.of(new ClientMessage.Hello(Protocol.VERSION), new ClientMessage.Move(MoveDirection.LEFT),
		        new ClientMessage.ChooseCharacter("Cox"), new ClientMessage.ChooseCharacter(null),
		        new ClientMessage.Ready(true), new ClientMessage.Start(),
		        new ClientMessage.ExpectPlayers(3), new ClientMessage.SetLadybugCount(2),
		        new ClientMessage.PlaySolo(new GameSettings(true, 2)),
		        new ClientMessage.CreateSession(3, new GameSettings(false, 1)), new ClientMessage.JoinSession("K7F2"),
		        new ClientMessage.Leave(), new ClientMessage.ChangeSettings(new GameSettings(true, 5)));
	}

	static Stream<ServerMessage> server() {
		return Stream.of(new ServerMessage.Welcome(Protocol.VERSION, "Alex"),
		        new ServerMessage.SessionCreated("K7F2"), new ServerMessage.Notice(NoticeCode.GHOST_TAKEN_OVER),
		        new ServerMessage.Rejected(RejectionReason.OUTDATED_PAGE), lobby(), layout(), frame(null),
		        frame(new Position(3, 4)), fullDelta());
	}

	/** Une image en différence dont tous les champs sont présents. */
	static ServerMessage.FrameDelta fullDelta() {
		var f = frame(null);
		return new ServerMessage.FrameDelta(f.layoutVersion(), f.status(), f.numLevel(), f.score(), f.nbrPlayers(),
		        f.ladybugs(), f.team(), f.ghostLives(), f.ghosts(), f.litLampMode(), f.lamps(), f.contents(),
		        f.doors(), f.revealedCells(), f.revealedWalls(), f.scoreMessages(), f.sounds(), f.opening());
	}

	private static ServerMessage.LobbyState lobby() {
		return new ServerMessage.LobbyState(List.of(new ServerMessage.Player("Alex", "Cox", true, true),
		        new ServerMessage.Player("Sam", null, false, false)), List.of("Cox", "Krok"), true, 3, 4, 2,
		        List.of(new ServerMessage.LadybugSeat("Ladybug", LadybugColor.RED),
		                new ServerMessage.LadybugSeat("Paprika", LadybugColor.BLUE)));
	}

	private static ServerMessage.Layout layout() {
		return new ServerMessage.Layout(2, 1, 1, LevelRendering.LINES_RENDERING,
		        List.of(new ServerMessage.CellShape(true, false, true, false, false, true, false)),
		        List.of(new Position(0, 0)));
	}

	private static ServerMessage.Frame frame(Position target) {
		var here = new Position(1, 2);
		var ladybug = new LadybugSnapshot("Cox", LadybugColor.RED, here, here, new Position(1, 0), LadybugStatus.values()[0], 3, false,
		        1, true, false, 120L, false);
		var ghost = new GhostSnapshot("Krok", GhostColor.values()[0], here, here, new Position(0, 1),
		        GhostStatus.values()[0], true, 1, false, false, false, 2, MoveStyle.values()[0], 5, target);
		var cell = new CellSnapshot(here, true, false, false, true, false, true, false, false, false, 0);
		var member = new ServerMessage.TeamMember("Cox", LadybugColor.RED, LadybugStatus.values()[0], 3, false, true);
		return new ServerMessage.Frame(2, GameStatus.IN_GAME, 1, 500, 2, List.of(ladybug), List.of(member),
		        List.of(new ServerMessage.GhostLives("Krok", ghost.color(), 3)), List.of(ghost), false,
		        List.of(here),
		        List.of(new ServerMessage.CellContent(here, true, false, 0)), List.of(new DoorSnapshot(here, 0.5, true)),
		        List.of(cell), List.of(new ServerMessage.RevealedWall(here, false, true, false, true, true)),
		        List.of(new ScoreMessageSnapshot(here, "200", MessageType.POINT, 0.25)),
		        List.of(Sounds.GHOST_EATEN));
	}
}
