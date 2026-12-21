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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

import com.kycox.game.protocol.ServerMessage;

/**
 * Le tampon de lecture (en anglais « playout buffer ») : il rend aux images du serveur leur
 * rythme régulier. Par Internet, elles n'arrivent pas toutes les 40 ms pile : une en retard,
 * puis deux collées. Le tampon en garde trois d'avance et les rend une par battement ; les
 * personnages avancent alors sans s'arrêter ni sauter, au prix de 80 ms de retard à l'écran.
 *
 * <p>Aucune horloge ici : l'heure, en millisecondes, est donnée par l'appelant. Les
 * labyrinthes passent par le tampon pour garder leur place parmi les images, mais ne
 * prennent pas de battement.</p>
 *
 * <p>Même règle que le tampon du client web (« playout.ts »).</p>
 */
public class FrameBuffer {

	/** Le nombre d'images attendues avant de commencer à les rendre (80 ms d'avance). */
	public static final int START_DEPTH = 3;

	/** Au-delà, la fenêtre a dormi ou le réseau a tout lâché d'un coup : on rattrape sans attendre. */
	public static final int MAX_DEPTH = 8;

	/** Le battement du serveur, en millisecondes. */
	public static final long BEAT_MILLIS = 40;

	/** Un battement un peu plus court quand le tampon déborde, un peu plus long quand il se vide. */
	private static final long SHORT_BEAT_MILLIS = 36;
	private static final long LONG_BEAT_MILLIS = 44;

	/** « Pas d'heure » : le tampon se remplit. Les heures données sont toujours positives. */
	private static final long NONE = -1;

	private final Consumer<ServerMessage> release;
	private final Deque<ServerMessage> queue = new ArrayDeque<>();
	/** L'heure prévue de la prochaine image. */
	private long nextAt = NONE;
	/** L'heure où la première image en attente est arrivée. */
	private long waitingSince = NONE;

	/**
	 * @param release ce que le tampon fait d'un message quand son heure est venue
	 */
	public FrameBuffer(Consumer<ServerMessage> release) {
		this.release = release;
	}

	/** @return vrai pour ce qui passe par le tampon : les labyrinthes et les images */
	public static boolean isPaced(ServerMessage message) {
		return message instanceof ServerMessage.Layout || message instanceof ServerMessage.Frame;
	}

	/** Un message arrive du serveur ; il peut être rendu tout de suite si son heure est venue. */
	public void push(ServerMessage message, long now) {
		if (!isPaced(message)) {
			throw new IllegalArgumentException("Not a layout nor a frame: " + message);
		}
		queue.add(message);
		if (waitingSince == NONE) {
			waitingSince = now;
		}
		if (frames() > MAX_DEPTH) {
			catchUp(now);
		}
		tick(now);
	}

	/** Le temps passe : rend les messages dont l'heure est venue. */
	public void tick(long now) {
		releaseLayouts();
		if (frames() == 0) {
			waitingSince = NONE;
			return;
		}
		if (nextAt == NONE && !readyToStart(now)) {
			return;
		}
		if (nextAt == NONE || now - nextAt > BEAT_MILLIS) {
			// une image en retard repart de maintenant : rattraper le passé ferait un saut
			nextAt = now;
		}
		while (frames() > 0 && now >= nextAt) {
			releaseFrame();
		}
	}

	/** Une autre partie commence : ce qui attendait de la précédente est jeté. */
	public void clear() {
		queue.clear();
		nextAt = NONE;
		waitingSince = NONE;
	}

	/** @return le nombre de messages en attente */
	public int pending() {
		return queue.size();
	}

	/** Trop de retard : tout part maintenant, sauf de quoi rester régulier. */
	private void catchUp(long now) {
		while (frames() > START_DEPTH) {
			releaseLayouts();
			release.accept(queue.poll());
		}
		releaseLayouts();
		nextAt = now;
	}

	/** Le tampon est plein à moitié, ou la première image attend depuis trop longtemps pour rester seule. */
	private boolean readyToStart(long now) {
		return frames() >= START_DEPTH || now - waitingSince >= START_DEPTH * BEAT_MILLIS;
	}

	/** Les labyrinthes en tête de file passent tout de suite : ils ne prennent pas de battement. */
	private void releaseLayouts() {
		while (queue.peek() instanceof ServerMessage.Layout) {
			release.accept(queue.poll());
		}
	}

	/** Rend l'image de tête, puis fixe l'heure de la suivante selon ce qui reste. */
	private void releaseFrame() {
		release.accept(queue.poll());
		releaseLayouts();
		nextAt += beatFor(frames());
	}

	private static long beatFor(int left) {
		if (left >= START_DEPTH) {
			return SHORT_BEAT_MILLIS;
		}
		return left == 0 ? LONG_BEAT_MILLIS : BEAT_MILLIS;
	}

	private int frames() {
		return (int) queue.stream().filter(ServerMessage.Frame.class::isInstance).count();
	}
}
