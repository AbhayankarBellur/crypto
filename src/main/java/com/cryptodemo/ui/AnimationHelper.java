package com.cryptodemo.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.control.TextArea;
import javafx.util.Duration;

import java.util.List;

/**
 * Helper class for animating step-by-step log updates in TextArea.
 * Appends lines with configurable delays to show the process in real-time.
 */
public class AnimationHelper {
    
    /**
     * Append lines to TextArea with delay between each line.
     * Uses JavaFX Timeline for smooth animation on the JavaFX Application Thread.
     * 
     * @param textArea TextArea to append to
     * @param lines List of lines to append
     * @param delayMs Delay in milliseconds between each line (default: 400ms)
     */
    public static void appendWithDelay(TextArea textArea, List<String> lines, int delayMs) {
        if (textArea == null || lines == null || lines.isEmpty()) {
            return;
        }
        
        Timeline timeline = new Timeline();
        
        for (int i = 0; i < lines.size(); i++) {
            final int index = i;
            final String line = lines.get(index);
            
            Duration delay = Duration.millis(delayMs * index);
            KeyFrame keyFrame = new KeyFrame(delay, event -> {
                Platform.runLater(() -> {
                    textArea.appendText(line + "\n");
                    // Auto-scroll to bottom
                    textArea.setScrollTop(Double.MAX_VALUE);
                });
            });
            
            timeline.getKeyFrames().add(keyFrame);
        }
        
        timeline.play();
    }
    
    /**
     * Append lines to TextArea with default 400ms delay.
     * @param textArea TextArea to append to
     * @param lines List of lines to append
     */
    public static void appendWithDelay(TextArea textArea, List<String> lines) {
        appendWithDelay(textArea, lines, 400);
    }
    
    /**
     * Append a single line immediately (no delay).
     * @param textArea TextArea to append to
     * @param line Line to append
     */
    public static void appendImmediate(TextArea textArea, String line) {
        if (textArea == null || line == null) {
            return;
        }
        Platform.runLater(() -> {
            textArea.appendText(line + "\n");
            textArea.setScrollTop(Double.MAX_VALUE);
        });
    }
}








