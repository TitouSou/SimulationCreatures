# 🧬 Creature Physics Engine (JavaFX)

Un petit moteur physique en JavaFX qui simule des créatures aquatiques en 2D, faites de **nodes**, de **links** et de **poses**.
Les créatures enchaînent leurs poses grâce à des forces musculaires. Seule la résistance de l'eau leur permet d'avancer : elles **nagent**.
Le projet sait déjà produire des **mutants** d'une créature. L'objectif final est de faire évoluer une population par sélection naturelle, en gardant celles qui nagent le plus loin.

---

## Lancer le projet

Il faut un **JDK 25** (celui fourni avec IntelliJ convient). JavaFX est téléchargé par Maven.

```bash
./mvnw javafx:run
```

Sous Windows : `mvnw.cmd javafx:run`. Si Maven ne trouve pas Java, définir `JAVA_HOME` sur le dossier du JDK.

**Commandes dans la fenêtre :**

| Action | Effet |
|---|---|
| glisser avec la souris | déplace la vue (et coupe le suivi automatique) |
| molette | zoom |
| touche `C` | active ou coupe le suivi de la première créature |

---

## ✨ Fonctionnalités principales

### 🔹 Nodes
Un `Node` est un point matériel du monde :
- position `(x, y)` et vitesse `(vx, vy)`
- un rayon, dont découle sa **masse** (masse = densité × πr²) : un node deux fois plus gros est quatre fois plus lourd
- un coefficient de traînée, faible par défaut : un node freine, il ne propulse pas
- collisions circulaires avec les autres nodes de la même créature

Les forces sont accumulées pendant le pas, puis intégrées (Euler semi-implicite). Après les contraintes, la vitesse est recalculée à partir du déplacement réel. Un node ne peut donc pas « pousser » indéfiniment contre un link.

---

### 🔹 Links
Un `Link` est une barre rigide entre deux nodes, avec une **longueur voulue** :

- correction de la distance par contrainte de position (style **Position Based Dynamics**)
- la correction est répartie selon l'inverse des masses : le node lourd bouge moins, et le centre de masse ne bouge pas
- plusieurs passes par pas pour rigidifier la structure

Le link est aussi une **palette dans l'eau** : sa traînée est *anisotrope*. Il résiste beaucoup quand il se déplace de face (coefficient normal 1.0), et vingt fois moins quand il glisse dans son axe (0.05). C'est ce qui permet de nager.

---

### 🔹 Creatures
Une `Creature` regroupe :
- ses `nodes` et ses `links`
- une liste de `poses` qu'elle enchaîne en boucle
- une **durée de pose** (en secondes) : chaque créature a son propre rythme
- une **raideur musculaire**, calculée à partir de ce rythme

Chaque créature peut :
- changer de pose à intervalles réguliers
- se déformer grâce à des forces musculaires dont la somme est nulle (elle ne peut pas se pousser toute seule)
- avancer uniquement grâce à l'eau
- éviter ses auto-collisions
- produire une copie mutée d'elle-même

---

### 🔹 Poses
Une `Pose` (anciennement `Position`) stocke une **forme cible** de la créature :

- chaque point est un décalage par rapport au **centre** de la pose (et non plus au node 0)
- la somme des décalages vaut donc zéro, ce qui annule la résultante des forces musculaires
- elle peut être construite depuis des coordonnées (`Pose.of(x0, y0, x1, y1, ...)`) ou depuis la forme actuelle des nodes (`Pose.fromNodes`)

---

### 🔹 Muscles
Le passage d'une pose à l'autre n'est pas instantané.
Chaque node est attiré vers sa cible, placée autour du **centre de masse actuel** de la créature :

```
F = k × m × (cible − position)
```

Puis la résultante de toutes ces forces est retirée, répartie selon la masse. Les muscles déforment la créature mais ne la déplacent jamais.

La raideur `k` est choisie pour que la créature **suive** son propre rythme. Un muscle se comporte comme un ressort de pulsation √k : pour suivre une pose qui change à la fréquence f, il faut k > (2πf)². Le code prend `k = 2 × (2πf)²`. En dessous, les muscles ont toujours une pose de retard et la créature s'agite sur place.
Au-delà de **20 Hz**, la raideur n'augmente plus : une créature qui bat trop vite est pénalisée, et l'intégrateur reste stable.

