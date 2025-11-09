# Encryption Demo - Client/Server ECDH + AES-256-GCM

A demonstration application showcasing industry-standard encryption using **ECDH (X25519)** key exchange and **AES-256-GCM** authenticated encryption. This project provides real-time visualization of the encryption and decryption process through separate client and server JavaFX windows.

## ⚠️ Security Warning

**THIS IS A DEMO ONLY - NOT SECURE FOR PRODUCTION USE**

This application is designed for educational purposes to demonstrate encryption concepts. It lacks:
- Proper key exchange protocol (uses static server key)
- Certificate pinning
- Replay attack protection
- Message ordering guarantees
- Production-grade error handling

Do not use this code in production environments.

## Architecture Overview

The application demonstrates:

1. **Key Exchange**: Ephemeral client keys exchange with static server key using X25519 (ECDH)
2. **Key Derivation**: Shared secret derived via HKDF-SHA256 to produce AES-256 key
3. **Encryption**: Plaintext encrypted with AES-256-GCM (authenticated encryption)
4. **Transmission**: Encrypted messages sent over TCP as JSON
5. **Decryption**: Server decrypts and verifies authentication tag

### Message Flow

```
Client                          Server
  |                               |
  |-- Generate ephemeral keypair  |
  |-- Perform ECDH (client_priv + server_pub) |
  |-- Derive AES key (HKDF)       |
  |-- Encrypt plaintext (AES-GCM) |
  |-- Send Message (JSON) ------->|
  |                               |-- Receive Message
  |                               |-- Reconstruct ephemeral pub key
  |                               |-- Perform ECDH (server_priv + ephemeral_pub)
  |                               |-- Derive AES key (same HKDF)
  |                               |-- Decrypt & verify tag
  |                               |-- Display plaintext
```

## Prerequisites

- **Java 17+** (JDK 17 or higher)
- **Maven 3.6+**
- No additional setup required (JavaFX and BouncyCastle included via Maven)

## Build Instructions

```bash
mvn clean package
```

This will:
- Compile all Java sources
- Run unit tests
- Create executable JAR with dependencies in `target/encryption-demo-1.0.0-jar-with-dependencies.jar`

## Run Instructions

### Option 1: Using Maven (Recommended)

**Start Server:**
```bash
mvn javafx:run -Pserver
```

**Start Client:**
```bash
mvn javafx:run -Pclient
```

### Option 2: Using Executable JAR

**Build first:**
```bash
mvn clean package
```

**Start Server:**
```bash
java --module-path <path-to-javafx-lib> --add-modules javafx.controls -jar target/encryption-demo-1.0.0-jar-with-dependencies.jar server
```

**Start Client:**
```bash
java --module-path <path-to-javafx-lib> --add-modules javafx.controls -jar target/encryption-demo-1.0.0-jar-with-dependencies.jar client
```

## Usage

1. **Start the Server**: Run `mvn javafx:run -Pserver`
   - Server window opens showing:
     - Server public key fingerprint (16 hex characters)
     - Status: "🟢 Listening on localhost:5000"
     - Decryption log area

2. **Start the Client**: Run `mvn javafx:run -Pclient`
   - Client window opens showing:
     - Input field for server fingerprint
     - Input field for numeric message
     - Encryption log area

3. **Copy Server Public Key**: 
   - For normal mode: Click "Copy to Clipboard" to copy the fingerprint
   - For developer mode: Enable "Reveal Full Keys" toggle, then copy the full 64-character hex key

4. **Load in Client**: 
   - Click "Reveal Full Keys" toggle in client window
   - Paste the full server public key (64 hex characters) into the fingerprint field
   - Or use "Load from Clipboard" button
   - The key will be automatically loaded when you paste 64 hex characters

5. **Enter Message**: Type a numeric value (e.g., "42") in the message field

6. **Encrypt & Send**: Click "Encrypt & Send" button
   - Watch the encryption steps appear in real-time in the client log
   - Watch the decryption steps appear in real-time in the server log

7. **View Results**: 
   - Client shows: "Sent! ✓"
   - Server shows: "Decrypted: 42 ✓"

## Developer Mode

Both windows include a "Reveal Full Keys" toggle that switches between:
- **Fingerprint mode** (default): Shows 16-character hex fingerprints
- **Full key mode**: Shows complete hex representation of keys for debugging

## Project Structure

```
encryption-demo/
├── pom.xml                          # Maven configuration
├── README.md                        # This file
├── src/main/java/com/cryptodemo/
│   ├── ServerApp.java              # Server application entry point
│   ├── ClientApp.java              # Client application entry point
│   ├── crypto/
│   │   ├── Message.java            # JSON message format
│   │   ├── KeyManager.java         # Key generation and fingerprinting
│   │   └── CryptoEngine.java       # Encryption/decryption logic
│   ├── network/
│   │   ├── ServerListener.java     # TCP server implementation
│   │   └── ClientSender.java       # TCP client implementation
│   └── ui/
│       ├── ServerWindow.java       # Server GUI window
│       ├── ClientWindow.java       # Client GUI window
│       └── AnimationHelper.java    # Real-time log animation
└── src/test/java/                  # Unit tests
```

## Testing

Run unit tests:
```bash
mvn test
```

## Troubleshooting

### Port 5000 Already in Use
- Another process is using port 5000
- Close the other application or change the port in `ServerListener.java`

### JavaFX Not Found
- Ensure Java 17+ is installed
- JavaFX is included as a Maven dependency, so it should work automatically

### Connection Refused
- Ensure server is started before client
- Verify server shows "🟢 Listening" status

### Decryption Fails
- Ensure server fingerprint matches in client
- Check that message wasn't tampered with in transit

## References

- [RFC 7748](https://tools.ietf.org/html/rfc7748) - X25519 and X448 Elliptic Curves
- [NIST SP 800-38D](https://csrc.nist.gov/publications/detail/sp/800-38d/final) - AES-GCM Specification
- [RFC 5869](https://tools.ietf.org/html/rfc5869) - HKDF Key Derivation Function

## License

This is a demonstration project for educational purposes.

