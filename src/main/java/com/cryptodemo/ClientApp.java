package com.cryptodemo;

import com.cryptodemo.ui.ClientWindow;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.security.PublicKey;
import java.security.Security;

/**
 * Main entry point for the client application.
 * Sets up JavaFX window for encryption and message sending.
 */
public class ClientApp extends Application {
    private ClientWindow clientWindow;
    private PublicKey serverPublicKey;

    @Override
    public void start(Stage primaryStage) {
        // Register BouncyCastle provider (must be done before any crypto operations)
        if (Security.getProvider("BC") == null) {
            Security.addProvider(new BouncyCastleProvider());
        }

        // For demo purposes, server public key can be provided via command line args
        // or user will paste fingerprint. In a real implementation, this would come
        // from a secure key exchange or certificate.
        // For now, we'll allow the user to input it via the UI
        
        // Create ClientWindow
        clientWindow = new ClientWindow(serverPublicKey);

        // Set up JavaFX window
        Scene scene = new Scene(clientWindow.getRoot(), 600, 700);
        primaryStage.setTitle("Encryption Demo - Client");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    /**
     * Main method to launch the application.
     * @param args Command line arguments (optional: server public key fingerprint)
     */
    public static void main(String[] args) {
        // Register BouncyCastle provider before launching JavaFX
        if (Security.getProvider("BC") == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        launch(args);
    }
}

