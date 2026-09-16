package creature;

import fluide.Water;
import math.Vec2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Une créature : un ensemble de nodes reliés par des links, qui enchaîne en boucle une
 * liste de poses.
 *
 * <p>La créature porte son propre chronomètre de pose. C'est indispensable dès qu'il y a
 * plusieurs créatures (elles doivent battre à leur rythme) et dès qu'on simulera plus vite
 * que le temps réel pour évaluer une population.
 */
public class Creature {

    /**
     * Marge de raideur musculaire au-dessus du strict nécessaire.
     *
     * <p>Un ensemble node + muscle se comporte comme un ressort, de pulsation propre
     * √k. Pour que la créature <b>suive</b> une pose qui change à la fréquence f, il faut
     * √k > 2πf, soit k > (2πf)². En dessous, les muscles sont toujours en retard d'une
     * pose : la créature s'agite sur place et n'avance plus. C'est le piège qui rendait
     * le nageur dix fois trop lent — augmenter la fréquence sans augmenter la raideur
     * <i>ralentit</i> la créature.
     */
    private static final double MUSCLE_STIFFNESS_MARGIN = 2.0;

    /**
     * Fréquence au-delà de laquelle on cesse de raidir les muscles.
     *
     * <p>Double rôle. Physiquement, un muscle a une vitesse de contraction limite : une
     * créature qui bat trop vite ne suit plus sa propre pose, et elle est pénalisée —
     * c'est le comportement attendu. Numériquement, la raideur nécessaire au-delà ferait
     * diverger l'intégrateur explicite (mesuré : stable jusqu'à 20 Hz, divergent à 50 Hz
     * sans ce plafond). Une créature générée aléatoirement ne peut donc pas casser la
     * simulation en battant des nageoires trop vite.
     */
    public static final double MAX_MUSCLE_FREQUENCY = 20.0;

    private final List<Node> nodes;
    private final List<Link> links;
    private final List<Pose> poses;

    // vues non modifiables, créées une fois : les getters sont appelés à chaque frame
    private final List<Node> nodesView;
    private final List<Link> linksView;

    /** Durée pendant laquelle une pose est visée, en <b>secondes</b>. */
    private final double poseDuration;

    private final double totalMass;

    private final Random random = new Random();

    private double poseTimer;
    private int poseIndex;
    /**
     * Raideur des muscles, en 1/s². Exprimée par unité de masse : c'est une accélération
     * par unité d'écart à la pose, donc un node lourd est tiré aussi vite qu'un node
     * léger. Calée par défaut sur le rythme de la créature.
     */
    private double muscleStiffness;

    public Creature(List<Node> nodes, List<Link> links, double poseDuration, List<Pose> poses) {
        if (nodes.isEmpty()) {
            throw new IllegalArgumentException("Une créature doit avoir au moins un node");
        }
        if (poses.isEmpty()) {
            throw new IllegalArgumentException("Une créature doit avoir au moins une pose");
        }
        if (poseDuration <= 0) {
            throw new IllegalArgumentException("La durée d'une pose doit être strictement positive : " + poseDuration);
        }
        for (int i = 0; i < poses.size(); i++) {
            if (poses.get(i).size() != nodes.size()) {
                throw new IllegalArgumentException(
                        "La pose " + i + " décrit " + poses.get(i).size()
                                + " points alors que la créature a " + nodes.size() + " nodes");
            }
        }
        this.nodes = new ArrayList<>(nodes);
        this.links = new ArrayList<>(links);
        this.poses = List.copyOf(poses);
        this.poseDuration = poseDuration;
        double mass = 0;
        for (Node n : this.nodes) {
            mass += n.getMass();
        }
        this.totalMass = mass;
        double trackedFrequency = Math.min(getCycleFrequency(), MAX_MUSCLE_FREQUENCY);
        this.muscleStiffness = MUSCLE_STIFFNESS_MARGIN * Math.pow(2 * Math.PI * trackedFrequency, 2);
        this.nodesView = Collections.unmodifiableList(this.nodes);
        this.linksView = Collections.unmodifiableList(this.links);
    }

