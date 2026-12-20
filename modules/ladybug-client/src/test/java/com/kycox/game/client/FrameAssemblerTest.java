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
package com.kycox.game.client;

import static com.kycox.game.client.Messages.delta;
import static com.kycox.game.client.Messages.frame;
import static com.kycox.game.client.Messages.json;
import static com.kycox.game.client.Messages.layout;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.NoticeCode;
import com.kycox.game.protocol.ProtocolException;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.constant.sounds.Sounds;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

class FrameAssemblerTest {

	private final FrameAssembler assembler = new FrameAssembler();

	@Test
	void theCodecAloneCannotReadADifference() {
		assertThatThrownBy(() -> new MessageCodec().decodeFromServer(json(delta(900, null))))
		        .isInstanceOf(ProtocolException.class);
	}

	@Test
	void otherMessagesAndFullFramesPassThrough() {
		var notice = new ServerMessage.Notice(NoticeCode.GHOST_RETURNED);

		assertThat(assembler.assemble(json(notice))).contains(notice);
		assertThat(assembler.assemble(json(frame(100, List.of())))).contains(frame(100, List.of()));
	}

	@Test
	void aDifferenceCompletesTheLastFrameAndBecomesTheNextBase() {
		assembler.assemble(json(frame(100, List.of())));

		assertThat(assembler.assemble(json(delta(900, null)))).contains(frame(900, List.of()));
		assertThat(assembler.assemble(json(delta(null, null)))).contains(frame(900, List.of()));
	}

	@Test
	void soundsAreNotPlayedAgain() {
		assembler.assemble(json(frame(100, List.of(Sounds.GHOST_EATEN))));

		assertThat(assembler.assemble(json(delta(null, null)))).contains(frame(100, List.of()));
		assertThat(assembler.assemble(json(delta(null, List.of(Sounds.GHOST_EATEN)))))
		        .contains(frame(100, List.of(Sounds.GHOST_EATEN)));
	}

	@Test
	void aDifferenceWithoutBaseIsIgnored() {
		assertThat(assembler.assemble(json(delta(900, null)))).isEmpty();
	}

	@Test
	void aNewLayoutForgetsTheFrame() {
		assembler.assemble(json(frame(100, List.of())));

		assembler.assemble(json(layout()));

		assertThat(assembler.assemble(json(delta(900, null)))).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "pas du JSON", "null", "{\"type\":\"dance\"}", "{\"type\":\"frame\"}" })
	void anUnreadableMessageIsRefused(String text) {
		assertThatThrownBy(() -> assembler.assemble(text)).isInstanceOf(ProtocolException.class);
	}
}
