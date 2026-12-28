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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kycox.game.constant.sounds.Sounds;

class MessageCodecTest {

	private final MessageCodec codec = new MessageCodec();

	static Stream<ClientMessage> clientMessages() {
		return SampleMessages.client();
	}

	static Stream<ServerMessage> serverMessages() {
		return SampleMessages.server();
	}

	@ParameterizedTest
	@MethodSource("clientMessages")
	void aClientMessageComesBackUnchanged(ClientMessage message) {
		assertThat(codec.decodeFromClient(codec.encode(message))).isEqualTo(message);
	}

	@ParameterizedTest
	@MethodSource("serverMessages")
	void aServerMessageComesBackUnchanged(ServerMessage message) {
		assertThat(codec.decodeFromServer(codec.encode(message))).isEqualTo(message);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", "null", "pas du JSON", "{}", "{\"type\":\"dance\"}", "{\"type\":\"ready\"}",
	        "{\"type\":\"ready\",\"ready\":null}", "{\"type\":\"move\",\"direction\":null}",
	        "{\"type\":\"move\",\"direction\":\"NORTH\"}", "{\"type\":\"move\",\"direction\":1}",
	        "{\"type\":\"start\",\"cheat\":true}", "{\"type\":\"start\"} {}", "{\"type\":\"welcome\"}" })
	void aBadClientMessageIsRefused(String json) {
		assertThatThrownBy(() -> codec.decodeFromClient(json)).isInstanceOf(ProtocolException.class);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "null", "{\"type\":\"lobby\",\"players\":null,\"characters\":[],\"canStart\":true}",
	        "{\"type\":\"lobby\",\"players\":[null],\"characters\":[],\"canStart\":true}" })
	void aBadServerMessageIsRefused(String json) {
		assertThatThrownBy(() -> codec.decodeFromServer(json)).isInstanceOf(ProtocolException.class);
	}

	@Test
	void aDeltaWritesOnlyTheFieldsThatChanged() throws Exception {
		var delta = new ServerMessage.FrameDelta(2, null, null, 600, null, null, null, null, null, null, null, null,
		        null, null, null, null, List.of(), null);

		var json = new ObjectMapper().readTree(codec.encode(delta));

		assertThat(json.fieldNames()).toIterable().containsExactlyInAnyOrder("type", "layoutVersion", "score",
		        "sounds");
		assertThat(json.get("type").asText()).isEqualTo("frameDelta");
		assertThat(json.get("score").asInt()).isEqualTo(600);
		assertThat(json.get("sounds").isArray()).isTrue();
	}

	@Test
	void aDeltaCopiesItsListsAndKeepsAbsentOnesNull() {
		var sounds = new ArrayList<>(List.of(Sounds.GHOST_EATEN));
		var delta = new ServerMessage.FrameDelta(2, null, null, null, null, null, null, null, null, null, null, null,
		        null, null, null, null, sounds, null);
		sounds.clear();

		assertThat(delta.sounds()).hasSize(1);
		assertThat(delta.ghosts()).isNull();
	}

	@Test
	void aMessageThatCannotBeWrittenIsReported() throws Exception {
		var mapper = mock(ObjectMapper.class);
		when(mapper.writeValueAsString(any())).thenThrow(JsonMappingException.from((JsonGenerator) null, "boum"));

		assertThatThrownBy(() -> new MessageCodec(mapper).encode(new ClientMessage.Start()))
		        .isInstanceOf(ProtocolException.class).hasMessageContaining("Start")
		        .hasCauseInstanceOf(JsonMappingException.class);
	}

	@Test
	void theNewRequestsRefuseMissingOrImpossibleValues() {
		var refused = List.of("{\"type\":\"playSolo\",\"settings\":null}",
		        "{\"type\":\"createSession\",\"expectedPlayers\":2,\"settings\":null}",
		        "{\"type\":\"settings\",\"settings\":null}", "{\"type\":\"joinSession\",\"code\":null}",
		        "{\"type\":\"playSolo\",\"settings\":{\"litLamp\":true,\"startLevel\":0}}");

		assertThat(refused).allSatisfy(json -> assertThatThrownBy(() -> new MessageCodec().decodeFromClient(json))
		        .isInstanceOf(ProtocolException.class));
		assertThatThrownBy(() -> new ServerMessage.SessionCreated(null)).isInstanceOf(NullPointerException.class);
	}
}
