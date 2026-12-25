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
package com.kycox.game.engine.controller;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import com.kycox.game.input.InputSource;

/**
 * Quel appareil tient quelle place de la salle. La place a son propre identifiant, qui ne dit rien de l'appareil.
 */
final class DeviceSeats {
	private final Map<InputSource, String> seats = new EnumMap<>(InputSource.class);
	private int opened;

	/** La place de l'appareil, ouverte s'il n'en a pas encore. */
	String open(InputSource device) {
		return seats.computeIfAbsent(device, newcomer -> "seat-" + ++opened);
	}

	Optional<String> seatOf(InputSource device) {
		return Optional.ofNullable(seats.get(device));
	}

	/**
	 * L'appareil qui tient une place la donne à un autre. Si l'autre en tenait une, ils échangent.
	 *
	 * @param from un appareil qui tient une place
	 */
	void exchange(InputSource from, InputSource to) {
		var given = seats.remove(from);
		var taken = seats.put(to, given);
		if (taken != null) {
			seats.put(from, taken);
		}
	}

	/** @return la place libérée, s'il en avait une */
	Optional<String> close(InputSource device) {
		return Optional.ofNullable(seats.remove(device));
	}

	/** @param seat une place ouverte */
	InputSource deviceOf(String seat) {
		return seats.entrySet().stream().filter(entry -> entry.getValue().equals(seat)).map(Map.Entry::getKey)
		        .findFirst().orElseThrow();
	}
}