    /**
     * Avance la créature d'un pas de simulation.
     *
     * <p>L'ordre compte : les forces musculaires déforment la créature, la traînée traduit
     * cette déformation en interaction avec l'eau, l'intégration applique le tout, puis les
     * contraintes remettent les longueurs en ordre.
     *
     * @param dt               durée du pas, en secondes
     * @param water            le milieu
     * @param constraintPasses nombre de passes de résolution des contraintes
     */
    public void update(double dt, Water water, int constraintPasses) {
        advancePoseTimer(dt);
        applyMuscleForces();
        applyFluidForces(water);

        for (Node n : nodes) {
            n.integrate(dt);
        }

        for (int pass = 0; pass < constraintPasses; pass++) {
            for (Link l : links) {
                l.correctLength();
            }
            solveCollisions();
        }

        for (Node n : nodes) {
            n.syncVelocity(dt);
        }
    }

    private void advancePoseTimer(double dt) {
        poseTimer += dt;
        while (poseTimer >= poseDuration) {
            poseTimer -= poseDuration;
            nextPose();
        }
    }

    /**
     * Tire chaque node vers sa cible dans la pose courante.
     *
     * <p>Les cibles sont calées sur le centre de masse actuel de la créature, et la
     * résultante des forces est explicitement retirée avant application. La somme des
     * forces musculaires est donc rigoureusement nulle : les muscles déforment la créature
     * mais ne peuvent pas la déplacer. Tout déplacement doit venir de l'eau.
     *
     * <p>Retirer la résultante plutôt que compter sur la géométrie de la pose rend la
     * garantie valable quelles que soient les masses des nodes — ce qui comptera le jour
     * où une créature générée aléatoirement aura des nodes de tailles différentes.
     */
    private void applyMuscleForces() {
        Pose target = poses.get(poseIndex);
        Vec2 center = centerOfMass();

        double sumFx = 0;
        double sumFy = 0;
        for (int i = 0; i < nodes.size(); i++) {
            Node n = nodes.get(i);
            Vec2 offset = target.offset(i);
            double strength = muscleStiffness * n.getMass();
            sumFx += (center.x() + offset.x() - n.getX()) * strength;
            sumFy += (center.y() + offset.y() - n.getY()) * strength;
        }

        for (int i = 0; i < nodes.size(); i++) {
            Node n = nodes.get(i);
            Vec2 offset = target.offset(i);
            double strength = muscleStiffness * n.getMass();
            double share = n.getMass() / totalMass;
            n.addForce((center.x() + offset.x() - n.getX()) * strength - sumFx * share,
                       (center.y() + offset.y() - n.getY()) * strength - sumFy * share);
        }
    }

    /**
     * Traînée de chaque node (isotrope) et de chaque link (anisotrope).
     *
     * <p>Seule la seconde permet de nager ; la première évite qu'une créature très
     * compacte glisse dans l'eau comme dans le vide.
     */
    private void applyFluidForces(Water water) {
        double density = water.getDensity();
        for (Node n : nodes) {
            n.addDrag(density);
        }
        for (Link l : links) {
            l.addDrag(density);
        }
    }

    private void solveCollisions() {
        for (int i = 0; i < nodes.size(); i++) {
            for (int j = i + 1; j < nodes.size(); j++) {
                nodes.get(i).collide(nodes.get(j));
            }
        }
    }

    /** Centre de masse, pondéré par la masse des nodes. C'est lui qui mesure le déplacement réel. */
    public Vec2 centerOfMass() {
        double cx = 0;
        double cy = 0;
        for (Node n : nodes) {
            cx += n.getX() * n.getMass();
            cy += n.getY() * n.getMass();
        }
        return new Vec2(cx / totalMass, cy / totalMass);
    }

    public double getTotalMass() { return totalMass; }

    /** Nombre de cycles de poses complets par seconde. */
    public double getCycleFrequency() {
        return 1.0 / (poseDuration * poses.size());
    }

    public void nextPose() {
        poseIndex = (poseIndex + 1) % poses.size();
    }

    /** Déplace toute la créature d'un bloc (pour la placer dans le monde au départ). */
    public void translate(double dx, double dy) {
        for (Node n : nodes) {
            n.translate(dx, dy);
        }
    }

    // ------------------------------------------------------------------ mutations

