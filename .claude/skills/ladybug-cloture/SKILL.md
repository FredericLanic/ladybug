---
name: ladybug-cloture
description: Clôture d'une session ou d'une étape Ladybug (journal, état, dashboard, pages, sauvegarde). Seulement quand Frédéric tape /ladybug-cloture.
disable-model-invocation: true
---

# Clôture Ladybug

Lancé par Frédéric avec `/ladybug-cloture` (éventuellement suivi de `complete`). Les chemins `references/…` sont ceux du skill `ladybug-modernisation`.

## Clôture légère (par défaut, fin de session)
1. Ajoutez 3 à 8 lignes au journal **sans le relire** :
   `cat >> .claude/skills/ladybug-modernisation/references/journal/AAAA-MM-JJ.md <<'EOF'` (titre `## JJ/MM/AAAA — sujet`, puis ce qui a été dit, décidé ou reporté).
   Ajoutez la ligne de titre au sommaire `references/journal/README.md` de la même façon.
2. Si une décision change : modifiez la ligne concernée de `references/decisions.md` ou le fichier d'étape de `references/plan/` (édition ciblée, pas de réécriture).
3. Ajoutez 3 à 5 lignes aux synthèses de `references/conversations/` si un choix, un échec ou une étape nouvelle est apparu.
4. Mettez à jour la ligne « État » du `SKILL.md` de `ladybug-modernisation` si l'étape a changé.

C'est tout. Pas de dashboard, pas de PDF, pas de sauvegarde.

## Clôture complète (`/ladybug-cloture complete`)
Faites d'abord la clôture légère, puis :

1. Mettez à jour le dashboard (voir « Dashboard » plus bas) : statuts, mesures, idées, plan en détail et nouvelle entrée de journal. Frédéric veut que **toutes les idées et tout le plan** y soient lisibles.
2. **Sauvegardez les sessions dans le dépôt privé** : lancez `sh .claude/skills/ladybug-modernisation/scripts/sauvegarde-sessions.sh` (ou `powershell -ExecutionPolicy Bypass -File .claude\skills\ladybug-modernisation\scripts\sauvegarde-sessions.ps1` sous Windows). Les sessions du poste partent dans `ladybug-memoire-privee` et la mémoire s'échange avec le dossier commun `memoire/` (copie, commit, push). Ce n'est fait **qu'à la clôture complète** (choix de Frédéric du 05/12/2026) : avant de changer de poste, lancer une clôture complète.
3. **Sauvegardez tout dans `~/Documents/Claude/ladybug`**, à la demande de Frédéric :
   - lancez `sh .claude/skills/ladybug-modernisation/scripts/sauvegarde.sh <dossier_export>` depuis la racine du dépôt, après l'export ci-dessous (copie du plan, du PDF, du skill, de la mémoire et des conversations en `.jsonl` et `.md`) ;
   - exportez les données du dashboard : lisez avec `db_list` les collections modifiées (`datasets` et `data/ladybug/*`), écrivez un JSON par document (`<collection>/<id>.json`) dans un dossier **vide du scratchpad**, puis passez ce dossier à `sauvegarde.sh` : il le fusionne dans `~/Documents/Claude/ladybug/dashboard/donnees` sans rien supprimer, et régénère le **dashboard local**, la carte Ladybug et la page d'accueil `~/Documents/Claude/accueil/index.html` (skill utilisateur `dashboard-local`) ;
   - si la page a changé, copiez aussi `files/index.html` dans `dashboard/page-index.html` ;
   - prérequis, Mac comme PC : `sh` (Git Bash sous Windows), Python (`python3`, ou `python` sous Windows) et le skill utilisateur `dashboard-local` dans `~/.claude/skills/` (copie dans `ladybug-memoire-privee/config/skills/`, voir `doc/demarrage-windows.md`). Sans ce skill, la sauvegarde se fait mais le dashboard local n'est pas régénéré.

