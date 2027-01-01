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
/** Les sons de la partie, joués avec Web Audio d'après chaque image du serveur. */
import type { Sound } from '../protocol/messages';
import { createLevelMusicPlayer } from './level-music';

/** Ce que la page demande au lecteur de sons. */
export interface Speaker {
  /** Joue les sons demandés par une image. */
  play(sounds: Sound[]): void;
  /** Coupe tout ce qui joue. */
  stop(): void;
}

export interface SoundPlayer extends Speaker {
  /** À appeler sur un geste du joueur : avant cela, le navigateur interdit le son. */
  unlock(): void;
  setMuted(muted: boolean): void;
}

/** Le nom du fichier {@code .wav} de chaque son, comme dans l'énumération Java {@code Sounds}. */
export const SOUND_FILES: Record<Sound, string> = {
  COMMON_TELEPORT: 'common_teleport',
  GAME_BEGIN_LEVEL: 'game_begin_level',
  JOYFUL_JUNGLE_1: 'joyful_jungle_1',
  JOYFUL_JUNGLE_2: 'joyful_jungle_2',
  JOYFUL_JUNGLE_3: 'joyful_jungle_3',
  JOYFUL_JUNGLE_4: 'joyful_jungle_4',
  SKY_BLUE_STREET_1: 'sky_blue_street_1',
  SKY_BLUE_STREET_2: 'sky_blue_street_2',
  SKY_BLUE_STREET_3: 'sky_blue_street_3',
  SKY_BLUE_STREET_4: 'sky_blue_street_4',
  PURE_RACEWAY_1: 'pure_raceway_1',
  PURE_RACEWAY_2: 'pure_raceway_2',
  PURE_RACEWAY_3: 'pure_raceway_3',
  PURE_RACEWAY_4: 'pure_raceway_4',
  GHOST_EATEN: 'ghost_eaten',
  GHOST_REGENERATE: 'ghost_regenerate',
  GHOST_SCARED: 'ghost_scared',
  GHOST_SURVIVOR: 'ghost_survivor',
  LADYBUG_CHOMP: 'ladybug_chomp',
  LADYBUG_EAT_FRUIT: 'ladybug_eatfruit',
  LADYBUG_EAT_GHOST: 'ladybug_eatghost',
  LADYBUG_EXTRA_PAC: 'ladybug_extralife',
  LADYBUG_INTERMISSION: 'ladybug_intermission',
  LADYBUG_IS_DYING: 'ladybug_death',
  MENU_MUSIC: 'menu_music',
};

/** Les musiques de niveau, toutes vitesses, comme l'énumération Java {@code LevelMusic}. */
const LEVEL_MUSICS = (Object.keys(SOUND_FILES) as Sound[]).filter((sound) =>
  /^(JOYFUL_JUNGLE|SKY_BLUE_STREET|PURE_RACEWAY)_/.test(sound),
);

const isLevelMusic = (sound: Sound) => LEVEL_MUSICS.includes(sound);

/** Sur un battement de mort ou de jingle, aucune musique de niveau ne part. */
const SILENCING: Sound[] = ['LADYBUG_IS_DYING', 'GAME_BEGIN_LEVEL', 'LADYBUG_INTERMISSION'];

// les .wav viennent du module ladybug-core, comme les images
const FILES = import.meta.glob<string>('../../../ladybug-core/src/main/resources/sound/wav/*.wav', {
  eager: true,
  query: '?url',
  import: 'default',
});

const URLS = Object.fromEntries(
  Object.entries(FILES).map(([path, url]) => [path.slice(path.lastIndexOf('/') + 1, -'.wav'.length), url]),
);

/** L'adresse de chaque son, une fois la page construite. */
export const SOUND_URLS = Object.fromEntries(
  Object.entries(SOUND_FILES).map(([sound, file]) => [sound, URLS[file]]),
) as Record<Sound, string>;

/**
 * Le lecteur : les mêmes règles qu'au bureau. Un son déjà en cours n'est pas relancé, la mort de
 * Ladybug coupe tout, les musiques de début et de fin de niveau coupent les autres sons, et une musique
 * de niveau qui n'est plus demandée se tait.
 *
 * @param newContext crée la sortie audio, au premier geste du joueur seulement
 * @param load lit un fichier son
 */