    /**
     * Crée une copie mutée de la créature. La créature d'origine n'est pas modifiée.
     *
     * <p>Une seule mutation est appliquée, tirée au sort :
     * <ol>
     *   <li>5 % : ajout d'un membre ;</li>
     *   <li>5 % : suppression d'un membre situé en bout de chaîne ;</li>
     *   <li>30 % : changement du rythme des poses, de ×0.5 à ×1.5 ;</li>
     *   <li>20 % : modification d'une pose, de 1 à 3 points déplacés ;</li>
     *   <li>15 % : ajout d'une pose, copie bruitée d'une pose existante ;</li>
     *   <li>25 % : changement de taille d'un membre, de ×0.8 à ×1.2.</li>
     * </ol>
     *
     * <p>Le descendant reprend la forme et l'emplacement actuels de son parent, mais il
     * démarre <b>au repos</b>. Sinon il hériterait de l'élan de son parent, et partirait
     * avec une avance sur la distance parcourue qui fausserait la sélection.
     *
     * <p>La raideur musculaire n'est pas copiée : le constructeur la recalcule à partir du
     * nouveau rythme, de sorte qu'un descendant dont le cycle a accéléré reste capable de
     * suivre ses propres poses.
     */
    public Creature mutation() {
        int roll = random.nextInt(100);

        // copie profonde des nodes, sans leur vitesse
        List<Node> newNodes = new ArrayList<>(nodes.size());
        for (Node n : nodes) {
            Node copy = new Node(n.getX(), n.getY(), n.getRadius());
            copy.setDragCoefficient(n.getDragCoefficient());
            newNodes.add(copy);
        }

        // copie profonde des links, rattachés aux nouveaux nodes par leur indice
        List<Link> newLinks = new ArrayList<>(links.size());
        for (Link l : links) {
            Link copy = new Link(newNodes.get(nodes.indexOf(l.getNode1())),
                                 newNodes.get(nodes.indexOf(l.getNode2())),
                                 l.getWantedLength());
            copy.setDrag(l.getNormalDrag(), l.getTangentialDrag());
            newLinks.add(copy);
        }

        // une Pose est immuable : on travaille sur des listes de points modifiables,
        // et on reconstruit les poses à la fin
        List<List<Vec2>> newPoses = new ArrayList<>(poses.size());
        for (Pose p : poses) {
            List<Vec2> points = new ArrayList<>(p.size());
            for (int i = 0; i < p.size(); i++) {
                points.add(p.offset(i));
            }
            newPoses.add(points);
        }

        double newPoseDuration = poseDuration;

        if (roll < 5) {
            addLimb(newNodes, newLinks, newPoses);
        } else if (roll < 10) {
            removeLimb(newNodes, newLinks, newPoses);
        } else if (roll < 40) {
            newPoseDuration = poseDuration * random.nextDouble(0.5, 1.5);
        } else if (roll < 60) {
            modifyPose(newNodes, newLinks, newPoses);
        } else if (roll < 75) {
            addPose(newNodes, newLinks, newPoses);
        } else {
            resizeLink(newNodes, newLinks, newPoses);
        }

        List<Pose> builtPoses = new ArrayList<>(newPoses.size());
        for (List<Vec2> points : newPoses) {
            builtPoses.add(new Pose(points));
        }
        return new Creature(newNodes, newLinks, newPoseDuration, builtPoses);
    }

    /** 1. Ajout d'un membre : un node accroché à un node existant, reporté dans toutes les poses. */
    private void addLimb(List<Node> newNodes, List<Link> newLinks, List<List<Vec2>> newPoses) {
        int parentIndex = random.nextInt(newNodes.size());
        Node parent = newNodes.get(parentIndex);

        double angle = random.nextDouble() * Math.PI * 2;
        double dist = random.nextDouble(30, 60);
        double dx = Math.cos(angle) * dist;
        double dy = Math.sin(angle) * dist;

        Node newNode = new Node(parent.getX() + dx, parent.getY() + dy);
        newNodes.add(newNode);
        newLinks.add(new Link(parent, newNode, dist));

        for (List<Vec2> points : newPoses) {
            Vec2 parentPoint = points.get(parentIndex);
            points.add(new Vec2(parentPoint.x() + dx, parentPoint.y() + dy));
        }
    }

