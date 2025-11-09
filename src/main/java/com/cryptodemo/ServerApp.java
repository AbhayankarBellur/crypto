package com.cryptodemo;

import com.cryptodemo.crypto.KeyManager;
import com.cryptodemo.network.ServerListener;
import com.cryptodemo.ui.ServerWindow;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.security.KeyPair;
import java.security.Security;

/**
 * Main entry point for the server application.
 * Sets up JavaFX window, generates server keypair, and starts TCP listener.
 */
public class ServerApp extends Application {
    private ServerListener serverListener;
    private ServerWindow serverWindow;
    private KeyPair serverKeyPair;

    @Override
    public void start(Stage primaryStage) {
        // Register BouncyCastle provider (must be done before any crypto operations)
        if (Security.getProvider("BC") == null) {
            Security.addProvider(new BouncyCastleProvider());
        }

        // Generate server keypair
        serverKeyPair = KeyManager.generateServerKeyPair();
        System.out.println("Server keypair generated");

        // Create ServerWindow
        serverWindow = new ServerWindow(serverKeyPair);

        // Create ServerListener with callback to handle messages
        serverListener = new ServerListener(serverKeyPair, message -> {
            // Handle message on JavaFX thread
            serverWindow.handleMessage(message);
        });

        // Start listening on port 5000
        serverListener.start(5000);
        serverWindow.updateStatus("Listening on localhost:5000", true);

        // Set up JavaFX window
        Scene scene = new Scene(serverWindow.getRoot(), 600, 700);
        primaryStage.setTitle("Encryption Demo - Server");
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(e -> {
            shutdown();
        });
        primaryStage.show();
    }

    /**
     * Shutdown server and cleanup resources.
     */
    private void shutdown() {
        if (serverListener != null) {
            serverListener.stop();
        }
        Platform.exit();
    }

    /**
     * Main method to launch the application.
     * @param args Command line arguments
     */
    public static void main(String[] args) {
        // Register BouncyCastle provider before launching JavaFX
        if (Security.getProvider("BC") == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        launch(args);
    }
}

