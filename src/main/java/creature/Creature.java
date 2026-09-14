package creature;

import fluide.Water;
import math.Vec2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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

    public List<Node> getNodes() { return nodesView; }
    public List<Link> getLinks() { return linksView; }

    public int getPoseIndex() { return poseIndex; }
    public double getPoseDuration() { return poseDuration; }

    public double getMuscleStiffness() { return muscleStiffness; }
    public void setMuscleStiffness(double muscleStiffness) { this.muscleStiffness = muscleStiffness; }
}
