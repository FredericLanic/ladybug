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
import { afterEach, describe, expect, it, vi } from 'vitest';

import { SOUNDS } from '../protocol/messages';
import { createSoundPlayer, SOUND_URLS } from './sounds';

/** Une fausse sortie audio : chaque son démarré est noté. */
function fakeAudio() {
  const sources: { buffer: unknown; start: ReturnType<typeof vi.fn>; stop: ReturnType<typeof vi.fn>; onended?: () => void }[] = [];
  const volumes: { gain: { value: number } }[] = [];
  const context = {
    state: 'running',
    currentTime: 0,
    destination: {},
    resume: vi.fn().mockResolvedValue(undefined),
    // le « son décodé » garde l'adresse du fichier, pour le reconnaître
    decodeAudioData: vi.fn(async (data: unknown) => data),
    createBufferSource: () => {
      const source = { buffer: null as unknown, loop: false, connect: vi.fn(), start: vi.fn(), stop: vi.fn() };
      sources.push(source);
      return source;
    },
    createGain: () => {
      const volume = { gain: { value: 1 }, connect: vi.fn() };
      volumes.push(volume);
      return volume;
    },
  };
  const newContext = vi.fn(() => context as unknown as AudioContext);
  const load = vi.fn(async (url: string) => url as unknown as ArrayBuffer);
  const started = () => sources.map((source) => source.buffer);
  return { context, newContext, load, sources, volumes, started };
}

/** Laisse finir le chargement des sons. */
const loaded = () => new Promise((done) => setTimeout(done));

async function unlocked() {
  const audio = fakeAudio();
  const player = createSoundPlayer(audio.newContext, audio.load);
  player.unlock();
  await loaded();
  return { ...audio, player };
}

