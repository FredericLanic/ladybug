/** Point d'entrée de la page : le jeu s'affichera ici. */
const app = document.querySelector<HTMLElement>('#app');
if (app) {
  app.textContent = 'Ladybug';
}

// fait de ce fichier un module, que le test peut importer
export {};
