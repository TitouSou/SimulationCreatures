package creature;

import java.util.ArrayList;
import java.util.Random;

public class Creature {
    public ArrayList<Node> nodes = new ArrayList<>();
    public ArrayList<Link> links = new ArrayList<>();
    public double timer; // duree de l'horloge en milliseconde
    public ArrayList<Position> positions = new ArrayList<>();
    public int positionId = 0;
    public Random rand = new Random();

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

    private void renormalize(Position pos, ArrayList<Link> links, ArrayList<Node> creatureNodes) {
        for (Link l : links) {

            int i1 = creatureNodes.indexOf(l.getNode1());
            int i2 = creatureNodes.indexOf(l.getNode2());

            if (i1 == -1 || i2 == -1) continue; // sécurité

            Node r1 = pos.getRelativeNode(i1);
            Node r2 = pos.getRelativeNode(i2);

            double dx = r2.getX() - r1.getX();
            double dy = r2.getY() - r1.getY();
            double dist = Math.sqrt(dx * dx + dy * dy);
            if (dist == 0) continue;

            double wanted = l.getWantedLength();
            double scale = wanted / dist;

            r2.setX(r1.getX() + dx * scale);
            r2.setY(r1.getY() + dy * scale);
        }
    }



    public Creature mutation() {
        int seed = rand.nextInt(100);

        // Copie profonde des nodes
        ArrayList<Node> newNodes = new ArrayList<>();
        for (Node n : nodes) newNodes.add(new Node(n.getX(), n.getY(), n.getVx(), n.getVy()));

        // Copie profonde des links
        ArrayList<Link> newLinks = new ArrayList<>();
        for (Link l : links) {
            int i1 = nodes.indexOf(l.getNode1());
            int i2 = nodes.indexOf(l.getNode2());
            newLinks.add(new Link(newNodes.get(i1), newNodes.get(i2), l.getWantedLength()));
        }

        // Copie profonde des positions
        ArrayList<Position> newPositions = new ArrayList<>();
        for (Position p : positions) {
            ArrayList<Node> rel = new ArrayList<>();
            for (int i = 0; i < p.size(); i++) {
                Node r = p.getRelativeNode(i);
                rel.add(new Node(r.getX(), r.getY()));
            }
            newPositions.add(new Position(rel));
        }

        double newTimer = timer;

        // 1. ajout d'un membre 5%
        if (seed < 5) {
            int parentIndex = rand.nextInt(newNodes.size());
            Node parent = newNodes.get(parentIndex);

            double angle = rand.nextDouble() * Math.PI * 2;
            double dist = rand.nextDouble(30, 60);

            double nx = parent.getX() + Math.cos(angle) * dist;
            double ny = parent.getY() + Math.sin(angle) * dist;

            Node newNode = new Node(nx, ny);
            newNodes.add(newNode);

            Link newLink = new Link(parent, newNode, dist);
            newLinks.add(newLink);

            // Ajouter le node dans toutes les poses
            for (Position pos : newPositions) {
                Node parentRel = pos.getRelativeNode(parentIndex);
                pos.relativeNodes.add(new Node(
                        parentRel.getX() + Math.cos(angle) * dist,
                        parentRel.getY() + Math.sin(angle) * dist
                ));
            }
        }

        // 2. Suppression d'un membre 5%
        else if (seed < 10) {
            // Trouver les extrémités
            ArrayList<Integer> ends = new ArrayList<>();
            for (int i = 0; i < newNodes.size(); i++) {
                int count = 0;
                for (Link l : newLinks) {
                    if (l.getNode1() == newNodes.get(i) || l.getNode2() == newNodes.get(i)) count++;
                }
                if (count == 1) ends.add(i);
            }

            if (ends.size() > 0 && newNodes.size() > 2) {
                int removeIndex = ends.get(rand.nextInt(ends.size()));
                Node removed = newNodes.get(removeIndex);

                // Supprimer le node
                newNodes.remove(removeIndex);

                // Supprimer les links associés
                newLinks.removeIf(l ->
                        l.getNode1() == removed || l.getNode2() == removed
                );

                // Supprimer dans les poses
                for (Position pos : newPositions) {
                    pos.relativeNodes.remove(removeIndex);
                }
            }
        }

        // 3. Modifier l'horloge interne 30%
        else if (seed < 40) {
            newTimer = timer * rand.nextDouble(0.5, 1.5);
        }

        // 4. Modifier une position 20%
        else if (seed < 60) {
            int posIndex = rand.nextInt(newPositions.size());
            Position pos = newPositions.get(posIndex);

            int changes = rand.nextInt(1, 4);
            for (int k = 0; k < changes; k++) {
                int nodeIndex = rand.nextInt(pos.size());
                Node r = pos.getRelativeNode(nodeIndex);

                r.setX(r.getX() + rand.nextDouble(-10, 10));
                r.setY(r.getY() + rand.nextDouble(-10, 10));
            }

            // Renormaliser les links
            renormalize(pos, newLinks, newNodes);
        }

        // 5. Ajout d'une position 15%
        else if (seed < 75) {
            int baseIndex = rand.nextInt(newPositions.size());
            Position base = newPositions.get(baseIndex);

            ArrayList<Node> rel = new ArrayList<>();
            for (int i = 0; i < base.size(); i++) {
                Node r = base.getRelativeNode(i);
                rel.add(new Node(
                        r.getX() + rand.nextDouble(-30, 30),
                        r.getY() + rand.nextDouble(-30, 30)
                ));
            }

            Position newPos = new Position(rel);
            renormalize(newPos, newLinks, newNodes);
            newPositions.add(newPos);
        }

        // 6. Changer la taille d'un membre 25%
        else {
            int linkIndex = rand.nextInt(newLinks.size());
            Link l = newLinks.get(linkIndex);

            double factor = rand.nextDouble(0.8, 1.2);
            double newLength = l.getWantedLength() * factor;
            l.setWantedLength(newLength);

            // Mettre à jour les poses
            for (Position pos : newPositions) {
                int i1 = newNodes.indexOf(l.getNode1());
                int i2 = newNodes.indexOf(l.getNode2());

                Node r1 = pos.getRelativeNode(i1);
                Node r2 = pos.getRelativeNode(i2);

                double dx = r2.getX() - r1.getX();
                double dy = r2.getY() - r1.getY();
                double dist = Math.sqrt(dx*dx + dy*dy);

                if (dist > 0) {
                    double scale = newLength / dist;
                    r2.setX(r1.getX() + dx * scale);
                    r2.setY(r1.getY() + dy * scale);
                }
            }
        }

        Creature c = new Creature(newNodes, newLinks, newTimer, newPositions);
        return c;
    }



}
