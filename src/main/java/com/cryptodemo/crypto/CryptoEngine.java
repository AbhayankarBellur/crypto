package com.cryptodemo.crypto;

import org.bouncycastle.crypto.digests.SHA256Digest;
import org.bouncycastle.crypto.generators.HKDFBytesGenerator;
import org.bouncycastle.crypto.params.HKDFParameters;

import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.util.Base64;

/**
 * Core encryption/decryption engine using ECDH (X25519) + AES-256-GCM.
 * Implements authenticated encryption with key derivation.
 */
public class CryptoEngine {
    private static final String AES_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String AES_ALGORITHM = "AES";
    private static final int NONCE_LENGTH = 12; // 96 bits for GCM
    private static final int TAG_LENGTH = 16;   // 128 bits (16 bytes)
    private static final int AES_KEY_LENGTH = 32; // 256 bits (32 bytes) for AES-256
    private static final String HKDF_INFO = "aes-256-gcm-key";
    private static final String ALGORITHM_NAME = "ECDH-X25519+AES-256-GCM";
    
    // Fixed salt for HKDF (in production, this would be random per session)
    private static final byte[] HKDF_SALT = "encryption-demo-salt".getBytes();

    /**
     * Perform X25519 key agreement between private and public key.
     * Note: For X25519, the correct KeyAgreement algorithm is "X25519" (not "ECDH").
     * @param privateKey Private key for key agreement
     * @param publicKey Public key for key agreement
     * @return Shared secret bytes
     */
    private static byte[] performECDH(PrivateKey privateKey, PublicKey publicKey) {
        try {
            KeyAgreement keyAgreement = KeyAgreement.getInstance("X25519", "BC");
            keyAgreement.init(privateKey);
            keyAgreement.doPhase(publicKey, true);
            return keyAgreement.generateSecret();
        } catch (Exception e) {
            throw new RuntimeException("X25519 key agreement failed", e);
        }
    }

    /**
     * Derive AES-256 key from shared secret using HKDF-SHA256.
     * @param sharedSecret Shared secret from ECDH
     * @return AES-256 SecretKey
     */
    private static SecretKey deriveAESKey(byte[] sharedSecret) {
        try {
            HKDFBytesGenerator hkdf = new HKDFBytesGenerator(new SHA256Digest());
            HKDFParameters params = new HKDFParameters(sharedSecret, HKDF_SALT, HKDF_INFO.getBytes());
            hkdf.init(params);
            
            byte[] derivedKey = new byte[AES_KEY_LENGTH];
            hkdf.generateBytes(derivedKey, 0, AES_KEY_LENGTH);
            
            return new SecretKeySpec(derivedKey, AES_ALGORITHM);
        } catch (Exception e) {
            throw new RuntimeException("HKDF key derivation failed", e);
        }
    }

    /**
     * Encrypt plaintext using ephemeral client key and server's public key.
     * 
     * Process:
     * 1. Perform ECDH: ephemeralPrivate + serverPublic → sharedSecret
     * 2. Derive AES-256 key from sharedSecret using HKDF
     * 3. Generate random 12-byte nonce
     * 4. Encrypt plaintext with AES-256-GCM
     * 5. Extract ciphertext and authentication tag
     * 6. Build Message object with Base64-encoded fields
     * 
     * @param plaintext Plaintext string to encrypt
     * @param ephemeralKeyPair Ephemeral keypair generated for this message
     * @param serverPublicKey Server's public key
     * @return Message object containing encrypted data and metadata
     */
    public static Message encrypt(String plaintext, KeyPair ephemeralKeyPair, PublicKey serverPublicKey) {
        try {
            // Step 1: Perform ECDH key agreement
            byte[] sharedSecret = performECDH(ephemeralKeyPair.getPrivate(), serverPublicKey);
            
            // Step 2: Derive AES-256 key from shared secret
            SecretKey aesKey = deriveAESKey(sharedSecret);
            
            // Step 3: Generate random nonce
            SecureRandom random = SecureRandom.getInstanceStrong();
            byte[] nonce = new byte[NONCE_LENGTH];
            random.nextBytes(nonce);
            
            // Step 4: Encrypt with AES-256-GCM
            Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION, "BC");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(TAG_LENGTH * 8, nonce); // Tag length in bits
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, gcmSpec);
            