---

### 🔹 Eau et nage
`Water` représente un milieu immobile, défini par sa seule **densité**.

- **traînée des nodes** : quadratique et identique dans toutes les directions. Elle ne fait que freiner.
- **traînée des links** : quadratique, avec un coefficient différent le long du link et en travers. Elle produit la poussée.

Pourquoi l'anisotropie est indispensable : avec une traînée identique dans toutes les directions, un cycle de nage qui ramène la créature à sa forme de départ la ramène aussi à sa position de départ. C'est le théorème de la coquille Saint-Jacques. Il faut que l'eau résiste plus d'un côté que de l'autre pour qu'un battement fasse avancer.

L'impulsion de traînée est plafonnée à chaque pas : au pire elle annule la vitesse, elle ne l'inverse jamais. Cela évite qu'une créature générée au hasard fasse diverger la simulation.

---

### 🔹 Mutations
`Creature.mutation()` renvoie une **copie mutée**, sans toucher à l'originale. Une seule mutation est tirée au sort :

| Probabilité | Mutation |
|---|---|
| 5 % | ajout d'un membre (un node relié à un node existant, reporté dans toutes les poses) |
| 5 % | suppression d'un membre en bout de chaîne (pour ne pas couper la créature en deux) |
| 30 % | changement du rythme des poses, de ×0.5 à ×1.5 |
| 20 % | modification d'une pose : 1 à 3 points déplacés |
| 15 % | ajout d'une pose : copie bruitée d'une pose existante |
| 25 % | changement de longueur d'un link, de ×0.8 à ×1.2 |

Quand une pose est modifiée, ajoutée, ou qu'un link change de longueur, les poses sont recalées pour respecter la longueur des links. Le descendant démarre **au repos**, pour ne pas hériter de l'élan de son parent, ce qui fausserait la sélection. Sa raideur musculaire est recalculée à partir de son nouveau rythme.

---

