package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;

/** Le labyrinthe n'est envoyé que quand il change, l'état à chaque battement (étape W2b). */
class GameBroadcasterTest {
	private final MessageFactory factory = mock(MessageFactory.class);
	private final List<ServerMessage> sent = new ArrayList<>();
	private final GameBroadcaster broadcaster = new GameBroadcaster(factory, List.of(sent::add));
	private final ServerMessage.Layout layout = mock(ServerMessage.Layout.class);
	private final ServerMessage.Frame frame = mock(ServerMessage.Frame.class);

	@Test
	void underTheLampEachPointOfViewGetsItsOwnFrame() {
		var sink = mock(MessageSink.class);
		var veiled = new GameBroadcaster(factory, List.of(sink));
		var event = beatWithLayout(0);
		when(factory.isVeiled(event.getSnapshot())).thenReturn(true);
		when(factory.frame(event.getSnapshot(), "Blinky")).thenReturn(frame);
		ArgumentCaptor<Function<String, ServerMessage>> views = ArgumentCaptor.captor();

		veiled.onBeat(event);

		verify(sink).send(layout);
		verify(sink).sendToEach(views.capture());
		assertThat(views.getValue().apply("Blinky")).isSameAs(frame);
	}

	private EventGameModel beatWithLayout(int version) {
		var snapshot = mock(GameSnapshot.class);
		var maze = new MazeSnapshot(version, 0, 0, List.of());
		when(snapshot.maze()).thenReturn(maze);
		when(factory.layout(snapshot)).thenReturn(layout);
		when(factory.frame(snapshot)).thenReturn(frame);
		return new EventGameModel(this, snapshot);
	}

	@Test
	void theLayoutIsSentOnlyWhenItsVersionChanges() {
		broadcaster.onBeat(beatWithLayout(0));
		broadcaster.onBeat(beatWithLayout(0));
		broadcaster.onBeat(beatWithLayout(1));

		assertThat(sent).containsExactly(layout, frame, frame, layout, frame);
	}
}
