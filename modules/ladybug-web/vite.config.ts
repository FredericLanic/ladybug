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
import { readFileSync } from 'node:fs';
import { defineConfig } from 'vitest/config';

/** La version du jeu, celle du pom.xml : la page la montre dans les Crédits. */
const version = /<parent>[\s\S]*?<version>([^<]+)<\/version>/.exec(readFileSync('pom.xml', 'utf8'))![1];

export default defineConfig({
  define: { __VERSION__: JSON.stringify(version) },
  test: {
    coverage: {
      include: ['src/**/*.ts'],
      exclude: ['src/**/*.test.ts'],
      reportsDirectory: 'target/coverage',
      reporter: ['text', 'lcov'],
      // la règle du projet : 80 % au moins, fichier par fichier
      thresholds: { perFile: true, lines: 80, functions: 80, branches: 80, statements: 80 },
    },
  },
  build: {
    // dans le jar, sous static/ : le serveur sert ce dossier sans réglage
    outDir: 'target/classes/static',
    emptyOutDir: true,
    // les images restent des fichiers à part : le serveur pourra les réserver aux comptes (W8)
    assetsInlineLimit: 0,
  },
  server: {
    // les images et les sons viennent du module ladybug-core, voisin de celui-ci
    fs: { allow: ['.', '../ladybug-core/src/main/resources/images', '../ladybug-core/src/main/resources/sound', '../ladybug-protocol/src/test/resources'] },
    // « npm run dev » relaie le WebSocket vers le serveur : pour le navigateur tout vient
    // de la même adresse, le serveur n'a donc aucune autre origine à autoriser
    proxy: {
      '/game': { target: 'ws://localhost:8080', ws: true },
    },
  },
});