    /** 2. Suppression d'un membre : un node relié par un seul link, pour ne pas couper la créature en deux. */
    private void removeLimb(List<Node> newNodes, List<Link> newLinks, List<List<Vec2>> newPoses) {
        if (newNodes.size() <= 2) return;

        List<Integer> ends = new ArrayList<>();
        for (int i = 0; i < newNodes.size(); i++) {
            Node n = newNodes.get(i);
            int count = 0;
            for (Link l : newLinks) {
                if (l.getNode1() == n || l.getNode2() == n) count++;
            }
            if (count == 1) ends.add(i);
        }
        if (ends.isEmpty()) return;

        int removeIndex = ends.get(random.nextInt(ends.size()));
        Node removed = newNodes.remove(removeIndex);
        newLinks.removeIf(l -> l.getNode1() == removed || l.getNode2() == removed);
        for (List<Vec2> points : newPoses) {
            points.remove(removeIndex);
        }
    }

    /** 4. Modification d'une pose : quelques points déplacés, puis longueurs des links rétablies. */
    private void modifyPose(List<Node> newNodes, List<Link> newLinks, List<List<Vec2>> newPoses) {
        List<Vec2> points = newPoses.get(random.nextInt(newPoses.size()));

        int changes = random.nextInt(1, 4);
        for (int k = 0; k < changes; k++) {
            int nodeIndex = random.nextInt(points.size());
            Vec2 p = points.get(nodeIndex);
            points.set(nodeIndex, new Vec2(p.x() + random.nextDouble(-10, 10),
                                           p.y() + random.nextDouble(-10, 10)));
        }

        renormalize(points, newLinks, newNodes);
    }

    /** 5. Ajout d'une pose : copie bruitée d'une pose existante, ajoutée en fin de cycle. */
    private void addPose(List<Node> newNodes, List<Link> newLinks, List<List<Vec2>> newPoses) {
        List<Vec2> base = newPoses.get(random.nextInt(newPoses.size()));

        List<Vec2> points = new ArrayList<>(base.size());
        for (Vec2 p : base) {
            points.add(new Vec2(p.x() + random.nextDouble(-30, 30),
                                p.y() + random.nextDouble(-30, 30)));
        }

        renormalize(points, newLinks, newNodes);
        newPoses.add(points);
    }

    /** 6. Changement de taille d'un membre : le link change, et toutes les poses s'y adaptent. */
    private void resizeLink(List<Node> newNodes, List<Link> newLinks, List<List<Vec2>> newPoses) {
        Link l = newLinks.get(random.nextInt(newLinks.size()));
        double newLength = l.getWantedLength() * random.nextDouble(0.8, 1.2);
        l.setWantedLength(newLength);

        int i1 = newNodes.indexOf(l.getNode1());
        int i2 = newNodes.indexOf(l.getNode2());
        for (List<Vec2> points : newPoses) {
            fitLink(points, i1, i2, newLength);
        }
    }

    /** Rétablit dans une pose la longueur voulue de chaque link. */
    private static void renormalize(List<Vec2> points, List<Link> links, List<Node> creatureNodes) {
        for (Link l : links) {
            int i1 = creatureNodes.indexOf(l.getNode1());
            int i2 = creatureNodes.indexOf(l.getNode2());
            if (i1 == -1 || i2 == -1) continue; // sécurité
            fitLink(points, i1, i2, l.getWantedLength());
        }
    }

    /** Déplace le second point pour que la distance entre les deux vaille {@code length}. */
    private static void fitLink(List<Vec2> points, int i1, int i2, double length) {
        Vec2 r1 = points.get(i1);
        Vec2 r2 = points.get(i2);
        double dx = r2.x() - r1.x();
        double dy = r2.y() - r1.y();
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist == 0) return;

        double scale = length / dist;
        points.set(i2, new Vec2(r1.x() + dx * scale, r1.y() + dy * scale));
    }

    // ------------------------------------------------------------------ accès

    public List<Node> getNodes() { return nodesView; }
    public List<Link> getLinks() { return linksView; }

    public int getPoseIndex() { return poseIndex; }
    public double getPoseDuration() { return poseDuration; }

    public double getMuscleStiffness() { return muscleStiffness; }
    public void setMuscleStiffness(double muscleStiffness) { this.muscleStiffness = muscleStiffness; }
}
