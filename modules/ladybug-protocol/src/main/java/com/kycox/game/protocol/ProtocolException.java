package com.kycox.game.protocol;

/** Un message qui ne respecte pas le protocole : illisible, incomplet ou inconnu. */
public class ProtocolException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public ProtocolException(String message) {
		super(message);
	}

	public ProtocolException(String message, Throwable cause) {
		super(message, cause);
	}
}
