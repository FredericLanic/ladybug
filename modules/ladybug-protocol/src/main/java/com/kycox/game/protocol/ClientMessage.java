package com.kycox.game.protocol;

import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Les messages du navigateur vers le serveur : des demandes, jamais d'état de jeu.
 * La propriété JSON {@code type} dit de quel message il s'agit.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({ @JsonSubTypes.Type(value = ClientMessage.Hello.class, name = "hello"),
        @JsonSubTypes.Type(value = ClientMessage.Move.class, name = "move"),
        @JsonSubTypes.Type(value = ClientMessage.ChooseCharacter.class, name = "chooseCharacter"),
        @JsonSubTypes.Type(value = ClientMessage.Ready.class, name = "ready"),
        @JsonSubTypes.Type(value = ClientMessage.Start.class, name = "start"),
        @JsonSubTypes.Type(value = ClientMessage.ExpectPlayers.class, name = "expectPlayers") })
public sealed interface ClientMessage {

	/** Premier message : la version du protocole que connaît la page. */
	record Hello(int protocolVersion) implements ClientMessage {
	}

	/** Une direction demandée pour son personnage. */
	record Move(MoveDirection direction) implements ClientMessage {
		public Move {
			Objects.requireNonNull(direction, "direction");
		}
	}

	/** Le personnage voulu dans le salon ; {@code null} : regarder sans jouer. */
	record ChooseCharacter(String character) implements ClientMessage {
	}

	/** Prêt à jouer, ou plus prêt. */
	record Ready(boolean ready) implements ClientMessage {
	}

	/** Le nombre de joueurs attendus (accepté de l'organisateur seulement). */
	record ExpectPlayers(int count) implements ClientMessage {
	}

	/** Lancer la partie sans attendre (accepté de l'organisateur seulement). */
	record Start() implements ClientMessage {
	}
}
