# Encryption Demo: Technical Overview

## Cryptographic Algorithms

### 1. X25519 (ECDH Key Exchange)
- **Type**: Elliptic Curve Diffie-Hellman
- **Key Size**: 255 bits (32 bytes)
- **Standard**: RFC 7748
- **Purpose**: Establishes shared secret between client and server
- **Justification**: 
  - Modern, efficient key exchange algorithm
  - Faster and uses smaller keys than RSA
  - Provides forward secrecy when used with ephemeral keys
  - Widely adopted in modern protocols (TLS 1.3, SSH, Signal)

### 2. HKDF-SHA256 (Key Derivation)
- **Type**: HMAC-based Key Derivation Function
- **Hash Function**: SHA-256
- **Standard**: RFC 5869
- **Purpose**: Derives AES-256 key from ECDH shared secret
- **Justification**:
  - Transforms shared secret into proper key format for AES
  - Prevents key reuse attacks
  - Industry standard for key derivation
  - Used in TLS, Signal, and other secure protocols

### 3. AES-256-GCM (Symmetric Encryption)
- **Type**: Advanced Encryption Standard in Galois/Counter Mode
- **Key Size**: 256 bits (32 bytes)
- **Nonce Size**: 12 bytes (96 bits)
- **Tag Size**: 16 bytes (128 bits)
- **Standard**: NIST SP 800-38D
- **Purpose**: Encrypts plaintext with authentication
- **Justification**:
  - Provides both confidentiality (encryption) and integrity (authentication) in one pass
  - Hardware-accelerated on modern CPUs
  - Industry standard authenticated encryption mode
  - Used in TLS, IPSec, and many secure protocols
  - Prevents tampering through authentication tag verification

### 4. SHA-256 (Hashing)
- **Purpose**: Key fingerprinting
- **Usage**: Creates 16-character hex fingerprint from public keys
- **Justification**: 
  - Secure hash function for key identification
  - Allows users to verify server identity

## Key Types

### Server Keys (Static X25519)
- **Type**: X25519 keypair
- **Generation**: At server startup
- **Lifetime**: Entire server session
- **Size**: 32 bytes public key
- **Purpose**: Server identity for receiving encrypted messages
- **Justification**: 
  - Static key allows clients to establish connection
  - Server can decrypt messages from any client
  - Displayed as fingerprint for client verification

### Client Keys (Ephemeral X25519)
- **Type**: X25519 ephemeral keypair
- **Generation**: New keypair for each message
- **Lifetime**: Single message only
- **Size**: 32 bytes public key
- **Purpose**: Provides forward secrecy
- **Justification**:
  - Each message uses unique keypair
  - If one key is compromised, other messages remain secure
  - Prevents retrospective decryption of past messages
  - Critical security property for long-term security

### Derived Keys (AES-256)
- **Type**: Symmetric AES key
- **Generation**: Derived from shared secret via HKDF-SHA256
- **Lifetime**: Single message
- **Size**: 32 bytes (256 bits)
- **Purpose**: Actual encryption/decryption of data
- **Justification**:
  - Symmetric encryption is faster than asymmetric
  - AES-256 provides strong security (256-bit keys)
  - Each message uses unique derived key
  - Standard for bulk data encryption

## Communication Workflow

### Client → Server (Encryption)
1. Generate ephemeral X25519 keypair
2. Perform ECDH: `ephemeral_private + server_public → shared_secret`
3. Derive AES-256 key: `HKDF-SHA256(shared_secret) → AES_key`
4. Generate random 12-byte nonce
5. Encrypt with AES-256-GCM: `AES-256-GCM(plaintext, nonce) → ciphertext + tag`
6. Build message: `{ephemeralPub, nonce, ciphertext, tag, alg, timestamp}`
7. Send JSON over TCP to server

### Server → Client (Decryption)
1. Receive JSON message
2. Extract ephemeral public key, nonce, ciphertext, tag
3. Reconstruct ephemeral public key
4. Perform ECDH: `server_private + ephemeral_public → shared_secret`
5. Derive AES-256 key: `HKDF-SHA256(shared_secret) → AES_key`
6. Decrypt with AES-256-GCM: `AES-256-GCM(ciphertext, tag, nonce) → plaintext`
7. Verify authentication tag (tamper detection)
8. Display decrypted message

## Security Properties

### Forward Secrecy
- **Mechanism**: Ephemeral client keys (new per message)
- **Benefit**: Compromised key doesn't affect other messages
- **Coverage**: Client side only (server key is static in this demo)

### Authenticated Encryption
- **Mechanism**: AES-256-GCM provides encryption + authentication
- **Benefit**: Single-pass operation, prevents tampering
- **Verification**: Authentication tag automatically verified on decryption

### Tamper Detection
- **Mechanism**: GCM authentication tag verification
- **Behavior**: Modified messages fail decryption with `AEADBadTagException`
- **Error**: "Authentication tag verification failed - data may have been tampered with"

## Message Format (JSON)

```json
{
  "ephemeralPub": "Base64(32-byte X25519 public key)",
  "nonce": "Base64(12-byte random nonce)",
  "ciphertext": "Base64(encrypted plaintext)",
  "tag": "Base64(16-byte GCM authentication tag)",
  "alg": "ECDH-X25519+AES-256-GCM",
  "timestamp": 1234567890123
}
```

## Algorithm Specifications

| Algorithm | Standard | Key/Bit Size | Purpose |
|-----------|----------|--------------|---------|
| X25519 | RFC 7748 | 255 bits | Key exchange |
| HKDF-SHA256 | RFC 5869 | Derived 256 bits | Key derivation |
| AES-256-GCM | NIST SP 800-38D | 256 bits | Symmetric encryption |
| SHA-256 | FIPS 180-4 | 256 bits | Hashing/fingerprinting |

## Security Limitations (Demo Only)

⚠️ **NOT SECURE FOR PRODUCTION USE**

Missing features:
- Certificate validation
- Perfect forward secrecy (server side)
- Replay attack protection
- Message ordering guarantees
- Random HKDF salt per session
- TLS/HTTPS transport encryption

---

**References:**
- RFC 7748: X25519 and X448 Elliptic Curves
- RFC 5869: HKDF Key Derivation Function
- NIST SP 800-38D: AES-GCM Specification