### 🔹 Caméra
Le moteur inclut :
- déplacement de la vue à la souris
- zoom à la molette (de ×0.1 à ×10)
- suivi automatique de la première créature
- conversion monde ↔ écran (l'axe Y du monde est orienté vers le haut)

---

## 🧱 Architecture du projet

### Arborescence

```
src/main/java/
├── module-info.java        module "moteur" (requiert javafx.controls)
├── math/
│   └── Vec2.java           vecteur 2D immuable (record)
├── fluide/
│   └── Water.java          le milieu : une densité
├── creature/
│   ├── Node.java           point matériel : masse, forces, intégration, collisions
│   ├── Link.java           barre rigide + traînée anisotrope
│   ├── Pose.java           forme cible, centrée
│   └── Creature.java       nodes + links + poses, muscles, pas de simulation, mutations
├── evolution/
│   └── Generation.java     ébauche d'une génération de créatures (en cours)
└── moteur/
    ├── Main.java           point d'entrée JavaFX : construit le monde, entrées, boucle
    ├── World.java          créatures + eau, simulation à pas fixe
    ├── Camera.java         conversion monde ↔ écran, pan, zoom
    └── Renderer.java       dessin d'un World vu par une Camera
```

### Les paquetages

| Paquetage | Rôle | Dépend de |
|---|---|---|
| `math` | outils mathématiques (`Vec2`) | rien |
| `fluide` | le milieu dans lequel nagent les créatures | rien |
| `creature` | toute la physique d'une créature et ses mutations | `math`, `fluide` |
| `evolution` | sélection naturelle (en cours d'écriture) | `creature` |
| `moteur` | monde, boucle temps réel, affichage, entrées | `creature`, `fluide`, `math`, JavaFX |

```mermaid
graph TD
    Main --> World
    Main --> Camera
    Main --> Renderer
    Renderer --> World
    Renderer --> Camera
    World --> Water
    World --> Creature
    Creature --> Node
    Creature --> Link
    Creature --> Pose
    Link --> Node
    Generation --> Creature
```

### Principes de conception

- **La physique ne connaît pas JavaFX.** `World`, `Creature`, `Node`, `Link`, `Pose` et `Water` n'importent rien de JavaFX. On peut donc faire tourner une simulation sans fenêtre, en boucle serrée, pour évaluer une population plus vite que le temps réel (`world.update(dt)` en boucle).
- **Le rendu ne modifie jamais la simulation.** `Renderer` lit l'état du `World` et le dessine, rien de plus.
- **Pas de temps fixe.** `World` avance par pas de 1/120 s, quel que soit le framerate. À conditions initiales égales, le résultat est le même sur toutes les machines : c'est indispensable pour comparer des créatures entre elles. Le retard est rattrapé jusqu'à 0,25 s au plus, pour ne jamais bloquer la boucle.
- **Chaque créature a son propre chronomètre de pose**, pour que plusieurs créatures puissent battre à des rythmes différents.
- **Les objets partagés sont protégés.** `Pose` et `Vec2` sont immuables, et les listes renvoyées par `Creature` et `World` sont en lecture seule.
- **La caméra est une instance**, pas une classe statique : plusieurs vues, ou aucune, peuvent coexister.

### Responsabilités par classe

- **`Main`** crée le nageur de démonstration et ses dix mutants, installe les contrôles souris et clavier, puis lance un `AnimationTimer`. Chaque frame : `world.advance(temps écoulé)`, mise à jour de la caméra, `renderer.render(world)`.
- **`World`** contient l'eau, les créatures et le nombre de passes de contraintes (3 par défaut). `advance()` découpe le temps réel en pas fixes, `update(dt)` fait un pas.
- **`Creature`** fait avancer ses nodes d'un pas, calcule ses forces musculaires et fluides, et fabrique ses mutants.
- **`Node`** accumule les forces, intègre, se sépare des nodes qu'il chevauche et recale sa vitesse.
- **`Link`** corrige sa longueur et calcule sa traînée.
- **`Camera`** et **`Renderer`** s'occupent uniquement de l'affichage.

---

## 🎮 Exemple de créature

La démonstration lancée par `Main` est un **nageur ondulant** : une chaîne de 7 nodes et 6 links de 40 unités.

```
(0)──(1)──(2)──(3)──(4)──(5)──(6)
```

Il a 8 poses, qui sont les 8 images d'une onde qui va de la tête vers la queue (amplitude 0,7 rad, 3 cycles par seconde). Chaque pose est décrite par **l'angle** de chaque segment, et non par la position de chaque node. Ainsi les segments gardent exactement la même longueur d'une pose à l'autre, et les poses ne tirent pas contre les links.

Dix mutants du nageur sont placés en dessous de lui, pour comparer leur nage.

---

## 🚀 Fonctionnement de la boucle

Chaque frame, `World.advance()` exécute autant de pas fixes que nécessaire. À chaque pas, pour chaque créature (`Creature.update`) :

1. **chronomètre de pose**
   Passage à la pose suivante si sa durée est écoulée.

2. **forces musculaires**
   Les nodes sont tirés vers leur cible, et la résultante est retirée.

3. **forces de l'eau**
   Traînée des nodes, puis traînée anisotrope des links.

4. **intégration**
   Forces → vitesse → position, avec la traînée plafonnée.

5. **contraintes** (3 passes)
   Correction de la longueur des links, puis collisions entre nodes.

6. **recalage des vitesses**
   La vitesse de chaque node est recalculée à partir de son déplacement réel.

Puis le **rendu** : conversion monde → écran, dessin des links, puis des nodes.

---

## 🧪 Objectifs du projet

- créer un moteur physique simple mais extensible
- simuler des créatures articulées qui nagent de façon réaliste
- les faire évoluer par mutation et sélection naturelle

---

## 🔮 Améliorations possibles

- terminer `Generation` : évaluer une population sans affichage, mesurer la distance parcourue par le centre de masse, garder les meilleures et les muter
- collisions entre créatures, et avec le décor
- zoom centré sur la souris
- éditeur de poses intégré
- tests unitaires (conservation du centre de masse, stabilité de l'intégrateur)
- rendu amélioré (couleurs par créature, affichage de la génération et du score)
