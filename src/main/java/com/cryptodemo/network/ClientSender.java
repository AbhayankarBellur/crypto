package com.cryptodemo.network;

import com.cryptodemo.crypto.Message;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Base64;

/**
 * TCP client that sends encrypted messages to the server.
 */
public class ClientSender {
    private String serverHost;
    private int serverPort;

    /**
     * Create a new ClientSender.
     * @param serverHost Server hostname (e.g., "localhost")
     * @param serverPort Server port (e.g., 5000)
     */
    public ClientSender(String serverHost, int serverPort) {
        this.serverHost = serverHost;
        this.serverPort = serverPort;
    }

    /**
     * Send a message to the server.
     * @param message Message to send
     * @throws IOException If connection or send fails
     */
    public void sendMessage(Message message) throws IOException {
        sendMessage(message, false);
    }

    /**
     * Send a message to the server, optionally with tampering.
     * @param message Message to send
     * @param tamperWithMessage If true, modifies the ciphertext to test tamper detection
     * @throws IOException If connection or send fails
     */
    public void sendMessage(Message message, boolean tamperWithMessage) throws IOException {
        Message messageToSend = message;
        
        if (tamperWithMessage) {
            // Create a tampered version of the message
            messageToSend = tamperMessage(message);
        }
        
        try (Socket socket = new Socket(serverHost, serverPort);
             OutputStream outputStream = socket.getOutputStream();
             PrintWriter writer = new PrintWriter(outputStream, true)) {
            
            String jsonMessage = messageToSend.toJson();
            writer.println(jsonMessage);
        }
    }

    /**
     * Tamper with a message by modifying the ciphertext.
     * This simulates a man-in-the-middle attack.
     * @param original Original message
     * @return Tampered message (will fail authentication tag verification)
     */
    private Message tamperMessage(Message original) {
        // Decode Base64 ciphertext to bytes
        byte[] ciphertextBytes = Base64.getDecoder().decode(original.getCiphertext());
        
        // Modify the ciphertext bytes directly (flip bits in the first byte)
        // This corrupts the encrypted data, which will cause authentication tag verification to fail
        if (ciphertextBytes.length > 0) {
            // Flip the least significant bit of the first byte
            ciphertextBytes[0] = (byte) (ciphertextBytes[0] ^ 0x01);
        }
        
        // Re-encode to Base64
        String tamperedCiphertext = Base64.getEncoder().encodeToString(ciphertextBytes);
        
        // Return new message with tampered ciphertext
        // The tag remains unchanged, so it won't match the modified ciphertext
        return new Message(
            original.getEphemeralPub(),
            original.getNonce(),
            tamperedCiphertext,  // Tampered ciphertext
            original.getTag(),   // Original tag (won't match tampered data)
            original.getAlg(),
            original.getTimestamp()
        );
    }
}

