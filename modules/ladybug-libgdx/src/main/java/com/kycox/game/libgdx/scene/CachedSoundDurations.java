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
package com.kycox.game.libgdx.scene;

import java.util.EnumMap;
import java.util.Map;

import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.sound.SoundDurations;

/** Ne lit la durée de chaque son qu'une fois : les sirènes la demandent sans cesse. */
final class CachedSoundDurations implements SoundDurations {
	private final SoundDurations source;
	private final Map<Sounds, Long> durations = new EnumMap<>(Sounds.class);

	CachedSoundDurations(SoundDurations source) {
		this.source = source;
	}

	@Override
	public long of(Sounds sound) {
		return durations.computeIfAbsent(sound, source::of);
	}
}
