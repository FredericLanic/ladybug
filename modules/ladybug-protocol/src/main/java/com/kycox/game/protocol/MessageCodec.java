package com.kycox.game.protocol;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

/**
 * Écrit et lit les messages en JSON. La lecture est stricte : un message incomplet,
 * inconnu ou suivi d'autre chose est refusé avec une {@link ProtocolException}.
 */
public class MessageCodec {

	private final ObjectMapper mapper;

	public MessageCodec() {
		this(JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES,
		        DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES, DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS,
		        DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build());
	}

	MessageCodec(ObjectMapper mapper) {
		this.mapper = mapper;
	}

	public String encode(ClientMessage message) {
		return write(message);
	}

	public String encode(ServerMessage message) {
		return write(message);
	}

	/** Un message reçu d'un navigateur, côté serveur. */
	public ClientMessage decodeFromClient(String json) {
		return read(json, ClientMessage.class);
	}

	/** Un message reçu du serveur, côté client. */
	public ServerMessage decodeFromServer(String json) {
		return read(json, ServerMessage.class);
	}

	private String write(Object message) {
		try {
			return mapper.writeValueAsString(message);
		} catch (JsonProcessingException e) {
			throw new ProtocolException("Message impossible à écrire : " + message.getClass().getSimpleName(), e);
		}
	}

	private <T> T read(String json, Class<T> type) {
		if (json == null) {
			throw new ProtocolException("Message absent");
		}
		T message;
		try {
			message = mapper.readValue(json, type);
		} catch (JsonProcessingException e) {
			throw new ProtocolException("Message illisible", e);
		}
		if (message == null) {
			throw new ProtocolException("Message vide");
		}
		return message;
	}
}
