# Exercise Timer & Fitness Tracker

A JavaFX desktop application designed to help users manage their workout routines by providing a countdown timer with an alarm and an exercise logging system with calorie tracking.

## Features

- **Countdown Timer**: Set custom durations for your exercises.
- **Audible Alarm**: Plays a tone and shows a notification when the timer expires.
- **Exercise Logging**: Log your exercises, including repetitions or duration.
- **Calorie Calculation**: Automatically estimates calories burned based on the exercise type and count.
- **History Tracking**: View a log of today's activities and a summary of daily total calories.
- **Persistence**: Exercise logs are saved to `exercise_logs.txt` so you can keep track of your progress over time.

## Supported Exercises

- Jumping Jacks
- Push Ups
- Bodyweight Squats
- Glute Bridges
- Mountain Climbers
- High Knees
- Leg Ups
- Crunches
- Plank (Seconds)
- Hip Stretch (Seconds)

## Getting Started

### Prerequisites

- Java Development Kit (JDK) 21 or higher.
- Apache Maven.

### Build and Run

1. **Clone the repository** (if applicable).
2. **Build the project** using Maven:
   ```bash
   mvn clean install
   ```
3. **Run the application**:
   ```bash
   mvn javafx:run
   ```

## Project Structure

- `src/main/java/org/example/demo/Controller.java`: Main logic and JavaFX application entry point.
- `src/main/java/org/example/demo/Launcher.java`: Main class to launch the application.
- `src/main/resources/org/example/demo/view.fxml`: UI layout definition.
- `src/main/resources/org/example/demo/styles.css`: UI styling.
- `pom.xml`: Maven configuration and dependencies.
- `exercise_logs.txt`: Local file where exercise logs are stored.
