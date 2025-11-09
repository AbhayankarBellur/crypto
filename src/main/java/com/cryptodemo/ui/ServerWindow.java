package com.cryptodemo.ui;

import com.cryptodemo.crypto.CryptoEngine;
import com.cryptodemo.crypto.KeyManager;
import com.cryptodemo.crypto.Message;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * JavaFX window for the server application.
 * Displays server public key fingerprint and real-time decryption log.
 */
public class ServerWindow {
    private final KeyPair serverKeyPair;
    private VBox root;
    private TextField fingerprintField;
    private TextArea decryptionLog;
    private Label statusLabel;
    private ToggleButton revealKeysButton;
    private boolean developerMode = false;

    /**
     * Create a new ServerWindow.
     * @param serverKeyPair Server's keypair
     */
    public ServerWindow(KeyPair serverKeyPair) {
        this.serverKeyPair = serverKeyPair;
        initializeUI();
    }

    /**
     * Initialize the UI components.
     */
    private void initializeUI() {
        root = new VBox(10);
        root.setPadding(new Insets(15));
        root.setStyle("-fx-background-color: #f5f5f5;");

        // Title
        Label titleLabel = new Label("Encryption Demo - Server");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        // Status label
        statusLabel = new Label("🟢 Listening on localhost:5000");
        statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #008000;");

        // Server Public Key Section
        Label keyLabel = new Label("Server Public Key Fingerprint:");
        keyLabel.setStyle("-fx-font-weight: bold;");
        
        HBox keyBox = new HBox(10);
        fingerprintField = new TextField();
        fingerprintField.setEditable(false);
        fingerprintField.setText(KeyManager.getFingerprint(serverKeyPair.getPublic()));
        fingerprintField.setStyle("-fx-font-family: monospace; -fx-font-size: 14px;");
        
        Button copyButton = new Button("Copy to Clipboard");
        copyButton.setOnAction(e -> {
            String text = fingerprintField.getText();
            Clipboard clipboard = Clipboard.getSystemClipboard();
            ClipboardContent content = new ClipboardContent();
            content.putString(text);
            clipboard.setContent(content);
            String what = developerMode ? "Full key" : "Fingerprint";
            showMessage(what + " copied to clipboard!");
        });
        
        keyBox.getChildren().addAll(fingerprintField, copyButton);
        keyBox.setAlignment(Pos.CENTER_LEFT);

        // Developer Mode Toggle
        revealKeysButton = new ToggleButton("Reveal Full Keys");
        revealKeysButton.setOnAction(e -> {
            developerMode = revealKeysButton.isSelected();
            updateFingerprintDisplay();
        });

        // Decryption Log Section
        Label logLabel = new Label("Decryption Log:");
        logLabel.setStyle("-fx-font-weight: bold;");
        
        decryptionLog = new TextArea();
        decryptionLog.setEditable(false);
        decryptionLog.setWrapText(true);
        decryptionLog.setStyle("-fx-font-family: monospace; -fx-font-size: 12px;");
        decryptionLog.setPrefRowCount(15);
        VBox.setVgrow(decryptionLog, Priority.ALWAYS);
        
        decryptionLog.setText("[Waiting for encrypted messages...]\n");

        // Warning label
        Label warningLabel = new Label("⚠️ DEMO ONLY – NOT SECURE FOR PRODUCTION");
        warningLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #ff0000; -fx-font-weight: bold;");

        // Layout
        root.getChildren().addAll(
            titleLabel,
            statusLabel,
            new Separator(),
            keyLabel,
            keyBox,
            revealKeysButton,
            new Separator(),
            logLabel,
            decryptionLog,
            warningLabel
        );
    }

    /**
     * Update fingerprint display based on developer mode.
     */
    private void updateFingerprintDisplay() {
        PublicKey publicKey = serverKeyPair.getPublic();
        if (developerMode) {
            // Show full key as hex
            byte[] keyBytes = KeyManager.getPublicKeyBytes(publicKey);
            String fullKey = KeyManager.bytesToHex(keyBytes);
            fingerprintField.setText(fullKey);
        } else {
            // Show fingerprint only
            fingerprintField.setText(KeyManager.getFingerprint(publicKey));
        }
    }

    /**
     * Handle incoming encrypted message.
     * Decrypts and displays step-by-step process.
     * @param message Encrypted message to decrypt
     */
    public void handleMessage(Message message) {
        Platform.runLater(() -> {
            List<String> steps = new ArrayList<>();
            steps.add(getTimestamp() + " Received encrypted message...");
            steps.add("  Algorithm: " + message.getAlg());
            steps.add("  Timestamp: " + new java.util.Date(message.getTimestamp()).toString());
            
            try {
                steps.add("  Reconstructed ephemeral public key...");
                byte[] ephemeralPubBytes = java.util.Base64.getDecoder().decode(message.getEphemeralPub());
                PublicKey ephemeralPubKey = KeyManager.publicKeyFromBytes(ephemeralPubBytes);
                
                if (developerMode) {
                    String fullKey = KeyManager.bytesToHex(KeyManager.getPublicKeyBytes(ephemeralPubKey));
                    steps.add("    Ephemeral key (hex): " + fullKey);
                } else {
                    String fingerprint = KeyManager.getFingerprint(ephemeralPubKey);
                    steps.add("    Ephemeral key fingerprint: " + fingerprint);
                }
                
                steps.add("  Performed ECDH key agreement...");
                steps.add("    (Server private key + Client ephemeral public key → Shared secret)");
                
                steps.add("  Derived AES-256 key using HKDF-SHA256...");
                
                steps.add("  Decrypting with AES-256-GCM...");
                steps.add("    Nonce: " + message.getNonce().substring(0, Math.min(16, message.getNonce().length())) + "...");
                
                PrivateKey serverPrivate = serverKeyPair.getPrivate();
                String plaintext = CryptoEngine.decrypt(message, serverPrivate);
                
                steps.add("  ✓ Decryption successful!");
                steps.add("  Decrypted plaintext: " + plaintext);
                steps.add("  ✓ Authentication tag verified");
                
            } catch (SecurityException e) {
                steps.add("  ❌ Decryption failed!");
                steps.add("  Error: " + e.getMessage());
                if (e.getCause() instanceof javax.crypto.AEADBadTagException) {
                    steps.add("  ⚠️  Authentication tag verification failed - data may have been tampered with!");
                }
            } catch (Exception e) {
                steps.add("  ❌ Decryption failed!");
                steps.add("  Error: " + e.getMessage());
            }
            
            steps.add(""); // Empty line for spacing
            
            // Animate the log updates
            AnimationHelper.appendWithDelay(decryptionLog, steps, 350);
        });
    }

    /**
     * Get current timestamp formatted string.
     * @return Timestamp string
     */
    private String getTimestamp() {
        return "[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "]";
    }

    /**
     * Show a temporary message (tooltip style).
     * @param message Message to show
     */
    private void showMessage(String message) {
        // Simple implementation - could be enhanced with Tooltip or Alert
        System.out.println(message);
    }

    /**
     * Get the root VBox for this window.
     * @return Root VBox
     */
    public VBox getRoot() {
        return root;
    }

    /**
     * Update status label.
     * @param status Status text
     * @param isRunning true if server is running
     */
    public void updateStatus(String status, boolean isRunning) {
        Platform.runLater(() -> {
            statusLabel.setText(isRunning ? "🟢 " + status : "🔴 " + status);
            statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: " + 
                                (isRunning ? "#008000" : "#ff0000") + ";");
        });
    }
}

