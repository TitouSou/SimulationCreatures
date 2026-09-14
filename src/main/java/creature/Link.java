package creature;

/**
 * Barre rigide (résolue par contrainte de position) entre deux nodes.
 *
 * <p>La longueur courante n'est pas stockée : elle est recalculée à la demande par
 * {@link #currentLength()}. Un champ {@code length} mis à jour à la main devient faux
 * dès que les nodes bougent, ce qui arrive à chaque frame.
 */
public class Link {

    /** Résistance de l'eau quand le link se déplace perpendiculairement à lui-même. */
    public static final double DEFAULT_NORMAL_DRAG = 1.0;

    /**
     * Résistance quand il glisse dans son propre axe. Vingt fois plus faible que la
     * résistance de face, comme un corps profilé : c'est ce rapport qui décide de
     * l'efficacité de la nage.
     */
    public static final double DEFAULT_TANGENTIAL_DRAG = 0.05;

    private final Node node1;
    private final Node node2;
    private double wantedLength;

    private double normalDrag = DEFAULT_NORMAL_DRAG;
    private double tangentialDrag = DEFAULT_TANGENTIAL_DRAG;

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

    /** Ramène les deux nodes à {@link #wantedLength}. */
    public void correctLength() {
        double dx = node2.getX() - node1.getX();
        double dy = node2.getY() - node1.getY();

        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist == 0) return; // éviter la division par zéro

        // répartition selon l'inverse des masses, pour ne pas déplacer le centre de masse
        double weightSum = node1.getInverseMass() + node2.getInverseMass();
        if (weightSum == 0) return;

        double diff = (dist - wantedLength) / dist;
        double offsetX = dx * diff;
        double offsetY = dy * diff;

        double share1 = node1.getInverseMass() / weightSum;
        double share2 = node2.getInverseMass() / weightSum;

        node1.translate(offsetX * share1, offsetY * share1);
        node2.translate(-offsetX * share2, -offsetY * share2);
    }

    /**
     * Traînée anisotrope du link, vu comme une palette.
     *
     * <p>C'est <b>le</b> mécanisme de propulsion. Avec une traînée isotrope, un cycle de
     * nage qui ramène la créature à sa forme de départ la ramène aussi à sa position de
     * départ : aucun déplacement net n'est possible (théorème de la coquille
     * Saint-Jacques). Il faut que l'eau résiste davantage dans une direction que dans
     * l'autre pour qu'un battement produise une poussée.
     *
     * <p>On décompose la vitesse du milieu du link en une composante le long du link et
     * une composante perpendiculaire, puis on applique à chacune une traînée quadratique
     * avec son propre coefficient. La force obtenue est répartie à parts égales sur les
     * deux extrémités.
     *
     * @param density densité du milieu
     */
    public void addDrag(double density) {
        double length = currentLength();
        if (length == 0) return;

        // repère local : tangente le long du link, normale à un quart de tour
        double tx = (node2.getX() - node1.getX()) / length;
        double ty = (node2.getY() - node1.getY()) / length;

        // vitesse du milieu du link
        double rvx = (node1.getVx() + node2.getVx()) * 0.5;
        double rvy = (node1.getVy() + node2.getVy()) * 0.5;

        double tangentialSpeed = rvx * tx + rvy * ty;
        double normalSpeed = -rvx * ty + rvy * tx;

        // la surface exposée est proportionnelle à la longueur du link
        double coefficient = 0.5 * density * length;
        double ft = -coefficient * tangentialDrag * Math.abs(tangentialSpeed) * tangentialSpeed;
        double fn = -coefficient * normalDrag * Math.abs(normalSpeed) * normalSpeed;

        // retour dans le repère monde
        double fx = ft * tx - fn * ty;
        double fy = ft * ty + fn * tx;

        node1.addDragForce(fx * 0.5, fy * 0.5);
        node2.addDragForce(fx * 0.5, fy * 0.5);
    }

    public Node getNode1() { return node1; }
    public Node getNode2() { return node2; }

    public double getNormalDrag() { return normalDrag; }
    public double getTangentialDrag() { return tangentialDrag; }

    /**
     * Règle l'anisotropie. Plus {@code normal} est grand devant {@code tangential},
     * plus la créature nage efficacement ; à valeurs égales, elle ne peut pas nager.
     */
    public void setDrag(double normal, double tangential) {
        if (normal < 0 || tangential < 0) {
            throw new IllegalArgumentException("Les coefficients de traînée ne peuvent pas être négatifs");
        }
        this.normalDrag = normal;
        this.tangentialDrag = tangential;
    }

    public double getWantedLength() { return wantedLength; }

    public void setWantedLength(double wantedLength) {
        if (wantedLength <= 0) {
            throw new IllegalArgumentException("La longueur voulue doit être strictement positive : " + wantedLength);
        }
        this.wantedLength = wantedLength;
    }
}
