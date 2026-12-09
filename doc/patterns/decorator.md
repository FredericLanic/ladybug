# Decorator : ajouter un pouvoir sans réécrire l'objet

> Source : Gamma, Helm, Johnson, Vlissides, *Design Patterns* (« Decorator »). Introduit dans Ladybug à l'étape 6.2a (`RageSpeed`), en novembre 2026.

**🟢 L'idée en une image (junior)**

Une poupée russe à l'envers : on prend un objet et on l'**emballe** dans un autre qui lui ressemble, mais qui ajoute quelque chose. Un café, c'est un café. Un café avec du lait, c'est encore un café : on a juste ajouté une couche autour. On peut même en ajouter plusieurs (lait, puis sucre), sans jamais réécrire la recette du café.

Dans Ladybug, tous les fantômes ralentissent quand ils sont effrayés. Blinky, elle, a un pouvoir en plus : la **rage**, quand il reste peu de gommes, elle accélère. La rage n'est pas une vitesse à part : c'est la vitesse normale **plus** un bonus. On l'emballe donc autour de la vitesse normale.

**🔵 Dans Ladybug (confirmé)**

*Avant* : chaque fantôme avait sa propre classe, avec sa propre copie du calcul de vitesse.

```java
// Pinky, Inky et Clyde : le même code, recopié trois fois
public void setSpeed(int numLevel, int perCent) {
    if (!isPerfectOnABlock()) return;
    if (getStatus() == GhostStatus.SCARED) {
        setSpeedIndex(getStartSpeedIndex() - 1);
    } else {
        setSpeedIndex(getStartSpeedIndex());
    }
}

// Blinky : la même chose, plus la rage
    } else if (!isComputed()) {
        setSpeedIndex(getStartSpeedIndex());
    } else {
        setSpeedIndex(getStartSpeedIndex() + blinkySpeedIndex.getIncrementSpeedIndex(perCent));
    }
```

*Après* : une interface, une vitesse standard, et la rage qui l'emballe.

```java
public interface GhostSpeedPolicy {
    int startIndex(SpeedFunction speedFunction, int numLevel);
    int currentIndex(int numLevel, int startIndex, boolean scared, boolean computed, int perCent);
}

public final class StandardSpeed implements GhostSpeedPolicy {
    public int currentIndex(int numLevel, int startIndex, boolean scared, boolean computed, int perCent) {
        return scared ? startIndex - 1 : startIndex;
    }
}

public final class RageSpeed implements GhostSpeedPolicy {
    private final GhostSpeedPolicy decorated;       // la vitesse standard, qu'on emballe
    …
    public int currentIndex(int numLevel, int startIndex, boolean scared, boolean computed, int perCent) {
        var standard = decorated.currentIndex(numLevel, startIndex, scared, computed, perCent);
        if (scared || !computed) {
            return standard;                         // pas de rage : la vitesse du décoré
        }
        var maxBonus = Math.max(0, ladybugSpeedFunction.getRealIndexSpeed(numLevel) - startIndex);
        return standard + Math.min(rage.getIncrementSpeedIndex(numLevel, perCent), maxBonus);
    }
}
```

Le XML assemble les couches, sans une ligne de Java :

```xml
<property name="speedPolicy">
    <bean class="com.kycox.game.body.ghost.RageSpeed">
        <constructor-arg>
            <bean class="com.kycox.game.body.ghost.StandardSpeed">
                <constructor-arg value="MINUS" />
            </bean>
        </constructor-arg>
        <constructor-arg ref="BlinkySpeedIndex" />
        <constructor-arg ref="SpeedFunctionLadybug" />
    </bean>
</property>
```

Où le trouver :
- [`GhostSpeedPolicy`](../../src/main/java/com/kycox/game/body/ghost/GhostSpeedPolicy.java), [`StandardSpeed`](../../src/main/java/com/kycox/game/body/ghost/StandardSpeed.java), [`RageSpeed`](../../src/main/java/com/kycox/game/body/ghost/RageSpeed.java)
- [`BlinkySpeedIndex`](../../src/main/java/com/kycox/game/tools/maths/BlinkySpeedIndex.java) (le bonus de la rage) et [`application-context.xml`](../../modules/ladybug-spring/src/main/resources/application-context.xml)
- [`GhostSpeedTest`](../../src/test/java/com/kycox/game/body/ghost/GhostSpeedTest.java)

**🟣 Le recul (senior / vétéran)**

- *Principe* : un décorateur **implémente la même interface** que l'objet qu'il enveloppe et lui délègue le travail, en y ajoutant un comportement avant ou après. Le client ne sait pas s'il parle à l'objet nu ou emballé. C'est de la composition, pas de l'héritage : `RageSpeed` n'est pas un cas particulier de `StandardSpeed`, elle **contient** une politique.
- *Pourquoi pas une sous-classe `RageSpeed extends StandardSpeed` ?* Parce que la rage pourrait un jour s'ajouter à une autre vitesse de base (par exemple celle de Clyde). Avec l'héritage il faudrait une classe par combinaison ; avec le décorateur, on empile.
- *Une rage qui connaît Ladybug* : le maximum du bonus est la vitesse de base de Ladybug au niveau (règle 3, décision du 28/11/2026) : Blinky peut égaler Ladybug, jamais la dépasser. `RageSpeed` reçoit donc la `SpeedFunction` de Ladybug en paramètre. La rage arrive aussi plus tôt avec le niveau (règle 2) : le seuil passe de 100 % des gommes mangées au niveau 1 à 65 % au dernier niveau.
- *Le piège du niveau mémorisé* : dans une première version, la rage retenait le niveau quand on le lui annonçait. Or le jeu n'annonce le niveau aux fantômes qu'**une seule fois**, au lancement, avec celui de l'écran de présentation (3). La rage se croyait donc toujours au niveau 3, ce qui a fait diverger les parties rejouées ; c'est le robot de test qui l'a révélé (il ne mourait plus). Le niveau est maintenant **passé à chaque calcul** : une donnée qui change ne se mémorise pas, elle se passe en paramètre. La même cause avait figé, depuis toujours, la sensibilité des fantômes à ~25 % (dette D34, corrigée ensuite).
- *Le changement était-il sûr ?* La 6.2a était un refactoring pur (golden master identique). La rage plus précoce (6.2b) est un vrai changement de jeu, fait dans un commit séparé et validé en jouant.
- *Alternatives* : une méthode avec des `if` dans une seule classe (ce qu'on avait, en plus compliqué), ou une `Function<Integer,Integer>` composée. Le décorateur reste lisible parce que chaque couche a un nom et son test.

**✏️ Exercice**

Écrivez un décorateur `FrightenedBoost` qui ajoute un cran de vitesse à un fantôme **mangé qui retourne à sa base** (aujourd'hui `Ghost.setSettingAfterBeEaten` le fait à part, avec `getRealIndexSpeedPlus`). Dans quel ordre l'emballeriez-vous avec `RageSpeed` pour que Blinky mangée ne soit pas enragée ? Que change cet ordre dans le XML ?
