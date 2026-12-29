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
import { describe, expect, it, vi } from 'vitest';

import { createPadNavigation, reachableControls, type PadControl } from './pad-navigation';

function control(values?: string[]) {
  const classes = new Set<string>();
  return {
    click: vi.fn(),
    focus: vi.fn(),
    dispatchEvent: vi.fn((event: Event) => event.type === 'change'),
    classList: { add: (name: string) => void classes.add(name), remove: (name: string) => void classes.delete(name) },
    isSelected: () => classes.has('pad-selected'),
    ...(values && { value: values[0], options: values.map((value) => ({ value })) }),
  };
}

const navigate = (controls: () => PadControl[], isFree = (_: PadControl, __: string) => true) => createPadNavigation(controls, isFree);

describe('sélection à la manette', () => {
  it('montre d’abord où elle est, sans rien actionner', () => {
    const [first, second] = [control(), control()];
    navigate(() => [first, second]).activate();

    expect(first.isSelected()).toBe(true);
    expect(first.focus).toHaveBeenCalledOnce();
    expect(first.click).not.toHaveBeenCalled();
  });

  it('descend, monte et fait le tour', () => {
    const [first, second] = [control(), control()];
    const navigation = navigate(() => [first, second]);
    navigation.go('DOWN');
    navigation.go('DOWN');
    expect([first.isSelected(), second.isSelected()]).toStrictEqual([false, true]);
    navigation.go('DOWN');
    expect(first.isSelected()).toBe(true);
    navigation.go('UP');
    expect(second.isSelected()).toBe(true);

    navigation.activate();
    expect(second.click).toHaveBeenCalledOnce();
  });

  it('change la valeur d’une liste et prévient la page', () => {
    const list = control(['1', '2', '3']);
    const navigation = navigate(() => [list]);
    navigation.go('RIGHT');
    navigation.go('RIGHT');
    expect(list.value).toBe('2');
    navigation.go('LEFT');
    navigation.go('LEFT');
    expect(list.value).toBe('3');
    navigation.activate();
    expect(list.value).toBe('1');
    expect(list.dispatchEvent).toHaveBeenCalledTimes(4);
    expect(list.click).not.toHaveBeenCalled();
  });

  it('saute les valeurs refusées, et ne prévient pas s’il n’y a pas de choix', () => {
    const list = control(['1', '2', '3']);
    const free = new Set(['3']);
    const navigation = navigate(() => [list], (_, value) => free.has(value));
    navigation.go('DOWN');
    navigation.go('RIGHT');
    expect(list.value).toBe('3');

    list.dispatchEvent.mockClear();
    navigation.go('RIGHT');
    expect(list.value).toBe('3');
    expect(list.dispatchEvent).not.toHaveBeenCalled();
  });

  it('laisse un bouton tranquille avec gauche et droite', () => {
    const button = control();
    const navigation = navigate(() => [button]);
    navigation.go('RIGHT');
    navigation.go('RIGHT');

    expect(button.click).not.toHaveBeenCalled();
    expect(button.dispatchEvent).not.toHaveBeenCalled();
  });

  it('reprend à la même place quand l’élément actionné a disparu', () => {
    const [first, ready, change] = [control(), control(), control()];
    let shown = [first, ready];
    const navigation = navigate(() => shown);
    navigation.go('DOWN');
    navigation.go('DOWN');

    shown = [first, change];
    navigation.activate();
    expect(ready.isSelected()).toBe(false);
    expect(change.isSelected()).toBe(true);
    expect(change.click).not.toHaveBeenCalled();

    shown = [first];
    navigation.go('DOWN');
    expect(first.isSelected()).toBe(true);
  });

  it('ne fait rien quand la page ne montre aucun bouton', () => {
    const navigation = navigate(() => []);

    expect(() => {
      navigation.go('DOWN');
      navigation.activate();
    }).not.toThrow();
  });

  it('ne retient que les éléments actifs et visibles', () => {
    const element = (disabled: boolean, hidden: boolean) => ({ disabled, closest: () => (hidden ? {} : null) });
    const visible = element(false, false);
    const root = { querySelectorAll: () => [element(true, false), visible, element(false, true)] };

    expect(reachableControls(root as unknown as ParentNode)).toStrictEqual([visible]);
  });
});
