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
 * L'intro est écrite deux fois, en Java pour le bureau et ici : ce test lit le code du bureau et signale un tracé ou
 * une durée changés d'un seul côté.
 */
import { describe, expect, it } from 'vitest';

import letters from './letters.ts?raw';
import logo from './logo.ts?raw';
import run from './run.ts?raw';
import timeline from './timeline.ts?raw';
import trail from './trail.ts?raw';

const DESKTOP = import.meta.glob<string>('../../../ladybug-presentation/src/main/java/com/kycox/game/presentation/intro/*.java', {
  eager: true,
  query: '?raw',
  import: 'default',
});

function desktop(name: string): string {
  const found = Object.entries(DESKTOP).find(([path]) => path.endsWith(`/${name}.java`));
  expect(found, `${name}.java`).toBeDefined();
  return found![1];
}

/** Tous les tracés du fichier, dans l'ordre, sans leurs retours à la ligne. */
function outlines(source: string): string[] {
  const quoted = source.matchAll(/"""([^"]+)"""|"([^"]+)"|'([^'\n]+)'|`([^`]+)`/g);
  return Array.from(quoted, ([, ...texts]) => texts.find((text) => text !== undefined)!.replace(/\s+/g, ' ').trim()).filter((text) =>
    /^M[\d.]+ [\d.]+ [A-Z]/.test(text),
  );
}

/** Les durées et les mesures du fichier : « NOM = 12 » ou « NOM = AUTRE - 12 ». */
function constants(source: string): Record<string, string> {
  return Object.fromEntries(Array.from(source.matchAll(/\b([A-Z][A-Z_]+) = ([A-Z_\d][\w. -]*);/g), ([, name, value]) => [name, value]));
}

/** Les rendez-vous de Ladybug avec les lettres : où, quand, combien de temps, quelle hauteur de saut. */
function landings(source: string): string[] {
  return Array.from(source.matchAll(/(\w+)'?, ([\d.]+, \d+, \d+, \d+)\)/g), ([, letter, values]) => `${letter.toUpperCase()} ${values}`);
}

const colors = (source: string) => Array.from(source.matchAll(/(?:0x|#)([\dA-F]{6})/g), ([, color]) => color);

describe('intro du bureau et de la page', () => {
  it.each([
    ['LogoLetter', letters, 11],
    ['StudioOutlines', logo, 3],
    ['TrailPlan', trail, 5],
    ['LadybugRun', run, 2],
  ])('ont les mêmes tracés que %s', (name, source, count) => {
    expect(outlines(source)).toHaveLength(count);
    expect(outlines(source).toSorted()).toStrictEqual(outlines(desktop(name)).toSorted());
  });

  it('ont les mêmes durées et les mêmes mesures', () => {
    const page = constants(timeline + run + letters);

    expect(Object.keys(page).length).toBeGreaterThan(20);
    expect(constants(desktop('IntroTimeline') + desktop('LadybugRun') + desktop('LogoLetter'))).toStrictEqual(page);
  });

  it('font rebondir Ladybug aux mêmes endroits', () => {
    expect(landings(run)).toHaveLength(4);
    expect(landings(run)).toStrictEqual(landings(desktop('LadybugRun')));
  });

  it('ont les mêmes couleurs', () => {
    expect(colors(trail)).toHaveLength(6);
    expect(colors(trail)).toStrictEqual(colors(desktop('TrailPlan')));
    expect(colors(logo)).toStrictEqual(colors(desktop('StudioOutlines')));
  });
});