export function createSoundPlayer(
  newContext: () => AudioContext,
  load: (url: string) => Promise<ArrayBuffer>,
): SoundPlayer {
  let context: AudioContext | null = null;
  // sans sortie audio, inutile de réessayer à chaque clic : le jeu reste muet
  let unavailable = false;
  let muted = false;
  const buffers = new Map<Sound, AudioBuffer>();
  const playing = new Map<Sound, AudioBufferSourceNode>();
  // demandé avant la fin de son chargement : l'heure de la demande, pour partir au bon endroit
  const waiting = new Map<Sound, number>();
  const levelMusic = createLevelMusicPlayer();

  const preload = async (audio: AudioContext, sound: Sound) => {
    try {
      buffers.set(sound, await audio.decodeAudioData(await load(SOUND_URLS[sound])));
    } catch (error) {
      console.warn(`Son ${sound} indisponible`, error);
    }
    const askedAt = waiting.get(sound);
    waiting.delete(sound);
    if (askedAt !== undefined && buffers.has(sound) && !muted && audio.state === 'running') {
      // le premier clic lance aussi la partie : la fanfare est demandée avant d'être chargée
      start(audio, sound, audio.currentTime - askedAt);
    }
  };

  const stop = (sound: Sound) => {
    playing.get(sound)?.stop();
    playing.delete(sound);
    waiting.delete(sound);
  };

  /** Les musiques, lourdes, se chargent après les effets : le jeu a ses petits sons plus vite. */
  const preloadAll = async (audio: AudioContext) => {
    const sounds = Object.keys(SOUND_URLS) as Sound[];
    await Promise.all(sounds.filter((sound) => !isLevelMusic(sound)).map((sound) => preload(audio, sound)));
    await Promise.all(sounds.filter(isLevelMusic).map((sound) => preload(audio, sound)));
  };

  /** Une musique pas encore chargée est ignorée : l'image suivante la redemande. */
  const playLevelMusic = (audio: AudioContext, music: Sound, ducked: boolean) => {
    const buffer = buffers.get(music);
    if (buffer !== undefined) {
      levelMusic.play(audio, music, buffer, ducked);
    }
  };

  const stopAllExcept = (kept?: Sound) => {
    levelMusic.stop();
    [...playing.keys()].filter((sound) => sound !== kept).forEach(stop);
    [...waiting.keys()].filter((sound) => sound !== kept).forEach((sound) => waiting.delete(sound));
  };

  /** @param offset les secondes déjà écoulées depuis la demande, sautées au départ */
  const start = (audio: AudioContext, sound: Sound, offset = 0) => {
    const buffer = buffers.get(sound);
    if (buffer === undefined) {
      if (!waiting.has(sound)) {
        waiting.set(sound, audio.currentTime);
      }
      return;
    }
    // un son déjà fini pendant son chargement ne part plus
    if (playing.has(sound) || offset >= buffer.duration) {
      return;
    }
    const source = audio.createBufferSource();
    source.buffer = buffer;
    source.connect(audio.destination);
    source.onended = () => {
      // un son coupé puis relancé ne doit pas être oublié par la fin de l'ancien
      if (playing.get(sound) === source) {
        playing.delete(sound);
      }
    };
    playing.set(sound, source);
    source.start(0, offset);
  };

  return {
    unlock() {
      if (context === null && !unavailable) {
        try {
          const audio = newContext();
          context = audio;
          void preloadAll(audio);
        } catch (error) {
          unavailable = true;
          console.warn('Pas de sortie audio : le jeu reste muet', error);
        }
      }
      // le navigateur peut suspendre la sortie : chaque geste la réveille
      context?.resume().catch((error: unknown) => console.warn('Son bloqué par le navigateur', error));
    },

    setMuted(value) {
      muted = value;
      if (muted) {
        stopAllExcept();
      }
    },

    play(sounds) {
      const audio = context;
      // suspendue, la sortie empilerait les sons pour les jouer tous à son réveil
      if (audio === null || muted || audio.state !== 'running') {
        return;
      }
      if (sounds.includes('LADYBUG_IS_DYING')) {
        stopAllExcept();
      }
      if (sounds.includes('GAME_BEGIN_LEVEL')) {
        stopAllExcept('GAME_BEGIN_LEVEL');
      }
      if (sounds.includes('LADYBUG_INTERMISSION')) {
        stopAllExcept('LADYBUG_INTERMISSION');
      }
      LEVEL_MUSICS.filter((music) => !sounds.includes(music)).forEach((music) => levelMusic.stop(music));
      const musicSilenced = sounds.some((sound) => SILENCING.includes(sound));
      // le son des fantômes apeurés est très discret : la musique lui laisse la place
      const ducked = sounds.includes('GHOST_SCARED');
      sounds.forEach((sound) => {
        if (!isLevelMusic(sound)) {
          start(audio, sound);
        } else if (!musicSilenced) {
          playLevelMusic(audio, sound, ducked);
        }
      });
    },

    stop: () => stopAllExcept(),
  };
}
