package edu.wit.comp1050.safeprompt;

import java.util.ArrayList;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class SafePromptApp extends Application {

    private static final String WORDS_FILE = "customwords.txt";

    private Advisor advisor = new Advisor();
    private ArrayList<Detection> detections = new ArrayList<>();

    private TextArea inputArea = new TextArea();
    private TextArea safeArea = new TextArea();
    private Label verdictLabel = new Label("Verdict:");
    private Label messageLabel = new Label();
    private VBox findingsBox = new VBox(5);
    private ListView<String> wordList = new ListView<>();
    private TextField wordField = new TextField();

    @Override
    public void start(Stage stage) {
        advisor.loadCustomWords(WORDS_FILE);
        wordList.getItems().addAll(advisor.getCustomWords());

        Button scanButton = new Button("Scan");
        scanButton.setOnAction(e -> handleScan());

        Button addButton = new Button("Add word");
        addButton.setOnAction(e -> handleAddWord());

        inputArea.setWrapText(true);
        safeArea.setWrapText(true);
        safeArea.setEditable(false);

        VBox left = new VBox(8,
                new Label("Your prompt"), inputArea, scanButton, messageLabel,
                verdictLabel, new Label("Findings (uncheck a false alarm)"), findingsBox,
                new Label("Safe prompt"), safeArea);
        left.setPadding(new Insets(12));

        VBox right = new VBox(8,
                new Label("My private words"), wordList, new HBox(5, wordField, addButton));
        right.setPadding(new Insets(12));

        BorderPane root = new BorderPane();
        root.setCenter(left);
        root.setRight(right);

        stage.setTitle("SafePrompt");
        stage.setScene(new Scene(root, 900, 650));
        stage.show();
    }

    //Scan button: find private info and show it.
    private void handleScan() {
        String text = inputArea.getText();
        if (text.trim().isEmpty()) {
            messageLabel.setText("Please enter a prompt to check.");
            return;
        }
        messageLabel.setText("");
        detections = advisor.scan(text);
        showFindings();
        updateResults();
    }

    // One checkbox per detection unchecking it marks a false alarm
    private void showFindings() {
        findingsBox.getChildren().clear();
        for (Detection d : detections) {
            CheckBox box = new CheckBox(d.toString());
            box.setMnemonicParsing(false);   // show "_" as written, so "API_KEY" isn't shown as "APIKEY"
            box.setSelected(true);
            box.setOnAction(e -> {
                d.setAccepted(box.isSelected());
                updateResults();
            });
            findingsBox.getChildren().add(box);
        }
    }

    //Shows the verdict and the safe prompt
    private void updateResults() {
        verdictLabel.setText("Verdict: " + advisor.getVerdict(detections));
        safeArea.setText(advisor.redact(inputArea.getText(), detections));
    }

    //Add word button: save a private word to the file
    private void handleAddWord() {
        String word = wordField.getText();
        if (advisor.addCustomWord(word)) {
            advisor.saveCustomWords(WORDS_FILE);
            wordList.getItems().add(word.trim());
            wordField.clear();
        } else {
            messageLabel.setText("That word is blank or already saved.");
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
