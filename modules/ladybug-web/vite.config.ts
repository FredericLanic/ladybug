import { defineConfig } from 'vitest/config';

export default defineConfig({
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
    // les images viennent du module ladybug-desktop, voisin de celui-ci
    fs: { allow: ['.', '../ladybug-desktop/src/main/resources/images', '../ladybug-protocol/src/test/resources'] },
    // « npm run dev » relaie le WebSocket vers le serveur : pour le navigateur tout vient
    // de la même adresse, le serveur n'a donc aucune autre origine à autoriser
    proxy: {
      '/game': { target: 'ws://localhost:8080', ws: true },
    },
  },
});
