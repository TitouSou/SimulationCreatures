package moteur;

import creature.Creature;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Le milieu simulé et les créatures qu'il contient.
 *
 * <p>La simulation avance à <b>pas fixe</b> ({@link #FIXED_DT}) : deux exécutions avec les
 * mêmes conditions initiales donnent le même résultat, quel que soit le framerate ou la
 * machine. C'est une condition nécessaire pour comparer équitablement des créatures entre
 * elles, donc pour pouvoir les faire évoluer plus tard.
 *
 * <p>Cette classe ne connaît ni JavaFX, ni la caméra : on peut donc la faire tourner sans
 * fenêtre, en boucle serrée, pour évaluer une population.
 */
public class World {

    /** Pas de simulation, en secondes (120 Hz). */
    public static final double FIXED_DT = 1.0 / 120.0;

    /** Au-delà, on arrête de rattraper le retard plutôt que de bloquer sur une boucle infinie. */
    private static final double MAX_CATCH_UP = 0.25;

    /**
     * Fraction de vitesse qu'un node conserve après une seconde.
     * C'est la viscosité du milieu : proche de 0 = eau très épaisse, proche de 1 = vide.
     */
    private double velocityRetained = 0.05;

    private int constraintPasses = 3;

    private final List<Creature> creatures = new ArrayList<>();
    private final List<Creature> creaturesView = Collections.unmodifiableList(creatures);

    private double accumulator;
    private double elapsedTime;

    public void add(Creature creature) {
        creatures.add(creature);
    }

    /**
     * Consomme le temps écoulé depuis le dernier appel en pas fixes.
     * À appeler depuis la boucle de rendu.
     */
    public void advance(double elapsed) {
        accumulator += Math.min(elapsed, MAX_CATCH_UP);
        while (accumulator >= FIXED_DT) {
            update(FIXED_DT);
            accumulator -= FIXED_DT;
        }
    }

    /** Un pas de simulation. À appeler directement pour une simulation sans affichage. */
    public void update(double dt) {
        for (Creature creature : creatures) {
            creature.update(dt, velocityRetained, constraintPasses);
        }
        elapsedTime += dt;
    }

    public List<Creature> getCreatures() { return creaturesView; }

    public double getElapsedTime() { return elapsedTime; }

    public double getVelocityRetained() { return velocityRetained; }

    public void setVelocityRetained(double velocityRetained) {
        if (velocityRetained <= 0 || velocityRetained > 1) {
            throw new IllegalArgumentException("La fraction de vitesse conservée doit être dans ]0, 1] : " + velocityRetained);
        }
        this.velocityRetained = velocityRetained;
    }

    public int getConstraintPasses() { return constraintPasses; }

    public void setConstraintPasses(int constraintPasses) {
        if (constraintPasses < 1) {
            throw new IllegalArgumentException("Il faut au moins une passe de contraintes");
        }
        this.constraintPasses = constraintPasses;
    }
}
