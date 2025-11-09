package com.cryptodemo.network;

import com.cryptodemo.crypto.Message;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.KeyPair;
import java.util.function.Consumer;

/**
 * TCP server listener that accepts encrypted messages from clients.
 * Runs on localhost:5000 by default.
 */
public class ServerListener {
    private ServerSocket serverSocket;
    private KeyPair serverKeyPair;
    private Consumer<Message> onMessageReceived;
    private Thread listenerThread;
    private volatile boolean running = false;

    /**
     * Create a new ServerListener.
     * @param serverKeyPair Server's keypair for decryption
     * @param onMessageReceived Callback invoked when a message is received
     */
    public ServerListener(KeyPair serverKeyPair, Consumer<Message> onMessageReceived) {
        this.serverKeyPair = serverKeyPair;
        this.onMessageReceived = onMessageReceived;
    }

    /**
     * Start listening on the specified port.
     * Runs in a background thread.
     * @param port Port to listen on (default: 5000)
     */
    public void start(int port) {
        if (running) {
            return; // Already running
        }

        running = true;
        listenerThread = new Thread(() -> {
            try {
                serverSocket = new ServerSocket(port);
                System.out.println("Server listening on localhost:" + port);
                
                while (running) {
                    try {
                        Socket clientSocket = serverSocket.accept();
                        handleClient(clientSocket);
                    } catch (IOException e) {
                        if (running) {
                            System.err.println("Error accepting client connection: " + e.getMessage());
                        }
                    }
                }
            } catch (IOException e) {
                System.err.println("Failed to start server on port " + port + ": " + e.getMessage());
            }
        });
        
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    /**
     * Handle a client connection.
     * Reads JSON message, parses it, and invokes callback.
     * @param clientSocket Client socket connection
     */
    private void handleClient(Socket clientSocket) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream()))) {
            
            // Read the entire JSON message (assumes single line or terminated by newline)
            StringBuilder jsonBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonBuilder.append(line);
                // Check if we have complete JSON (simple heuristic: balanced braces)
                String json = jsonBuilder.toString();
                if (isCompleteJson(json)) {
                    break;
                }
            }
            
            String jsonMessage = jsonBuilder.toString();
            if (jsonMessage.trim().isEmpty()) {
                return;
            }
            
            // Parse JSON to Message
            Message message = Message.fromJson(jsonMessage);
            
            // Invoke callback
            if (onMessageReceived != null) {
                onMessageReceived.accept(message);
            }
        } catch (IOException e) {
            System.err.println("Error reading from client: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Error parsing message: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                // Ignore close errors
            }
        }
    }

    /**
     * Simple heuristic to check if JSON string is complete.
     * @param json JSON string to check
     * @return true if JSON appears complete
     */
    private boolean isCompleteJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            return false;
        }
        int openBraces = 0;
        for (char c : json.toCharArray()) {
            if (c == '{') openBraces++;
            else if (c == '}') openBraces--;
        }
        return openBraces == 0 && json.trim().length() > 0;
    }

    /**
     * Stop the server listener.
     */
    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing server socket: " + e.getMessage());
        }
        
        if (listenerThread != null) {
            try {
                listenerThread.join(1000); // Wait up to 1 second for thread to finish
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Check if the server is currently running.
     * @return true if server is running
     */
    public boolean isRunning() {
        return running && serverSocket != null && !serverSocket.isClosed();
    }
}








