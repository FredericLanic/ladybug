import { defineConfig } from 'vite';

export default defineConfig({
  build: {
    // dans le jar, sous static/ : le serveur sert ce dossier sans réglage
    outDir: 'target/classes/static',
    emptyOutDir: true,
  },
  server: {
    // « npm run dev » relaie le WebSocket vers le serveur : pour le navigateur tout vient
    // de la même adresse, le serveur n'a donc aucune autre origine à autoriser
    proxy: {
      '/game': { target: 'ws://localhost:8080', ws: true },
    },
  },
});
