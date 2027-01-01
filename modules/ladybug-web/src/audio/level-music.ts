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
/**
 * La musique du niveau, en boucle. Les quatre vitesses d'un morceau ont les mêmes mesures : en passant
 * de l'une à l'autre, ou après une pause, la mélodie reprend là où elle s'était arrêtée.
 */
import type { Sound } from '../protocol/messages';

export interface LevelMusicPlayer {
  /** Lance la boucle si elle ne tourne pas déjà. */
  play(audio: AudioContext, music: Sound, buffer: AudioBuffer): void;
  /** Coupe la boucle si c'est elle qui tourne (ou n'importe laquelle, sans argument). */
  stop(music?: Sound): void;
}

interface Loop {
  music: Sound;
  source: AudioBufferSourceNode;
  audio: AudioContext;
  /** L'heure de la sortie audio à laquelle la boucle serait partie de son début. */
  origin: number;
  duration: number;
}

/** Seules les musiques de niveau finissent par un numéro, celui de leur vitesse. */
const TIER_NUMBER = /_\d$/;

export const isLevelMusic = (sound: Sound) => TIER_NUMBER.test(sound);

/** Le morceau d'une vitesse : son nom sans le numéro. */
const trackOf = (music: Sound) => music.replace(TIER_NUMBER, '');

export function createLevelMusicPlayer(): LevelMusicPlayer {
  let loop: Loop | null = null;
  // le dernier morceau arrêté, et la part de sa boucle déjà jouée
  let stopped = { track: '', fraction: 0 };

  const stop = (music?: Sound) => {
    if (loop === null || (music !== undefined && music !== loop.music)) {
      return;
    }
    const played = (loop.audio.currentTime - loop.origin) % loop.duration;
    stopped = { track: trackOf(loop.music), fraction: played / loop.duration };
    loop.source.stop();
    loop = null;
  };

  const start = (audio: AudioContext, music: Sound, buffer: AudioBuffer): Loop => {
    const offset = trackOf(music) === stopped.track ? stopped.fraction * buffer.duration : 0;
    const source = audio.createBufferSource();
    source.buffer = buffer;
    source.loop = true;
    source.connect(audio.destination);
    source.start(0, offset);
    return { music, source, audio, origin: audio.currentTime - offset, duration: buffer.duration };
  };

  return {
    play(audio, music, buffer) {
      if (loop?.music !== music) {
        stop();
        loop = start(audio, music, buffer);
      }
    },
    stop,
  };
}
