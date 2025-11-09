package com.cryptodemo.ui;

import com.cryptodemo.crypto.CryptoEngine;
import com.cryptodemo.crypto.KeyManager;
import com.cryptodemo.crypto.Message;
import com.cryptodemo.network.ClientSender;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.layout.*;

import java.security.KeyPair;
import java.security.PublicKey;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * JavaFX window for the client application.
 * Allows user to input server fingerprint, enter message, encrypt and send.
 */
public class ClientWindow {
    private VBox root;
    private TextField serverFingerprintField;
    private TextField messageField;
    private TextArea encryptionLog;
    private Button encryptSendButton;
    private Button testTamperingButton;
    private ToggleButton revealKeysButton;
    private PublicKey serverPublicKey;
    private boolean developerMode = false;
    
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 5000;

    /**
     * Create a new ClientWindow.
     * @param serverPublicKey Server's public key (for demo, can be null if user will paste fingerprint)
     */
    public ClientWindow(PublicKey serverPublicKey) {
        this.serverPublicKey = serverPublicKey;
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
        Label titleLabel = new Label("Encryption Demo - Client");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        // Status label
        Label statusLabel = new Label("Connecting to localhost:5000");
        statusLabel.setStyle("-fx-font-size: 12px;");

        // Server Public Key Section
        Label keyLabel = new Label("Server Public Key Fingerprint:");
        keyLabel.setStyle("-fx-font-weight: bold;");
        
        HBox keyBox = new HBox(10);
        serverFingerprintField = new TextField();
        serverFingerprintField.setPromptText("Paste server fingerprint here");
        serverFingerprintField.setStyle("-fx-font-family: monospace; -fx-font-size: 14px;");
        
        Button loadButton = new Button("Load from Clipboard");
        loadButton.setOnAction(e -> {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            if (clipboard.hasString()) {
                String clipboardText = clipboard.getString().trim();
                serverFingerprintField.setText(clipboardText);
                updateServerPublicKey();
            }
        });
        
        // Add listener to update key when field changes in developer mode
        serverFingerprintField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (developerMode && newVal != null && newVal.trim().length() == 64) {
                updateServerPublicKey();
            }
        });
        
        keyBox.getChildren().addAll(serverFingerprintField, loadButton);
        keyBox.setAlignment(Pos.CENTER_LEFT);

        // Developer Mode Toggle
        revealKeysButton = new ToggleButton("Reveal Full Keys");
        revealKeysButton.setOnAction(e -> {
            developerMode = revealKeysButton.isSelected();
            if (developerMode) {
                serverFingerprintField.setPromptText("Paste full 64-char hex key here");
                if (serverPublicKey != null) {
                    // Show full key
                    String fullKey = KeyManager.bytesToHex(KeyManager.getPublicKeyBytes(serverPublicKey));
                    serverFingerprintField.setText(fullKey);
                }
            } else {
                serverFingerprintField.setPromptText("Paste server fingerprint here");
                if (serverPublicKey != null) {
                    serverFingerprintField.setText(KeyManager.getFingerprint(serverPublicKey));
                }
            }
            updateServerPublicKey();
        });

        // Message Input Section
        Label messageLabel = new Label("Enter numeric message:");
        messageLabel.setStyle("-fx-font-weight: bold;");
        
        HBox messageBox = new HBox(10);
        messageField = new TextField();
        messageField.setPromptText("Enter a number (e.g., 42)");
        messageField.setStyle("-fx-font-size: 14px;");
        
        encryptSendButton = new Button("Encrypt & Send");
        encryptSendButton.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        encryptSendButton.setOnAction(e -> handleEncryptAndSend());
        
        testTamperingButton = new Button("🔒 Test Tampering");
        testTamperingButton.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #ff0000;");
        testTamperingButton.setOnAction(e -> handleTestTampering());
        
        messageBox.getChildren().addAll(messageField, encryptSendButton, testTamperingButton);
        messageBox.setAlignment(Pos.CENTER_LEFT);

        // Encryption Log Section
        Label logLabel = new Label("Encryption Log:");
        logLabel.setStyle("-fx-font-weight: bold;");
        
        encryptionLog = new TextArea();
        encryptionLog.setEditable(false);
        encryptionLog.setWrapText(true);
        encryptionLog.setStyle("-fx-font-family: monospace; -fx-font-size: 12px;");
        encryptionLog.setPrefRowCount(15);
        VBox.setVgrow(encryptionLog, Priority.ALWAYS);
        
        encryptionLog.setText("[Ready to encrypt and send messages...]\n");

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
            messageLabel,
            messageBox,
            new Separator(),
            logLabel,
            encryptionLog,
            warningLabel
        );

        // If server public key provided, set fingerprint field
        if (serverPublicKey != null) {
            serverFingerprintField.setText(KeyManager.getFingerprint(serverPublicKey));
            updateServerPublicKey();
        }

        // Allow Enter key to trigger encrypt & send
        messageField.setOnAction(e -> handleEncryptAndSend());
    }

    /**
     * Update server public key from fingerprint/key field.
     * In developer mode, expects full 64-char hex key.
     * In normal mode, expects 16-char fingerprint (key must be set via constructor).
     */
    private void updateServerPublicKey() {
        String input = serverFingerprintField.getText().trim();
        if (developerMode && input.length() == 64) {
            // Try to load full key from hex
            try {
                byte[] keyBytes = KeyManager.hexToBytes(input);
                serverPublicKey = KeyManager.publicKeyFromBytes(keyBytes);
                encryptionLog.appendText("[Server public key loaded from hex]\n");
            } catch (Exception e) {
                encryptionLog.appendText("[Error loading key: " + e.getMessage() + "]\n");
            }
        }
        // In normal mode, we can't reconstruct key from fingerprint
        // The key should be provided via constructor or setServerPublicKey()
    }

    /**
     * Handle encrypt and send button click.
     */
    private void handleEncryptAndSend() {
        String plaintext = messageField.getText().trim();
        
        // Validate input is numeric
        if (!plaintext.matches("^-?\\d+$")) {
            showError("Please enter a valid numeric value");
            return;
        }

        // Check if server public key is available
        if (serverPublicKey == null) {
            if (!developerMode) {
                showError("Please enable 'Reveal Full Keys' mode and paste the server's full public key (64 hex characters)");
                return;
            }
            String input = serverFingerprintField.getText().trim();
            if (input.length() != 64) {
                showError("Please enter the server's full public key (64 hex characters) in developer mode, or paste the fingerprint and enable developer mode");
                return;
            }
            // Try to load the key
            try {
                byte[] keyBytes = KeyManager.hexToBytes(input);
                serverPublicKey = KeyManager.publicKeyFromBytes(keyBytes);
            } catch (Exception e) {
                showError("Failed to load server public key: " + e.getMessage());
                return;
            }
        }

        // Clear previous log
        encryptionLog.clear();

        // Disable buttons during encryption
        encryptSendButton.setDisable(true);
        testTamperingButton.setDisable(true);

        // Run encryption in background thread
        new Thread(() -> {
            try {
                List<String> steps = new ArrayList<>();
                steps.add(getTimestamp() + " Starting encryption process...");
                steps.add("");
                
                // Step 1: Generate ephemeral keypair
                steps.add("1. Generating ephemeral keypair (X25519)...");
                KeyPair ephemeralKeyPair = KeyManager.generateEphemeralKeyPair();
                String ephemeralFingerprint = KeyManager.getFingerprint(ephemeralKeyPair.getPublic());
                if (developerMode) {
                    String fullKey = KeyManager.bytesToHex(KeyManager.getPublicKeyBytes(ephemeralKeyPair.getPublic()));
                    steps.add("   Ephemeral public key (hex): " + fullKey);
                    String privateKeyHex = KeyManager.bytesToHex(ephemeralKeyPair.getPrivate().getEncoded());
                    steps.add("   Ephemeral private key (hex): " + privateKeyHex.substring(0, Math.min(64, privateKeyHex.length())) + "...");
                } else {
                    steps.add("   Ephemeral key fingerprint: " + ephemeralFingerprint);
                }
                
                // Step 2: Perform ECDH
                steps.add("");
                steps.add("2. Performing ECDH key agreement...");
                steps.add("   (Ephemeral private key + Server public key → Shared secret)");
                if (developerMode && serverPublicKey != null) {
                    String serverKeyHex = KeyManager.bytesToHex(KeyManager.getPublicKeyBytes(serverPublicKey));
                    steps.add("   Server public key (hex): " + serverKeyHex);
                }
                
                // Step 3: Encrypt
                steps.add("");
                steps.add("3. Deriving AES-256 key using HKDF-SHA256...");
                steps.add("4. Encrypting plaintext with AES-256-GCM...");
                steps.add("   Plaintext: " + plaintext);
                
                Message encryptedMessage = CryptoEngine.encrypt(plaintext, ephemeralKeyPair, serverPublicKey);
                
                if (developerMode) {
                    steps.add("   Nonce (hex): " + KeyManager.bytesToHex(java.util.Base64.getDecoder().decode(encryptedMessage.getNonce())));
                    String ciphertextPreview = encryptedMessage.getCiphertext().substring(0, Math.min(32, encryptedMessage.getCiphertext().length()));
                    steps.add("   Ciphertext (Base64 preview): " + ciphertextPreview + "...");
                    String tagPreview = encryptedMessage.getTag().substring(0, Math.min(16, encryptedMessage.getTag().length()));
                    steps.add("   Auth tag (Base64 preview): " + tagPreview + "...");
                } else {
                    steps.add("   Generated 12-byte nonce");
                    steps.add("   Ciphertext length: " + encryptedMessage.getCiphertext().length() + " bytes (Base64)");
                    steps.add("   Auth tag length: 16 bytes");
                }
                
                // Step 4: Send
                steps.add("");
                steps.add("5. Sending encrypted message to server...");
                
                ClientSender sender = new ClientSender(SERVER_HOST, SERVER_PORT);
                sender.sendMessage(encryptedMessage);
                
                steps.add("   ✓ Message sent successfully!");
                steps.add("");
                steps.add(getTimestamp() + " ✓ Complete! Check server window for decryption.");
                
                // Animate the log updates
                AnimationHelper.appendWithDelay(encryptionLog, steps, 350);
                
            } catch (Exception e) {
                List<String> errorSteps = new ArrayList<>();
                errorSteps.add("");
                errorSteps.add("❌ Encryption/Send failed!");
                errorSteps.add("Error: " + e.getMessage());
                e.printStackTrace();
                AnimationHelper.appendWithDelay(encryptionLog, errorSteps, 300);
            } finally {
                Platform.runLater(() -> {
                    encryptSendButton.setDisable(false);
                    testTamperingButton.setDisable(false);
                });
            }
        }).start();
    }

    /**
     * Handle test tampering button click.
     * Encrypts normally but modifies the message before sending to test tamper detection.
     */
    private void handleTestTampering() {
        String plaintext = messageField.getText().trim();
        
        // Validate input is numeric
        if (!plaintext.matches("^-?\\d+$")) {
            showError("Please enter a valid numeric value");
            return;
        }

        // Check if server public key is available
        if (serverPublicKey == null) {
            if (!developerMode) {
                showError("Please enable 'Reveal Full Keys' mode and paste the server's full public key (64 hex characters)");
                return;
            }
            String input = serverFingerprintField.getText().trim();
            if (input.length() != 64) {
                showError("Please enter the server's full public key (64 hex characters) in developer mode, or paste the fingerprint and enable developer mode");
                return;
            }
            try {
                byte[] keyBytes = KeyManager.hexToBytes(input);
                serverPublicKey = KeyManager.publicKeyFromBytes(keyBytes);
            } catch (Exception e) {
                showError("Failed to load server public key: " + e.getMessage());
                return;
            }
        }

        // Clear previous log
        encryptionLog.clear();

        // Disable buttons during encryption
        encryptSendButton.setDisable(true);
        testTamperingButton.setDisable(true);

        // Run encryption in background thread
        new Thread(() -> {
            try {
                List<String> steps = new ArrayList<>();
                steps.add(getTimestamp() + " 🔒 Testing Tamper Detection...");
                steps.add("⚠️  This will intentionally modify the message to test security!");
                steps.add("");
                
                // Step 1: Generate ephemeral keypair
                steps.add("1. Generating ephemeral keypair (X25519)...");
                KeyPair ephemeralKeyPair = KeyManager.generateEphemeralKeyPair();
                String ephemeralFingerprint = KeyManager.getFingerprint(ephemeralKeyPair.getPublic());
                if (developerMode) {
                    String fullKey = KeyManager.bytesToHex(KeyManager.getPublicKeyBytes(ephemeralKeyPair.getPublic()));
                    steps.add("   Ephemeral public key (hex): " + fullKey);
                } else {
                    steps.add("   Ephemeral key fingerprint: " + ephemeralFingerprint);
                }
                
                // Step 2: Perform ECDH
                steps.add("");
                steps.add("2. Performing ECDH key agreement...");
                
                // Step 3: Encrypt
                steps.add("");
                steps.add("3. Deriving AES-256 key using HKDF-SHA256...");
                steps.add("4. Encrypting plaintext with AES-256-GCM...");
                steps.add("   Plaintext: " + plaintext);
                
                Message encryptedMessage = CryptoEngine.encrypt(plaintext, ephemeralKeyPair, serverPublicKey);
                
                steps.add("   Generated encrypted message");
                steps.add("");
                steps.add("5. ⚠️  TAMPERING: Modifying ciphertext (simulating man-in-the-middle attack)...");
                steps.add("   Modified ciphertext will cause authentication tag verification to fail");
                
                // Step 4: Send with tampering
                steps.add("");
                steps.add("6. Sending TAMPERED message to server...");
                
                ClientSender sender = new ClientSender(SERVER_HOST, SERVER_PORT);
                sender.sendMessage(encryptedMessage, true); // true = tamper with message
                
                steps.add("   ✓ Tampered message sent!");
                steps.add("");
                steps.add(getTimestamp() + " ⚠️  Check server window - decryption should FAIL with tamper detection!");
                steps.add("   Server should show: 'Authentication tag verification failed'");
                
                // Animate the log updates
                AnimationHelper.appendWithDelay(encryptionLog, steps, 350);
                
            } catch (Exception e) {
                List<String> errorSteps = new ArrayList<>();
                errorSteps.add("");
                errorSteps.add("❌ Test Tampering failed!");
                errorSteps.add("Error: " + e.getMessage());
                e.printStackTrace();
                AnimationHelper.appendWithDelay(encryptionLog, errorSteps, 300);
            } finally {
                Platform.runLater(() -> {
                    encryptSendButton.setDisable(false);
                    testTamperingButton.setDisable(false);
                });
            }
        }).start();
    }

    /**
     * Get current timestamp formatted string.
     * @return Timestamp string
     */
    private String getTimestamp() {
        return "[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "]";
    }

    /**
     * Show error message.
     * @param message Error message
     */
    private void showError(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    /**
     * Set server public key.
     * @param serverPublicKey Server's public key
     */
    public void setServerPublicKey(PublicKey serverPublicKey) {
        this.serverPublicKey = serverPublicKey;
        if (serverPublicKey != null) {
            Platform.runLater(() -> {
                serverFingerprintField.setText(KeyManager.getFingerprint(serverPublicKey));
            });
        }
    }

    /**
     * Get the root VBox for this window.
     * @return Root VBox
     */
    public VBox getRoot() {
        return root;
    }
}

