### Builder : construire un objet en nommant chaque réglage

**🟢 L'idée en une image (junior)**
Commander un sandwich en disant « 1, 0, 2, 0, 1 » oblige le vendeur à savoir que le troisième chiffre est le fromage. On dit plutôt « pain complet, double fromage », et pour tout le reste, c'est la recette de la maison. Le Builder fait pareil : on ne nomme que ce qui change.

**🔵 Dans Ladybug (confirmé)**
- *Le problème* : `GeneratorSettings` (le réglage du générateur de niveaux, `LevelGenerator`) a **8 paramètres**, presque tous des `int`. Pour éviter de tous les écrire, on avait ajouté des constructeurs « raccourcis » à 6 et 7 paramètres (on appelle ça des *constructeurs télescopiques*). En lisant `new GeneratorSettings(15, 0, 3, 0.15, 1, 4)`, impossible de savoir que le `0` veut dire « aucun cul-de-sac ».

*Avant* (dans les tests et dans la classe) :
```java
var settings = new GeneratorSettings(15, 0, 3, 0.15, 1, 4);      // lequel est quoi ?
var before   = new GeneratorSettings(15, 4, 3, 0.15, 1, 4, 2);   // le 2, ce sont des portes ou des cachettes ?

public GeneratorSettings withSecretDoors(int count) {
    return new GeneratorSettings(width, maxDeadEnds, maxBlockedPairs, loopDensity, teleportPairs, randomMegaGums,
            count, hiddenPockets);   // les 8 valeurs recopiées à la main, à chaque « with »
}
```

*Après* :
```java
var settings = GeneratorSettings.builder().maxDeadEnds(0).build();
var before   = GeneratorSettings.builder().secretDoors(2).build();

public GeneratorSettings withSecretDoors(int count) {
    return toBuilder().secretDoors(count).build();
}
```
- `builder()` part des valeurs par défaut (15 × 15, 4 culs-de-sac…). `toBuilder()` part d'un réglage existant pour en fabriquer une variante.
- `build()` appelle le constructeur du `record`, qui garde **toutes les vérifications** (largeur parmi 15, 17, 19, 21, pas de nombre négatif, densité entre 0 et 1). Les deux constructeurs raccourcis ont disparu.

```mermaid
flowchart LR
    A["builder()<br/>(valeurs par défaut)"] --> B[".width(19)"] --> C[".secretDoors(2)"] --> D["build()<br/>vérifie tout"] --> E["GeneratorSettings<br/>(record immuable)"]
```

Où le trouver : `src/main/java/com/kycox/game/constant/level/generator/GeneratorSettings.java` (classe interne `Builder`), testé par `GeneratorSettingsTest`.

**🟣 Le recul (senior / vétéran)**
- *Principe* : lisibilité et sécurité à l'appel. Le Builder sépare la **saisie** des valeurs (pas à pas, dans n'importe quel ordre) de la **création** de l'objet (en une fois, vérifiée). L'objet final reste immuable.
- *Quand ne pas l'utiliser* : avec 2 ou 3 paramètres de types différents, un constructeur ou une méthode `of(...)` suffit. Le Builder coûte une classe de plus, à tenir à jour à chaque nouveau champ (ici : un champ, une méthode, une ligne dans `toBuilder()` et dans `build()`).
- *En Java moderne* : les `record` n'ont pas de paramètres nommés ni de valeurs par défaut, d'où ce Builder écrit à la main. Lombok propose `@Builder(toBuilder = true)`, qui l'écrirait tout seul. On l'a écrit nous-mêmes ici pour voir le mécanisme. Les méthodes `withX(...)` (« wither ») sont une alternative légère quand on ne change qu'une valeur, et on les garde pour ça.
- *Pièges* : faire les vérifications dans chaque méthode du Builder (elles seraient en double, et un ordre de saisie différent pourrait échouer) ; elles restent dans le constructeur du record. Oublier un champ dans `toBuilder()` : le test `toBuilderCopiesEveryValue` est là pour ça.

**✏️ Exercice** : le jour où le générateur reçoit un nouveau réglage (par exemple un nombre de murs mobiles), l'ajouter au record **et** au Builder, puis vérifier que `toBuilderCopiesEveryValue` échoue tant que `toBuilder()` n'est pas complété.
