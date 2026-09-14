package creature;

/**
 * Barre rigide (résolue par contrainte de position) entre deux nodes.
 *
 * <p>La longueur courante n'est pas stockée : elle est recalculée à la demande par
 * {@link #currentLength()}. Un champ {@code length} mis à jour à la main devient faux
 * dès que les nodes bougent, ce qui arrive à chaque frame.
 */
public class Link {

    private final Node node1;
    private final Node node2;
    private double wantedLength;

    /** Longueur au repos = distance actuelle entre les deux nodes. */
    public Link(Node node1, Node node2) {
        this(node1, node2, node1.distanceTo(node2));
    }

    public Link(Node node1, Node node2, double wantedLength) {
        if (node1 == node2) {
            throw new IllegalArgumentException("Un link doit relier deux nodes distincts");
        }
        if (wantedLength <= 0) {
            throw new IllegalArgumentException("La longueur voulue doit être strictement positive : " + wantedLength);
        }
        this.node1 = node1;
        this.node2 = node2;
        this.wantedLength = wantedLength;
    }

    public double currentLength() {
        return node1.distanceTo(node2);
    }

    /** Ramène les deux nodes à {@link #wantedLength}, en corrigeant moitié-moitié. */
    public void correctLength() {
        double dx = node2.getX() - node1.getX();
        double dy = node2.getY() - node1.getY();

        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist == 0) return; // éviter la division par zéro

        double diff = (dist - wantedLength) / dist;
        double offsetX = dx * diff * 0.5;
        double offsetY = dy * diff * 0.5;

        node1.translate(offsetX, offsetY);
        node2.translate(-offsetX, -offsetY);
    }

    public Node getNode1() { return node1; }
    public Node getNode2() { return node2; }

    public double getWantedLength() { return wantedLength; }

    public void setWantedLength(double wantedLength) {
        if (wantedLength <= 0) {
            throw new IllegalArgumentException("La longueur voulue doit être strictement positive : " + wantedLength);
        }
        this.wantedLength = wantedLength;
    }
}
