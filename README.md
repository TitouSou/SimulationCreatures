# 🧬 Creature Physics Engine (JavaFX)

Un petit moteur physique en JavaFX permettant de simuler des créatures composées de **nodes**, **links** et **poses animées**.  
Le projet combine un système de contraintes (PBD-like), des collisions simples, une caméra libre, et un système d’animation basé sur des poses relatives.
L'objectif final serait de simuler une évolution des créatures en milieu aquatique, grâce à un algorithme de séléction naturelle.

---

## ✨ Fonctionnalités principales

### 🔹 Nodes
Un `Node` représente un point physique dans le monde :
- position `(x, y)`
- vitesse `(vx, vy)`
- possibilité d’être verrouillé (immobile)
- collisions circulaires avec les autres nodes

Les nodes se déplacent selon leur vitesse, puis sont corrigés par les contraintes.

---

### 🔹 Links
Un `Link` relie deux nodes avec une **longueur fixe**.  
Il agit comme une contrainte rigide (style corde / tissu) :

- correction instantanée de la distance
- chaque node est déplacé de moitié
- plusieurs passes par frame pour rigidifier la structure

C’est un système inspiré du **Position Based Dynamics**.

---

### 🔹 Creatures
Une `Creature` est un ensemble de :
- `nodes` (points physiques)
- `links` (contraintes)
- `positions` (poses)
- un `timer` définissant la durée entre deux poses

Chaque créature peut :
- changer de pose à intervalles réguliers
- se déformer progressivement grâce à des “forces musculaires”
- conserver sa cohérence grâce aux links
- éviter les auto-collisions

---

### 🔹 Positions (Poses)
Une `Position` stocke une **forme relative** de la créature :

- les coordonnées sont relatives au node racine (node 0)
- cela permet de changer de pose **sans déplacer la créature dans le monde**
- parfait pour l’animation (idle, attaque, marche, etc.)

---

### 🔹 Animation physique
Le passage d’une pose à l’autre n’est pas instantané.  
Chaque node est attiré vers sa position cible via une force :

vx += (targetX - x) * k
vy += (targetY - y) * k


Puis :
- amortissement
- application des vitesses
- correction des links
- collisions

Résultat :
- mouvement **organique**
- animation **fluide**
- comportement **vivant**

---

### 🔹 Caméra
Le moteur inclut :
- déplacement de caméra (drag)
- zoom centré sur la souris
- conversion monde → écran

---

## 🧱 Architecture du projet

A compléter


---

## 🎮 Exemple de créature

Une créature simple à 3 nodes et 2 links :

(node2)
   \
 (node0) -- (node1)


Avec deux poses :
- pose 1 : bras ouverts
- pose 2 : bras levés

La créature alterne entre ces poses toutes les X millisecondes.

---

## 🚀 Fonctionnement de la boucle

Chaque frame :

1. **updateToTarget(dt)**  
   Les nodes sont attirés vers la pose cible.

2. **addSpeed()**  
   Application des vitesses.

3. **correctLength()**  
   Plusieurs passes pour stabiliser les links.

4. **collisions**  
   Les nodes ne se traversent pas.

5. **rendu**  
   - conversion monde → écran  
   - dessin des links  
   - dessin des nodes  

---

## 🧪 Objectifs du projet

- créer un moteur physique simple mais extensible  
- simuler des créatures articulées  
- expérimenter des animations procédurales  

---

## 🔮 Améliorations possibles

- muscles plus complexes (oscillations, cycles)
- collisions avec le décor
- éditeur de poses intégré
- squelette hiérarchique
- rendu amélioré (ombres, couleurs, UI)