4. **Mettez à jour TOUS les documents, sans en oublier un** (demande de Frédéric du 04/12/2026, après deux clôtures où des pages d'accueil étaient restées périmées). En fin d'étape, et à chaque PR fusionnée aussi (choix du 26/11/2026).

   **a) Fixez d'abord les chiffres de référence, une seule fois**, puis recopiez-les à l'identique partout : dernière PR fusionnée et dernier commit de `develop` (`git log -1`), nombre de tests (derniers `mvn verify` ou journal), classes et lignes (`metrics.py`), couverture des lignes (JaCoCo, `modules/ladybug-desktop/target/site/jacoco-aggregate`, rapport agrégé de tous les modules), score de mutation (dernier PIT : CI nocturne `mutation.yml`, ou demandez à Frédéric de le relancer s'il date de plus d'une semaine), étape en cours, date du jour. Un chiffre qui n'a pas été remesuré garde sa date de mesure dans la phrase.

   **b) Documents en ligne (claude.ai)**, par édition ciblée (`edit_version`, `db_write`, `update`) :
   | Document | Quoi mettre à jour |
   |---|---|
   | Dashboard « Ladybug Modernisation » `ADr4mENsksFo4L71nd2wj4` | tout ce que dit « Dashboard » plus bas : étapes, mesures (`health/*`, `packages/*`), dette, décisions, idées, outillage, journal, **plan en détail (comparer les dates des 20 sections avec `git log` du dossier `references/plan`)**, dernier commit (`health/commit`), description des datasets |
   | « Ladybug, côté technique » `AiFBLmTbByamMkNurVZHjM` (privée) | nombre de tests, paragraphe de pied de page (dernière PR, ce qui est fait et ce qui reste), nouvelles sections si un chantier a changé l'architecture |
   | « Visite guidée de Ladybug » `3XsfqT26gWbg27ofpPTKcS` (partagée) | date « état au », chiffres clés (classes, lignes, tests, mutation, couverture), « dernière PR fusionnée », encart des versions et liens (présentation aperOX…), sections « ce qui tient » et « chantiers » si l'étape a changé |
   | Page « Stratégie de tests autonomes » `GbPRU7HjX61p7AG1pgvzVf` | section « Bilan » : date du titre, chiffres du résumé, un paragraphe daté pour chaque nouveauté (page web depuis le 07/12, plus un document Docs : `edit_version` comme les autres pages) |
   | **Page d'accueil « Liens de Ladybug » `3txYYzKkZ2BaU8xbQVMqyZ`** (web, partagée) | paragraphe « Au JJ mois : … », chiffres (tests, couverture, mutation, systèmes de CI, dernière version), liens (nouveaux dossiers ou documents, comme `doc/aperox/`) |

   Ces pages vivent sur le compte perso de Frédéric depuis le 07/12/2026 (republiées depuis le compte pro) ; « partagée » ne vaut qu'après le repartage par Frédéric (Jeff, Halim).

   Pages qui ne sont pas des documents Docs : `edit_version` avec `shared_live` = valeur `read` donnée par `get_artifact`. Si un appel est refusé parce que des invités peuvent ouvrir la page, renvoyez le même appel. **Si une nouvelle page claude.ai apparaît (liste : `list_artifacts`), ajoutez-la à ce tableau.**

   **c) Copies et pages locales** (`~/Documents/Claude/`) :
   - `ladybug/pages/ladybug-technique.html`, `ladybug-jeff.html`, `ladybug-liens.html` : mêmes remplacements que les pages en ligne (une copie qui diffère de la page en ligne est une copie périmée) ;
   - **`ladybug/index.html`, l'accueil local** (texte « État au… », chiffres, cartes de liens, nouvelle carte pour tout nouveau document) ;
   - `accueil/` (carte et page « Mes projets ») : régénérées par `sauvegarde.sh`, mais **la carte lit les fichiers du dashboard local** : l'export doit donc contenir toutes les collections modifiées (étapes, journal, dette, décisions, idées, santé), pas seulement le journal ;
   - `ladybug/README.md` et `~/Documents/Claude/README.md` si le contenu des dossiers a changé.

   **d) Dépôt** : journal du jour, sommaire du journal, ligne « État » du `SKILL.md`, `decisions.md`, fichier d'étape du plan, `doc/backlog.txt` si une idée est née, **`CLAUDE.md` et le skill s'ils évoquent une règle qui a changé**. Le PDF du plan et la présentation aperOX (`doc/aperox/`) ne sont régénérés que sur demande de Frédéric. Tout cela passe par une branche et une PR, jamais un commit sur `develop`.

   **e) Rapport final à Frédéric** : un tableau « document → mis à jour (oui / non, pourquoi) » avec les chiffres de référence utilisés, et la liste de ce qui n'a pas pu être remesuré. Vérifiez par un `grep` que le nombre de tests et la dernière PR sont identiques dans toutes les copies locales avant de dire que c'est fini. Une PR fusionnée sans Claude (directement sur GitHub) ne déclenche rien : comparez en début de session le dernier commit de `develop` avec celui noté au dashboard (`data/ladybug/health/commit`).

