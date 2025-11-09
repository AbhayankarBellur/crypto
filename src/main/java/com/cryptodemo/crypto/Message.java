package com.cryptodemo.crypto;

import com.google.gson.Gson;

/**
 * Message format for encrypted data transmission.
 * Contains all fields necessary for ECDH + AES-GCM decryption.
 */
public class Message {
    private String ephemeralPub;  // Base64 of ephemeral public key (32 bytes for X25519)
    private String nonce;          // Base64 of 12-byte nonce
    private String ciphertext;     // Base64 of encrypted plaintext
    private String tag;            // Base64 of 16-byte auth tag
    private String alg;            // Algorithm identifier: "ECDH-X25519+AES-256-GCM"
    private long timestamp;        // Unix epoch milliseconds

    // Default constructor for Gson
    public Message() {
    }

    // Constructor for creating messages
    public Message(String ephemeralPub, String nonce, String ciphertext, String tag, String alg, long timestamp) {
        this.ephemeralPub = ephemeralPub;
        this.nonce = nonce;
        this.ciphertext = ciphertext;
        this.tag = tag;
        this.alg = alg;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public String getEphemeralPub() {
        return ephemeralPub;
    }

    public void setEphemeralPub(String ephemeralPub) {
        this.ephemeralPub = ephemeralPub;
    }

    public String getNonce() {
        return nonce;
    }

    public void setNonce(String nonce) {
        this.nonce = nonce;
    }

    public String getCiphertext() {
        return ciphertext;
    }

    public void setCiphertext(String ciphertext) {
        this.ciphertext = ciphertext;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public String getAlg() {
        return alg;
    }

    public void setAlg(String alg) {
        this.alg = alg;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Serialize this Message to JSON string.
     * @return JSON representation of the message
     */
    public String toJson() {
        Gson gson = new Gson();
        return gson.toJson(this);
    }

    /**
     * Deserialize JSON string to Message object.
     * @param json JSON string to parse
     * @return Message object parsed from JSON
     */
    public static Message fromJson(String json) {
        Gson gson = new Gson();
        return gson.fromJson(json, Message.class);
    }

    @Override
    public String toString() {
        return "Message{" +
                "alg='" + alg + '\'' +
                ", timestamp=" + timestamp +
                ", nonceLength=" + (nonce != null ? nonce.length() : 0) +
                ", ciphertextLength=" + (ciphertext != null ? ciphertext.length() : 0) +
                '}';
    }
}








