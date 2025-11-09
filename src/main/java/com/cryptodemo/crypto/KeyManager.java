package com.cryptodemo.crypto;

import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

/**
 * Manages X25519 keypair generation and fingerprinting.
 * Uses BouncyCastle provider for X25519 support.
 */
public class KeyManager {
    private static final String CURVE = "X25519";
    private static final int PUBLIC_KEY_BYTES = 32; // X25519 public keys are 32 bytes

    /**
     * Generate a server's static keypair (persists during server run).
     * @return KeyPair containing X25519 keys
     */
    public static KeyPair generateServerKeyPair() {
        try {
            KeyPairGenerator keyGen = KeyPairGenerator.getInstance(CURVE, "BC");
            keyGen.initialize(255); // X25519 uses 255-bit keys
            return keyGen.generateKeyPair();
        } catch (NoSuchAlgorithmException | NoSuchProviderException e) {
            throw new RuntimeException("Failed to generate server keypair", e);
        }
    }

    /**
     * Generate a client's ephemeral keypair (new per message).
     * @return KeyPair containing X25519 keys
     */
    public static KeyPair generateEphemeralKeyPair() {
        try {
            KeyPairGenerator keyGen = KeyPairGenerator.getInstance(CURVE, "BC");
            keyGen.initialize(255);
            return keyGen.generateKeyPair();
        } catch (NoSuchAlgorithmException | NoSuchProviderException e) {
            throw new RuntimeException("Failed to generate ephemeral keypair", e);
        }
    }

    /**
     * Extract raw public key bytes from a PublicKey.
     * X25519 public keys are 32 bytes.
     * @param key PublicKey to extract bytes from
     * @return 32-byte array representing the public key
     */
    public static byte[] getPublicKeyBytes(PublicKey key) {
        if (key == null) {
            throw new IllegalArgumentException("PublicKey cannot be null");
        }
        
        byte[] encoded = key.getEncoded();
        // X25519 keys in X.509 format have a DER structure
        // For X25519, we need to extract the actual 32-byte key
        // The encoded format may include algorithm identifier, so we extract the last 32 bytes
        if (encoded.length >= PUBLIC_KEY_BYTES) {
            // X.509 encoded X25519 keys typically have the raw key at the end
            return Arrays.copyOfRange(encoded, encoded.length - PUBLIC_KEY_BYTES, encoded.length);
        }
        return encoded;
    }

    /**
     * Reconstruct PublicKey from raw bytes.
     * @param bytes 32-byte array representing X25519 public key
     * @return PublicKey object
     */
    public static PublicKey publicKeyFromBytes(byte[] bytes) {
        if (bytes == null || bytes.length != PUBLIC_KEY_BYTES) {
            throw new IllegalArgumentException("Public key bytes must be exactly 32 bytes");
        }
        
        try {
            // X25519 public keys in X.509 format
            // We need to construct the full encoded format
            KeyFactory keyFactory = KeyFactory.getInstance(CURVE, "BC");
            
            // For X25519, we need to create the proper X.509 encoding
            // BouncyCastle expects the key in a specific format
            // Using X509EncodedKeySpec with properly formatted bytes
            byte[] encodedKey = new byte[44]; // X.509 X25519 key structure
            encodedKey[0] = 0x30; // SEQUENCE
            encodedKey[1] = 0x2A; // Length (42)
            encodedKey[2] = 0x30; // SEQUENCE
            encodedKey[3] = 0x05; // Length (5)
            encodedKey[4] = 0x06; // OID
            encodedKey[5] = 0x03; // Length (3)
            encodedKey[6] = 0x2B; // 1.3.101.110 (X25519 OID)
            encodedKey[7] = 0x65;
            encodedKey[8] = 0x6E;
            encodedKey[9] = 0x03; // BIT STRING
            encodedKey[10] = 0x21; // Length (33)
            encodedKey[11] = 0x00; // Unused bits
            // Copy the actual key bytes (32 bytes)
            System.arraycopy(bytes, 0, encodedKey, 12, PUBLIC_KEY_BYTES);
            
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(encodedKey);
            return keyFactory.generatePublic(keySpec);
        } catch (Exception e) {
            throw new RuntimeException("Failed to reconstruct public key from bytes", e);
        }
    }

    /**
     * Generate fingerprint for a public key.
     * Uses SHA-256 hash, truncated to 8 bytes, displayed as hex.
     * @param key PublicKey to fingerprint
     * @return 16-character hex string (8 bytes as hex)
     */
    public static String getFingerprint(PublicKey key) {
        try {
            byte[] keyBytes = getPublicKeyBytes(key);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(keyBytes);
            
            // Truncate to 8 bytes and convert to hex
            byte[] truncated = Arrays.copyOf(hash, 8);
            return bytesToHex(truncated);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    /**
     * Convert byte array to hex string.
     * @param bytes Byte array to convert
     * @return Hex string representation
     */
    public static String bytesToHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    /**
     * Convert hex string to byte array.
     * @param hex Hex string to convert
     * @return Byte array representation
     */
    public static byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                                 + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }
}

