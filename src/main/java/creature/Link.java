package creature;

public class Link {
    private Node node1;
    private Node node2;
    private double length;
    private double wantedLength;

    public Link(Node node1, Node node2, double wantedLength) {
        this.node1 = node1;
        this.node2 = node2;
        this.wantedLength = wantedLength;
        double x = Math.abs(node1.getX() - node2.getX());
        double y = Math.abs(node1.getY() - node2.getY());
        this.length = Math.sqrt(x * x + y * y);
    }

    public Link(Node node1, Node node2) {
        this.node1 = node1;
        this.node2 = node2;
        this.wantedLength = 100;
        double x = Math.abs(node1.getX() - node2.getX());
        double y = Math.abs(node1.getY() - node2.getY());
        this.length = Math.sqrt(x * x + y * y);
        correctLength();
    }

    public void correctLength() {
        double dx = node2.getX() - node1.getX();
        double dy = node2.getY() - node1.getY();

        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist == 0) return; // éviter division par zéro

        double diff = (dist - wantedLength) / dist;

        // Correction appliquée à chaque node (moitié-moitié)
        double offsetX = dx * diff * 0.5;
        double offsetY = dy * diff * 0.5;

        // Déplacer node1 dans un sens
        node1.setX(node1.getX() + offsetX);
        node1.setY(node1.getY() + offsetY);

        // Déplacer node2 dans l'autre sens
        node2.setX(node2.getX() - offsetX);
        node2.setY(node2.getY() - offsetY);
    }


    public Node getNode1() {return node1;}
    public Node getNode2() {return node2;}

    public double getLength() {return length;}

    public double getWantedLength() {return wantedLength;}

    public void setWantedLength(double wantedLength) {
        this.wantedLength = wantedLength;
    }
}
