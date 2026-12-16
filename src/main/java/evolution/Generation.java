package evolution;

import creature.Creature;

import java.util.ArrayList;

public class Generation {
    private int numeroGen;
    private int nbCreatures;
    private ArrayList<Creature> creatures = new ArrayList<>();
    public Generation(int numeroGen,  ArrayList<Creature> creatures)
    {
        this.numeroGen = numeroGen;
        this.nbCreatures = creatures.size() / 2;
        // copie : la génération ne doit pas partager la liste de l'appelant
        for (Creature creature : creatures) {
            this.creatures.add(creature);
        }
    }
}
