package creature;

import moteur.Link;
import moteur.Node;

import java.util.ArrayList;

public class Creature {
    public ArrayList<Node> nodes = new ArrayList<>();
    public ArrayList<Link> links = new ArrayList<>();
    public double timer; // duree de l'horloge en milliseconde
    public ArrayList<Position> positions = new ArrayList<>();
    public int positionId = 0;

    public Creature(ArrayList<Node> nodes, ArrayList<Link> links, double timer,  ArrayList<Position> positions) {
        this.nodes = nodes;
        this.links = links;
        this.timer = timer;
        this.positions = positions;
    }

    public void nextPosition() {
        positionId = (positionId + 1) % positions.size();
    }


    public void updateToTarget(double dt) {
        Position target = positions.get(positionId);
        if (target.size() != nodes.size()) return; // node 0 = racine, on garde sa position comme base
        Node root = nodes.get(0);
        double baseX = root.getX();
        double baseY = root.getY();
        double k = 2.0; // raideur musculaire
        double damping = 0.9; // amortissement
        for (int i = 0; i < nodes.size(); i++) {
            Node n = nodes.get(i);
            Node rel = target.getRelativeNode(i);
            double targetX = baseX + rel.getX();
            double targetY = baseY + rel.getY();
            double dx = targetX - n.getX();
            double dy = targetY - n.getY(); // force vers la pose
            n.setVx(n.getVx() + dx * k * dt);
            n.setVy(n.getVy() + dy * k * dt); // amortissement
            n.setVx(n.getVx() * damping);
            n.setVy(n.getVy() * damping);
        }
    }


}
