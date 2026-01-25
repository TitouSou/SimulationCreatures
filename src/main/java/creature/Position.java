package creature;

import moteur.Link;
import moteur.Node;

import java.util.ArrayList;

public class Position {
    private ArrayList<Node> relativeNodes; // offsets par rapport au node 0

    public Position(ArrayList<Node> baseNodes) {
        this.relativeNodes = new ArrayList<>();

        // on prend le node 0 comme référence
        double baseX = baseNodes.get(0).getX();
        double baseY = baseNodes.get(0).getY();

        for (Node n : baseNodes) {
            double rx = n.getX() - baseX;
            double ry = n.getY() - baseY;
            relativeNodes.add(new Node(rx, ry));
        }
    }

    public Node getRelativeNode(int index) {
        return relativeNodes.get(index);
    }

    public int size() {
        return relativeNodes.size();
    }
}
