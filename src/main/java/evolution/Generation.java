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
        this.creatures = creatures;
        for (Creature creature : creatures) {
            creatures.add(creature);
        }
    }
}
