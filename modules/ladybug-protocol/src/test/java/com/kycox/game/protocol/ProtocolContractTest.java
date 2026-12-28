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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kycox.game.snapshot.OpeningStep;
import com.kycox.game.body.ghost.Ghost.MoveStyle;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.snapshot.MessageType;

/**
 * Le contrat avec le navigateur : la forme JSON de chaque message et les valeurs des
 * énumérations, comparées au fichier de référence de la version en cours. La
 * comparaison porte sur l'arbre JSON : ni les retours à la ligne ni l'ordre des
 * champs ne comptent.
 */
class ProtocolContractTest {

	private static final String REFERENCE = "/protocol/contract-v" + Protocol.VERSION + ".json";
	private static final Path ACTUAL = Path.of("target", "protocol-contract-actual.json");

	private final ObjectMapper mapper = new ObjectMapper();
	private final MessageCodec codec = new MessageCodec();

	@Test
	void theMessagesHaveTheShapeOfTheReference() throws IOException {
		var actual = contract();
		Files.createDirectories(ACTUAL.getParent());
		Files.writeString(ACTUAL, mapper.writerWithDefaultPrettyPrinter().writeValueAsString(actual),
		        StandardCharsets.UTF_8);

		try (var reference = getClass().getResourceAsStream(REFERENCE)) {
			assertThat(reference).as("fichier de référence %s", REFERENCE).isNotNull();
			assertThat((JsonNode) actual).as("""
			        Le protocole a changé : augmentez Protocol.VERSION, puis copiez %s \
			        dans src/test/resources%s""", ACTUAL, REFERENCE).isEqualTo(mapper.readTree(reference));
		}
	}

	/** Un exemple de chaque message, tous champs remplis, et les valeurs des énumérations. */
	private ObjectNode contract() throws IOException {
		var contract = mapper.createObjectNode();
		var client = contract.putArray("client");
		for (var message : SampleMessages.client().toList()) {
			client.add(mapper.readTree(codec.encode(message)));
		}
		var server = contract.putArray("server");
		for (var message : SampleMessages.server().toList()) {
			server.add(mapper.readTree(codec.encode(message)));
		}
		var enums = contract.putObject("enums");
		Stream.<Class<? extends Enum<?>>>of(MoveDirection.class, NoticeCode.class, GameStatus.class, LadybugStatus.class,
		        GhostStatus.class, GhostColor.class, LadybugColor.class, MoveStyle.class, LevelRendering.class, MessageType.class,
		        Sounds.class, OpeningStep.class).forEach(type -> {
			        var values = enums.putArray(type.getSimpleName());
			        Arrays.stream(type.getEnumConstants()).forEach(value -> values.add(value.name()));
		        });
		return contract;
	}
}
