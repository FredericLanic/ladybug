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

import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.kycox.game.body.ladybug.LadybugColor;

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
        @JsonSubTypes.Type(value = ClientMessage.ExpectPlayers.class, name = "expectPlayers"),
        @JsonSubTypes.Type(value = ClientMessage.SetLadybugCount.class, name = "ladybugCount"),
        @JsonSubTypes.Type(value = ClientMessage.ChooseColor.class, name = "chooseColor"),
        @JsonSubTypes.Type(value = ClientMessage.SetLadybugPilot.class, name = "ladybugPilot"),
        @JsonSubTypes.Type(value = ClientMessage.PlaySolo.class, name = "playSolo"),
        @JsonSubTypes.Type(value = ClientMessage.CreateSession.class, name = "createSession"),
        @JsonSubTypes.Type(value = ClientMessage.JoinSession.class, name = "joinSession"),
        @JsonSubTypes.Type(value = ClientMessage.Leave.class, name = "leave"),
        @JsonSubTypes.Type(value = ClientMessage.ChangeSettings.class, name = "settings") })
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

	/** Le nombre de Ladybug de la partie, de 1 à 4 (accepté de l'organisateur seulement). */
	record SetLadybugCount(int count) implements ClientMessage {
	}

	/**
	 * La couleur d'un Ladybug, désigné par son nom ; un autre Ladybug qui l'avait
	 * prend l'ancienne. Refusée en solo, où le Ladybug reste bleu.
	 */
	record ChooseColor(String character, LadybugColor color) implements ClientMessage {
		public ChooseColor {
			Objects.requireNonNull(character, "character");
			Objects.requireNonNull(color, "color");
		}
	}

	/**
	 * Qui pilote un Ladybug, désigné par son nom : l'ordinateur ({@code computer} vrai)
	 * ou un joueur (accepté de l'organisateur seulement, avant le départ).
	 */
	record SetLadybugPilot(String character, boolean computer) implements ClientMessage {
		public SetLadybugPilot {
			Objects.requireNonNull(character, "character");
		}
	}

	/** Lancer la partie sans attendre (accepté de l'organisateur seulement). */
	record Start() implements ClientMessage {
	}

	/** Une partie seul : Ladybug au joueur, les fantômes à l'ordinateur. */
	record PlaySolo(GameSettings settings) implements ClientMessage {
		public PlaySolo {
			Objects.requireNonNull(settings, "settings");
		}
	}

	/** Ouvrir une session à plusieurs, dont on devient l'organisateur. */
	record CreateSession(int expectedPlayers, GameSettings settings) implements ClientMessage {
		public CreateSession {
			Objects.requireNonNull(settings, "settings");
		}
	}

	/** Rejoindre la session désignée par son code. */
	record JoinSession(String code) implements ClientMessage {
		public JoinSession {
			Objects.requireNonNull(code, "code");
		}
	}

	/** Quitter sa partie ou sa session, sans couper la liaison. */
	record Leave() implements ClientMessage {
	}

	/** Changer les réglages avant le départ (accepté de l'organisateur seulement). */
	record ChangeSettings(GameSettings settings) implements ClientMessage {
		public ChangeSettings {
			Objects.requireNonNull(settings, "settings");
		}
	}
}
