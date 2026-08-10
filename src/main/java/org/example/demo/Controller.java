package org.example.demo;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.Duration;

import java.awt.Toolkit;
import java.io.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

public class Controller extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(Controller.class.getResource("view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 934, 488);
        stage.setTitle("Exercise Logger");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }

    @FXML private ChoiceBox<String> cbExercise;
    @FXML private TextField txtCount;
    @FXML private Label lblTimer;

    // Current Session Table
    @FXML private TableView<ExerciseLog> tableCurrent;
    @FXML private TableColumn<ExerciseLog, String> colTime;
    @FXML private TableColumn<ExerciseLog, String> colExercise;
    @FXML private TableColumn<ExerciseLog, String> colCount;
    @FXML private TableColumn<ExerciseLog, String> colCaloriesCurrent;

    // History Table
    @FXML private TableView<DailySummary> tableHistory;
    @FXML private TableColumn<DailySummary, String> colDate;
    @FXML private TableColumn<DailySummary, String> colTotalCalories;

    private ObservableList<ExerciseLog> currentLogs = FXCollections.observableArrayList();
    private ObservableList<DailySummary> historyLogs = FXCollections.observableArrayList();

    private Timeline timeline;
    private int secondsRemaining = 1800; // 30 minutes in seconds
    private double dailyTotalCalories = 0.0;

    @FXML
    public void initialize() {
        // Setup dropdown options
        cbExercise.setItems(FXCollections.observableArrayList(
                "Jumping Jacks",
                "Glute Bridges",
                "Plank (Seconds)",
                "Bodyweight Squats",
                "Mountain Climbers",
                "High Knees",
                "Hip Stretch (Seconds)",
                "Push Ups",
                "Crunches",
                "Leg Ups"
        ));
        cbExercise.getSelectionModel().selectFirst();

        // Bind Table Columns to Data Models
        colTime.setCellValueFactory(cellData -> cellData.getValue().timeProperty());
        colExercise.setCellValueFactory(cellData -> cellData.getValue().exerciseProperty());
        colCount.setCellValueFactory(cellData -> cellData.getValue().countProperty());
        colCaloriesCurrent.setCellValueFactory(cellData -> cellData.getValue().caloriesProperty());
        tableCurrent.setItems(currentLogs);

        colDate.setCellValueFactory(cellData -> cellData.getValue().dateProperty());
        colTotalCalories.setCellValueFactory(cellData -> cellData.getValue().totalCaloriesProperty());
        tableHistory.setItems(historyLogs);

        // Setup Timer
        setupTimer();

        // LOAD SAVED LOGS ON STARTUP
        loadLogsFromFile();
    }

    private void setupTimer() {
        timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            secondsRemaining--;

            // When it hits zero, trigger the alarm and reset immediately without stopping
            if (secondsRemaining <= 0) {
                triggerAlarm();
                secondsRemaining = 1800; // Reset to 30 mins
            }

            int minutes = secondsRemaining / 60;
            int seconds = secondsRemaining % 60;
            lblTimer.setText(String.format("%02d:%02d", minutes, seconds));
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
    }

    private void loadLogsFromFile() {
        File file = new File("exercise_logs.txt");
        if (!file.exists()) {
            return; // No logs saved yet, do nothing
        }

        // Regex pattern to match your exact save format:
        // [2026-07-15 10:30:00] Glute Bridges - Count: 15 | Calories: 4.50
        Pattern pattern = Pattern.compile("\\[(\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}:\\d{2})\\] (.*?) - Count: (\\d+) \\| Calories: ([0-9.]+)");

        Map<String, Double> dailyTotals = new HashMap<>();
        String today = LocalDate.now().toString();

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                Matcher matcher = pattern.matcher(line);
                if (matcher.matches()) {
                    String date = matcher.group(1);
                    String time = matcher.group(2);
                    String exercise = matcher.group(3);
                    String count = matcher.group(4);
                    String caloriesStr = matcher.group(5);
                    double calories = Double.parseDouble(caloriesStr);

                    // Add individual entry to the current session logs table
                    currentLogs.add(new ExerciseLog(time, exercise, count, caloriesStr));

                    // Aggregate calories for the history table
                    dailyTotals.put(date, dailyTotals.getOrDefault(date, 0.0) + calories);
                }
            }

            // Populate the history table with aggregated daily totals
            for (Map.Entry<String, Double> entry : dailyTotals.entrySet()) {
                updateHistoryTable(entry.getKey(), entry.getValue());
            }

            // Restore today's total calories so subsequent adds don't overwrite the total
            if (dailyTotals.containsKey(today)) {
                dailyTotalCalories = dailyTotals.get(today);
            }

        } catch (IOException | NumberFormatException e) {
            System.err.println("Failed to load logs from file: " + e.getMessage());
        }
    }

    @FXML
    void startTimer(ActionEvent event) {
        timeline.play();
    }

    @FXML
    void stopTimer(ActionEvent event) {
        timeline.stop();
    }

    private void triggerAlarm() {
        // Run the loud siren in a background thread so it doesn't freeze your UI
        new Thread(() -> {
            try {
                float sampleRate = 44100f;
                AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
                SourceDataLine line = AudioSystem.getSourceDataLine(format);
                line.open(format);
                line.start();

                // Siren effect: 5 loops of alternating high and low piercing pitches
                for (int i = 0; i < 5; i++) {
                    playTone(line, 2500, 300, sampleRate); // High pitch (2500 Hz for 300ms)
                    playTone(line, 1500, 300, sampleRate); // Low pitch (1500 Hz for 300ms)
                }

                line.drain();
                line.close();
            } catch (Exception e) {
                System.err.println("Audio error: " + e.getMessage());
            }
        }).start();
    }

    private void playTone(SourceDataLine line, int frequency, int durationMs, float sampleRate) {
        int length = (int) (sampleRate * durationMs / 1000.0);
        byte[] buffer = new byte[length];
        for (int i = 0; i < length; i++) {
            double angle = i / (sampleRate / frequency) * 2.0 * Math.PI;
            buffer[i] = (byte) (Math.sin(angle) * 127.0); // 127 is maximum volume for 8-bit audio
        }
        line.write(buffer, 0, buffer.length);
    }


    @FXML
    void addLog(ActionEvent event) {
        try {
            String exercise = cbExercise.getValue();
            int count = Integer.parseInt(txtCount.getText());
            double caloriesBurned = calculateCalories(exercise, count);

            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            String date = LocalDate.now().toString();

            // Add to Table
            currentLogs.add(new ExerciseLog(time, exercise, String.valueOf(count), String.format("%.2f", caloriesBurned)));

            // Update Daily Total
            dailyTotalCalories += caloriesBurned;
            updateHistoryTable(date, dailyTotalCalories);

            // Save to Text File
            saveToFile(date, time, exercise, count, caloriesBurned);

            txtCount.clear();

        } catch (NumberFormatException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Please enter a valid number for Count.");
            alert.show();
        }
    }

    private double calculateCalories(String exercise, int count) {
        // Base calorie estimations per rep or per second
        return switch (exercise) {
            case "Jumping Jacks" -> count * 0.20;
            case "Push Ups" -> count * 0.35;
            case "Bodyweight Squats" -> count * 0.32;
            case "Glute Bridges" -> count * 0.30;
            case "Mountain Climbers" -> count * 0.15;
            case "High Knees" -> count * 0.12;
            case "Leg Ups" -> count * 0.25;
            case "Crunches" -> count * 0.20;
            case "Plank (Seconds)", "Hip Stretch (Seconds)" -> count * 0.05;
            default -> 0.0;
        };
    }

    private void updateHistoryTable(String date, double totalCal) {
        historyLogs.removeIf(summary -> summary.getDate().equals(date));
        historyLogs.add(new DailySummary(date, String.format("%.2f", totalCal)));
    }

    private void saveToFile(String date, String time, String exercise, int count, double calories) {
        String logEntry = String.format("[%s %s] %s - Count: %d | Calories: %.2f\n", date, time, exercise, count, calories);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("exercise_logs.txt", true))) {
            writer.write(logEntry);
        } catch (IOException e) {
            System.err.println("Failed to write log to file: " + e.getMessage());
        }
    }

    // --- Inner Classes for TableView Data Models ---

    public static class ExerciseLog {
        private final SimpleStringProperty time, exercise, count, calories;

        public ExerciseLog(String time, String exercise, String count, String calories) {
            this.time = new SimpleStringProperty(time);
            this.exercise = new SimpleStringProperty(exercise);
            this.count = new SimpleStringProperty(count);
            this.calories = new SimpleStringProperty(calories);
        }

        public String getTime() { return time.get(); }
        public String getExercise() { return exercise.get(); }
        public String getCount() { return count.get(); }
        public String getCalories() { return calories.get(); }

        public SimpleStringProperty timeProperty() { return time; }
        public SimpleStringProperty exerciseProperty() { return exercise; }
        public SimpleStringProperty countProperty() { return count; }
        public SimpleStringProperty caloriesProperty() { return calories; }
    }

    public static class DailySummary {
        private final SimpleStringProperty date, totalCalories;

        public DailySummary(String date, String totalCalories) {
            this.date = new SimpleStringProperty(date);
            this.totalCalories = new SimpleStringProperty(totalCalories);
        }

        public String getDate() { return date.get(); }
        public SimpleStringProperty dateProperty() { return date; }
        public String getTotalCalories() { return totalCalories.get(); }
        public SimpleStringProperty totalCaloriesProperty() { return totalCalories; }
    }
}