package com.kycox.game.snapshot;

import lombok.Getter;

@Getter
public enum MessageType {
	POINT(" pt"), STRING("");

	private String endMessage;

	MessageType(String endMessage) {
		this.endMessage = endMessage;
	}
}
