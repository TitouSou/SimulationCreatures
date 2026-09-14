package creature;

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

    /** Raideur des « muscles » qui tirent chaque node vers sa cible. */
    private static final double DEFAULT_MUSCLE_STIFFNESS = 20.0;

    private final List<Node> nodes;
    private final List<Link> links;
    private final List<Pose> poses;

    // vues non modifiables, créées une fois : les getters sont appelés à chaque frame
    private final List<Node> nodesView;
    private final List<Link> linksView;

    /** Durée pendant laquelle une pose est visée, en <b>secondes</b>. */
    private final double poseDuration;

    private double poseTimer;
    private int poseIndex;
    private double muscleStiffness = DEFAULT_MUSCLE_STIFFNESS;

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
        this.nodesView = Collections.unmodifiableList(this.nodes);
        this.linksView = Collections.unmodifiableList(this.links);
    }

    /**
     * Avance la créature d'un pas de simulation.
     *
     * @param dt                durée du pas, en secondes
     * @param velocityRetained  fraction de vitesse conservée après une seconde (viscosité du milieu)
     * @param constraintPasses  nombre de passes de résolution des contraintes
     */
    public void update(double dt, double velocityRetained, int constraintPasses) {
        advancePoseTimer(dt);
        applyMuscleForces();

        for (Node n : nodes) {
            n.integrate(dt, velocityRetained);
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
     * <p>Les cibles sont calées sur le centre de masse actuel de la créature. Comme les
     * offsets d'une pose ont une somme nulle, la somme des forces appliquées ici est nulle
     * elle aussi : les muscles déforment la créature mais ne la déplacent pas directement.
     */
    private void applyMuscleForces() {
        Pose target = poses.get(poseIndex);
        Vec2 center = centerOfMass();

        for (int i = 0; i < nodes.size(); i++) {
            Node n = nodes.get(i);
            Vec2 offset = target.offset(i);
            double dx = center.x() + offset.x() - n.getX();
            double dy = center.y() + offset.y() - n.getY();
            n.addForce(dx * muscleStiffness, dy * muscleStiffness);
        }
    }

    private void solveCollisions() {
        for (int i = 0; i < nodes.size(); i++) {
            for (int j = i + 1; j < nodes.size(); j++) {
                nodes.get(i).collide(nodes.get(j));
            }
        }
    }

    public Vec2 centerOfMass() {
        double cx = 0;
        double cy = 0;
        for (Node n : nodes) {
            cx += n.getX();
            cy += n.getY();
        }
        return new Vec2(cx / nodes.size(), cy / nodes.size());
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
