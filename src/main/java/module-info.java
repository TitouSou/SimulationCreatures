module moteur {
    requires javafx.controls;
    requires javafx.fxml;


    opens moteur to javafx.fxml;
    exports moteur;
}