module moteur {
    requires javafx.controls;
    requires javafx.fxml;


    opens moteur to javafx.fxml;
    exports moteur;
    exports creature;
    opens creature to javafx.fxml;
}