            byte[] plaintextBytes = plaintext.getBytes("UTF-8");
            byte[] encrypted = cipher.doFinal(plaintextBytes);
            
            // Step 5: Split ciphertext and tag
            // In GCM mode, the tag is appended to the ciphertext by default
            int ciphertextLength = encrypted.length - TAG_LENGTH;
            byte[] ciphertext = new byte[ciphertextLength];
            byte[] tag = new byte[TAG_LENGTH];
            
            System.arraycopy(encrypted, 0, ciphertext, 0, ciphertextLength);
            System.arraycopy(encrypted, ciphertextLength, tag, 0, TAG_LENGTH);
            
            // Step 6: Build Message object
            String ephemeralPubBase64 = Base64.getEncoder().encodeToString(
                KeyManager.getPublicKeyBytes(ephemeralKeyPair.getPublic()));
            String nonceBase64 = Base64.getEncoder().encodeToString(nonce);
            String ciphertextBase64 = Base64.getEncoder().encodeToString(ciphertext);
            String tagBase64 = Base64.getEncoder().encodeToString(tag);
            long timestamp = System.currentTimeMillis();
            
            return new Message(ephemeralPubBase64, nonceBase64, ciphertextBase64, 
                             tagBase64, ALGORITHM_NAME, timestamp);
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * Decrypt message using server's private key.
     * 
     * Process:
     * 1. Decode Base64 fields
     * 2. Reconstruct ephemeral PublicKey from message
     * 3. Perform ECDH: serverPrivate + ephemeralPublic → sharedSecret
     * 4. Derive AES-256 key (same HKDF parameters)
     * 5. Decrypt: combine ciphertext + tag, use nonce
     * 6. Verify authentication tag
     * 
     * @param message Encrypted message to decrypt
     * @param serverPrivateKey Server's private key
     * @return Decrypted plaintext string
     * @throws Exception If decryption fails (e.g., tampered data, wrong key)
     */
    public static String decrypt(Message message, PrivateKey serverPrivateKey) throws Exception {
        try {
            // Step 1: Decode Base64 fields
            byte[] ephemeralPubBytes = Base64.getDecoder().decode(message.getEphemeralPub());
            byte[] nonce = Base64.getDecoder().decode(message.getNonce());
            byte[] ciphertext = Base64.getDecoder().decode(message.getCiphertext());
            byte[] tag = Base64.getDecoder().decode(message.getTag());
            
            // Step 2: Reconstruct ephemeral PublicKey
            PublicKey ephemeralPublicKey = KeyManager.publicKeyFromBytes(ephemeralPubBytes);
            
            // Step 3: Perform ECDH key agreement
            byte[] sharedSecret = performECDH(serverPrivateKey, ephemeralPublicKey);
            
            // Step 4: Derive AES-256 key (same HKDF parameters)
            SecretKey aesKey = deriveAESKey(sharedSecret);
            
            // Step 5: Combine ciphertext and tag for decryption
            byte[] ciphertextWithTag = new byte[ciphertext.length + TAG_LENGTH];
            System.arraycopy(ciphertext, 0, ciphertextWithTag, 0, ciphertext.length);
            System.arraycopy(tag, 0, ciphertextWithTag, ciphertext.length, TAG_LENGTH);
            
            // Step 6: Decrypt and verify authentication tag
            Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION, "BC");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(TAG_LENGTH * 8, nonce);
            cipher.init(Cipher.DECRYPT_MODE, aesKey, gcmSpec);
            
            byte[] decrypted = cipher.doFinal(ciphertextWithTag);
            return new String(decrypted, "UTF-8");
        } catch (AEADBadTagException e) {
            // Authentication tag verification failed - data was tampered with
            throw new SecurityException("Decryption failed: Authentication tag verification failed. Data may have been tampered with.", e);
        } catch (Exception e) {
            throw new Exception("Decryption failed: " + e.getMessage(), e);
        }
    }
}