describe('sons de la partie', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('a un fichier pour chaque son du protocole', () => {
    SOUNDS.forEach((sound) => expect(SOUND_URLS[sound], sound).toMatch(/\.wav/));
  });

  it('reste muet tant que le joueur n’a rien cliqué', () => {
    const audio = fakeAudio();
    createSoundPlayer(audio.newContext, audio.load).play(['LADYBUG_CHOMP']);
    expect(audio.newContext).not.toHaveBeenCalled();
    expect(audio.sources).toHaveLength(0);
  });

  it('ne crée qu’une sortie audio et la réveille à chaque geste', async () => {
    const { player, newContext, context, load } = await unlocked();
    player.unlock();
    expect(newContext).toHaveBeenCalledOnce();
    expect(context.resume).toHaveBeenCalledTimes(2);
    expect(load).toHaveBeenCalledTimes(SOUNDS.length);
  });

  it('joue un son demandé, sans le relancer tant qu’il dure', async () => {
    const { player, started, sources } = await unlocked();
    player.play(['LADYBUG_CHOMP']);
    player.play(['LADYBUG_CHOMP']);
    expect(started()).toStrictEqual([SOUND_URLS.LADYBUG_CHOMP]);
    expect(sources[0].start).toHaveBeenCalledOnce();

    sources[0].onended?.();
    player.play(['LADYBUG_CHOMP']);
    expect(sources).toHaveLength(2);
  });

  it('joue un son demandé avant son chargement dès qu’il est prêt, au bon endroit', async () => {
    const audio = fakeAudio();
    const player = createSoundPlayer(audio.newContext, audio.load);
    // le clic qui autorise le son lance aussi la partie : la fanfare arrive avant d'être chargée
    player.unlock();
    player.play(['GAME_BEGIN_LEVEL']);
    expect(audio.sources).toHaveLength(0);

    audio.context.currentTime = 0.3;
    await loaded();

    expect(audio.started()).toStrictEqual([SOUND_URLS.GAME_BEGIN_LEVEL]);
    expect(audio.sources[0].start).toHaveBeenCalledWith(0, 0.3);
  });

  it('oublie un son en attente coupé, ou fini avant d’être chargé', async () => {
    const audio = fakeAudio();
    audio.context.decodeAudioData.mockImplementation(async (data: unknown) => Object.assign(new String(data), { duration: 1 }));
    const player = createSoundPlayer(audio.newContext, audio.load);
    player.unlock();
    player.play(['LADYBUG_CHOMP', 'JOYFUL_JUNGLE_1']);
    player.stop();
    player.play(['GAME_BEGIN_LEVEL']);
    audio.context.currentTime = 2;
    await loaded();

    expect(audio.sources).toHaveLength(0);
  });

  it('n’oublie pas un son relancé quand l’ancien se termine', async () => {
    const { player, sources } = await unlocked();
    player.play(['LADYBUG_CHOMP']);
    player.stop();
    player.play(['LADYBUG_CHOMP']);
    sources[0].onended?.();
    player.play(['LADYBUG_CHOMP']);
    expect(sources).toHaveLength(2);
  });

  it.each(['LADYBUG_IS_DYING', 'GAME_BEGIN_LEVEL', 'LADYBUG_INTERMISSION'] as const)('coupe les autres sons avec %s', async (music) => {
    const { player, sources } = await unlocked();
    player.play(['JOYFUL_JUNGLE_1']);
    player.play([music]);
    expect(sources[0].stop).toHaveBeenCalledOnce();
    expect(sources[1].stop).not.toHaveBeenCalled();
  });

  it('coupe une musique de niveau qui n’est plus demandée, pas les effets', async () => {
    const { player, sources } = await unlocked();
    player.play(['JOYFUL_JUNGLE_1', 'LADYBUG_CHOMP']);
    player.play(['JOYFUL_JUNGLE_2']);
    expect(sources[0].stop).toHaveBeenCalledOnce();
    expect(sources[1].stop).not.toHaveBeenCalled();
    expect(sources[2].stop).not.toHaveBeenCalled();
  });

  it('ne lance pas une musique de niveau sur un battement de mort ou de jingle', async () => {
    const { player, started } = await unlocked();
    player.play(['LADYBUG_IS_DYING', 'JOYFUL_JUNGLE_1']);
    expect(started()).toStrictEqual([SOUND_URLS.LADYBUG_IS_DYING]);
  });

  it('oublie une musique encore en chargement quand elle n’est plus demandée', async () => {
    const audio = fakeAudio();
    const player = createSoundPlayer(audio.newContext, audio.load);
    player.unlock();
    player.play(['JOYFUL_JUNGLE_1']);
    player.play([]);
    await loaded();

    expect(audio.sources).toHaveLength(0);
  });

  it('charge les effets avant les musiques, plus lourdes', async () => {
    const { load } = await unlocked();
    const urls = load.mock.calls.map(([url]) => url);
    expect(urls.indexOf(SOUND_URLS.GHOST_EATEN)).toBeLessThan(urls.indexOf(SOUND_URLS.JOYFUL_JUNGLE_1));
  });

  /** Des sons décodés qui durent dix secondes, sauf la deuxième vitesse, plus courte. */
  async function unlockedWithDurations() {
    const audio = fakeAudio();
    audio.context.decodeAudioData.mockImplementation(async (data: unknown) =>
      Object.assign(new String(data), { duration: data === SOUND_URLS.JOYFUL_JUNGLE_2 ? 8 : 10 }),
    );
    const player = createSoundPlayer(audio.newContext, audio.load);
    player.unlock();
    await loaded();
    return { ...audio, player };
  }

  it('joue la musique du niveau en boucle, et reprend au même endroit à la vitesse suivante', async () => {
    const { player, context, sources } = await unlockedWithDurations();
    player.play(['JOYFUL_JUNGLE_1']);
    player.play(['JOYFUL_JUNGLE_1']);
    expect(sources).toHaveLength(1);
    expect((sources[0] as unknown as { loop: boolean }).loop).toBe(true);

    context.currentTime = 12.5; // un tour et un quart
    player.play(['JOYFUL_JUNGLE_2']);

    expect(sources[0].stop).toHaveBeenCalledOnce();
    expect(sources[1].start).toHaveBeenCalledWith(0, 2);
  });

  it('reprend après une pause, mais un autre morceau commence au début', async () => {
    const { player, context, sources } = await unlockedWithDurations();
    player.play(['JOYFUL_JUNGLE_1']);
    context.currentTime = 5;
    player.play([]);
    player.play(['JOYFUL_JUNGLE_1']);
    expect(sources[1].start).toHaveBeenCalledWith(0, 5);

    player.play(['PURE_RACEWAY_1']);
    expect(sources[2].start).toHaveBeenCalledWith(0, 0);
  });

  it('baisse la musique pendant que les fantômes sont apeurés', async () => {
    const { player, volumes } = await unlocked();
    player.play(['JOYFUL_JUNGLE_1', 'GHOST_SCARED']);
    expect(volumes[0].gain.value).toBe(0.5);

    player.play(['JOYFUL_JUNGLE_1']);
    expect(volumes[0].gain.value).toBe(1);
  });

  it('se tait quand le son est coupé, puis reprend', async () => {
    const { player, sources } = await unlocked();
    player.play(['JOYFUL_JUNGLE_1']);
    player.setMuted(true);
    player.play(['LADYBUG_CHOMP']);
    expect(sources[0].stop).toHaveBeenCalledOnce();
    expect(sources).toHaveLength(1);

    player.setMuted(false);
    player.play(['LADYBUG_CHOMP']);
    expect(sources).toHaveLength(2);
  });

  it('n’empile rien pendant que la sortie est suspendue', async () => {
    const { player, context, sources } = await unlocked();
    context.state = 'suspended';
    player.play(['LADYBUG_CHOMP']);
    expect(sources).toHaveLength(0);
  });

  it('signale un fichier illisible et joue les autres', async () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
    const audio = fakeAudio();
    audio.load.mockImplementation(async (url: string) => {
      if (url === SOUND_URLS.LADYBUG_CHOMP) {
        throw new Error('absent');
      }
      return url as unknown as ArrayBuffer;
    });
    const player = createSoundPlayer(audio.newContext, audio.load);
    player.unlock();
    await loaded();
    player.play(['LADYBUG_CHOMP', 'GHOST_EATEN']);
    expect(audio.started()).toStrictEqual([SOUND_URLS.GHOST_EATEN]);
    expect(warn).toHaveBeenCalledOnce();
  });

  it('reste muet sans sortie audio, sans réessayer', () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
    const newContext = vi.fn(() => {
      throw new Error('pas de carte son');
    });
    const player = createSoundPlayer(newContext, fakeAudio().load);
    player.unlock();
    player.unlock();
    player.play(['LADYBUG_CHOMP']);
    expect(newContext).toHaveBeenCalledOnce();
    expect(warn).toHaveBeenCalledOnce();
  });

  it('signale un réveil refusé par le navigateur', async () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
    const audio = fakeAudio();
    audio.context.resume.mockRejectedValue(new Error('refusé'));
    createSoundPlayer(audio.newContext, audio.load).unlock();
    await loaded();
    expect(warn).toHaveBeenCalledOnce();
  });
});