Le PDF du plan (`references/plan-pdf.html` → `doc/plan-modernisation-ladybug.pdf`) n'est régénéré **que si Frédéric le demande** : il coûte cher (fichier HTML de 52 Ko à éditer).

Économie : pour chaque document, utilisez une édition ciblée (`edit_version`, `db_str_replace`, `db_write` en `update`) plutôt qu'une relecture et une republication complètes.

## Dashboard
Un dashboard privé sur claude.ai, demandé par Frédéric sur le modèle de celui de Halim : https://claude.ai/artifact/ADr4mENsksFo4L71nd2wj4 (modèle « Data »).

Il affiche, dans l'ordre :
- l'avancement des étapes ;
- **le plan en détail** (une section dépliable par titre « ## » de `references/plan/`) ;
- la santé du code (tuiles et graphique par package) ;
- la dette technique ;
- les décisions et questions ouvertes ;
- **les idées** (qui les a proposées, statut, où elles atterrissent dans le plan) ;
- l'outillage ;
- le journal.

Les noms (Jeff, Halim, OXiane) y figurent, à la demande de Frédéric.

**C'est Claude qui le tient à jour**, lors d'une clôture complète. Les données sont des documents de la base du dashboard. Écrivez-les avec `db_write` (en `update` avec `ifVersion` sur les documents existants, 50 opérations au plus par appel) :
- `data/ladybug/steps/sNN` : `status` vaut « À faire », « En discussion », « En cours » ou « Terminée », avec `updated` ;
- `data/ladybug/packages/<package>` et `data/ladybug/health/<key>` : relancez `python3 .claude/skills/ladybug-modernisation/scripts/metrics.py .` (Windows : `python`) et recopiez les valeurs. Mettez aussi à jour la date et le commit dans la `description` des datasets `packages` et `health` ;
- `data/ladybug/debt/Dnn` : `status` passe à « Résolu » ;
- `data/ladybug/decisions/Cnn|Qnn` : une question tranchée devient une décision ;
- `data/ladybug/tooling/<id>` et `data/ladybug/journal/jNN` (nouvelle entrée, `order` croissant) ;
- `data/ladybug/ideas/Inn` : **chaque nouvelle idée** (de Frédéric, d'un collègue ou de Claude), avec `title`, `author`, `status` (« À discuter », « Retenue », « Réalisée », « Écartée »), `step` et `text` ;
- `data/ladybug/plan/pNN` : **à chaque modification du plan**, lancez `python3 .claude/skills/ladybug-modernisation/scripts/plan_dashboard.py .claude/skills/ladybug-modernisation/references/plan <dossier>` (Windows : `python`) puis envoyez les fichiers produits par `db_write` (opérations `set`, 50 au plus par appel). Si le nombre de sections diminue, supprimez les documents en trop.

Une étape « bis » garde un `num` décimal pour le tri (7 bis → 7.5) et un `label` affiché (« 7 bis »).

Ne touchez au code de la page (`files/index.html`) que si Frédéric demande une modification de la mise en page.
