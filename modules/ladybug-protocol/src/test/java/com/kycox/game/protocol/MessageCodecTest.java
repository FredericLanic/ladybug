package com.kycox.game.protocol;

import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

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
