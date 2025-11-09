# Developer Task List: Local Java Client/Server Encryption Demo

**Target:** Cursor AI / Developer handoff  
**Estimated effort:** 8-12 hours for experienced Java developer  
**Prerequisites:** Java 17+, JavaFX SDK, Maven or Gradle

---

## Project Structure

```
encryption-demo/
├── pom.xml (or build.gradle)
├── src/
│   └── main/
│       └── java/
│           └── com/
│               └── cryptodemo/
│                   ├── ServerApp.java
│                   ├── ClientApp.java
│                   ├── crypto/
│                   │   ├── CryptoEngine.java
│                   │   ├── KeyManager.java
│                   │   └── Message.java
│                   ├── network/
│                   │   ├── ServerListener.java
│                   │   └── ClientSender.java
│                   └── ui/
│                       ├── ServerWindow.java
│                       ├── ClientWindow.java
│                       └── AnimationHelper.java
└── README.md
```

---

## MILESTONE 1: Project Setup & Dependencies

### Task 1.1: Create Maven/Gradle project
**File:** `pom.xml` (Maven) or `build.gradle` (Gradle)

**Requirements:**
- Java 17+ target
- JavaFX 17+ (include modules: javafx.controls, javafx.fxml)
- BouncyCastle provider (bcprov-jdk18on, version 1.78+)
- JSON library (Gson 2.10+ or Jackson 2.15+)
- JUnit 5 for tests

**Maven example dependencies:**
```xml
<dependencies>
    <dependency>
        <groupId>org.openjfx</groupId>
        <artifactId>javafx-controls</artifactId>
        <version>17.0.2</version>
    </dependency>
    <dependency>
        <groupId>org.bouncycastle</groupId>
        <artifactId>bcprov-jdk18on</artifactId>
        <version>1.78</version>
    </dependency>
    <dependency>
        <groupId>com.google.code.gson</groupId>
        <artifactId>gson</artifactId>
        <version>2.10.1</version>
    </dependency>
</dependencies>
```

**Build plugins:**
- JavaFX Maven plugin for easy run
- Assembly plugin to create fat JAR

**Acceptance:** `mvn clean compile` succeeds, JavaFX available.

---

### Task 1.2: Create README.md
**File:** `README.md`

**Content:**
- Project description (demo of ECDH + AES-GCM)
- Build instructions (`mvn clean package`)
- Run instructions (Server: `mvn javafx:run -Pserver`, Client: `mvn javafx:run -Pclient`)
- Architecture overview (refer to PRD)
- Security warnings (demo only, not production)

**Acceptance:** Clear instructions for any developer to build and run.

---

## MILESTONE 2: Crypto Layer (No UI, No Network)

### Task 2.1: Implement Message.java
**File:** `src/main/java/com/cryptodemo/crypto/Message.java`

**Purpose:** JSON message format for encrypted data.

**Fields:**
```java
public class Message {
    private String ephemeralPub;  // Base64 of ephemeral public key (32 bytes for X25519)
    private String nonce;          // Base64 of 12-byte nonce
    private String ciphertext;     // Base64 of encrypted plaintext
    private String tag;            // Base64 of 16-byte auth tag
    private String alg;            // "ECDH-X25519+AES-256-GCM"
    private long timestamp;        // Unix epoch milliseconds
    
    // Constructor, getters, setters
    
    public String toJson() { /* use Gson */ }
    public static Message fromJson(String json) { /* use Gson */ }
}
```

**Tests:**
- Serialize/deserialize round-trip
- Null field handling

**Acceptance:** Can convert Message ↔ JSON string.

---

### Task 2.2: Implement KeyManager.java
**File:** `src/main/java/com/cryptodemo/crypto/KeyManager.java`

**Purpose:** Generate and manage ECDH keypairs.

**Methods:**
```java
public class KeyManager {
    private static final String CURVE = "X25519"; // or "secp256r1"
    
    // Generate server's static keypair (persists in memory during run)
    public static KeyPair generateServerKeyPair() {
        // Use BouncyCastle provider: KeyPairGenerator.getInstance("X25519", "BC")
        // Return KeyPair
    }
    
    // Generate client's ephemeral keypair (new per message)
    public static KeyPair generateEphemeralKeyPair() {
        // Same as above
    }
    
    // Extract raw public key bytes (32 bytes for X25519)
    public static byte[] getPublicKeyBytes(PublicKey key) {
        // Use key.getEncoded() or BC-specific extraction
    }
    
    // Reconstruct PublicKey from raw bytes
    public static PublicKey publicKeyFromBytes(byte[] bytes) {
        // Use KeyFactory or BC helpers
    }
    
    // Generate fingerprint (SHA-256 of public key, truncate to 8 bytes, hex)
    public static String getFingerprint(PublicKey key) {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(getPublicKeyBytes(key));
        return bytesToHex(Arrays.copyOf(hash, 8));
    }
    
    private static String bytesToHex(byte[] bytes) { /* hex conversion */ }
}
```

**Tests:**
- Generate keypair, verify 32-byte public key
- Fingerprint is 16-char hex
- Round-trip: bytes → PublicKey → bytes

**Acceptance:** Can create X25519 keypairs and fingerprints.

---

### Task 2.3: Implement CryptoEngine.java
**File:** `src/main/java/com/cryptodemo/crypto/CryptoEngine.java`

**Purpose:** Core encryption/decryption with ECDH + AES-GCM.

**Methods:**
```java
public class CryptoEngine {
    private static final String AES_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int NONCE_LENGTH = 12;
    private static final int TAG_LENGTH = 16; // 128 bits
    
    // Perform ECDH to derive shared secret
    private static byte[] performECDH(PrivateKey privateKey, PublicKey publicKey) {
        KeyAgreement ka = KeyAgreement.getInstance("ECDH", "BC");
        ka.init(privateKey);
        ka.doPhase(publicKey, true);
        return ka.generateSecret();
    }
    
    // Derive AES key from shared secret using HKDF-SHA256
    private static SecretKey deriveAESKey(byte[] sharedSecret) {
        // Use BouncyCastle's HKDFBytesGenerator or Java's HKDF (Java 19+)
        // Output: 32 bytes (AES-256)
        // Salt: null or fixed salt "encryption-demo-salt"
        // Info: "aes-256-gcm-key"
        return new SecretKeySpec(derivedBytes, "AES");
    }
    
    // Encrypt plaintext with ephemeral client key and server's public key
    public static Message encrypt(String plaintext, KeyPair ephemeralKeyPair, PublicKey serverPublicKey) {
        // 1. Perform ECDH: ephemeralPrivate + serverPublic → sharedSecret
        // 2. Derive AES key from sharedSecret
        // 3. Generate 12-byte random nonce (SecureRandom)
        // 4. Encrypt plaintext with AES-GCM (Cipher.getInstance(AES_TRANSFORMATION))
        //    - GCMParameterSpec(TAG_LENGTH * 8, nonce)
        //    - Cipher outputs ciphertext || tag
        // 5. Split output into ciphertext and tag
        // 6. Build Message object with Base64 fields
        return message;
    }
    
    // Decrypt message with server's private key
    public static String decrypt(Message message, PrivateKey serverPrivateKey) throws Exception {
        // 1. Decode Base64 fields
        // 2. Reconstruct ephemeral PublicKey from message.ephemeralPub
        // 3. Perform ECDH: serverPrivate + ephemeralPublic → sharedSecret
        // 4. Derive AES key (same HKDF parameters)
        // 5. Decrypt: combine ciphertext + tag, use nonce
        // 6. Return plaintext
        // 7. Throw AEADBadTagException if auth fails
        return plaintext;
    }
}
```

**Tests:**
- Encrypt/decrypt round-trip with correct keys
- Tampered ciphertext fails authentication
- Wrong server key fails decryption
- Nonce reuse detection (optional advanced test)

**Acceptance:** Can encrypt a numeric string, decrypt successfully. Tampering causes failure.

---

## MILESTONE 3: Network Layer (Sockets, No UI)

### Task 3.1: Implement ServerListener.java
**File:** `src/main/java/com/cryptodemo/network/ServerListener.java`

**Purpose:** TCP server listening on localhost:5000.

**Class structure:**
```java
public class ServerListener {
    private ServerSocket serverSocket;
    private KeyPair serverKeyPair;
    private Consumer<Message> onMessageReceived; // callback to UI
    
    public ServerListener(KeyPair serverKeyPair, Consumer<Message> onMessageReceived) {
        this.serverKeyPair = serverKeyPair;
        this.onMessageReceived = onMessageReceived;
    }
    
    public void start(int port) {
        // Create ServerSocket on port (default 5000)
        // Run in background thread: while(true) accept connections
    }
    
    private void handleClient(Socket clientSocket) {
        // Read JSON from InputStream (BufferedReader)
        // Parse JSON → Message
        // Call onMessageReceived.accept(message)
        // Close socket
    }
    
    public void stop() { /* close ServerSocket */ }
}
```

**Tests:**
- Start server, verify port open (netstat or test client)
- Send mock JSON, verify callback triggered

**Acceptance:** Server listens on 5000, receives JSON messages.

---

### Task 3.2: Implement ClientSender.java
**File:** `src/main/java/com/cryptodemo/network/ClientSender.java`

**Purpose:** TCP client sending messages to server.

**Class structure:**
```java
public class ClientSender {
    private String serverHost;
    private int serverPort;
    
    public ClientSender(String serverHost, int serverPort) {
        this.serverHost = serverHost;
        this.serverPort = serverPort;
    }
    
    public void sendMessage(Message message) throws IOException {
        // Open Socket to serverHost:serverPort
        // Write message.toJson() to OutputStream
        // Close socket
    }
}
```

**Tests:**
- Mock server, send message, verify JSON received
- Handle connection refused

**Acceptance:** Client can send Message to localhost:5000.

---

## MILESTONE 4: Basic UI (JavaFX Windows)

### Task 4.1: Implement ServerWindow.java
**File:** `src/main/java/com/cryptodemo/ui/ServerWindow.java`

**Purpose:** JavaFX window for server.

**Layout:**
```
┌─────────────────────────────────────────┐
│ Server: Listening on localhost:5000    │
├─────────────────────────────────────────┤
│ Server Public Key Fingerprint:         │
│ [1a2b3c4d5e6f7a8b]                      │
├─────────────────────────────────────────┤
│ Decryption Log (TextArea, read-only):  │
│ [Waiting for messages...]              │
│                                         │
└─────────────────────────────────────────┘
```

**Components:**
- Label for listening port
- Label + TextField (non-editable) for server fingerprint
- TextArea for decryption steps (append only)
- Button: "Reveal Full Keys" (toggle developer mode)

**Logic:**
- On startup: generate server keypair, display fingerprint
- Start ServerListener with callback
- Callback appends decryption steps to TextArea

**Acceptance:** Window displays, shows fingerprint, updates log.

---

### Task 4.2: Implement ClientWindow.java
**File:** `src/main/java/com/cryptodemo/ui/ClientWindow.java`

**Purpose:** JavaFX window for client.

**Layout:**
```
┌─────────────────────────────────────────┐
│ Client: Connecting to localhost:5000   │
├─────────────────────────────────────────┤
│ Server Public Key Fingerprint:         │
│ [Paste here] [Load]                    │
├─────────────────────────────────────────┤
│ Enter numeric message:                 │
│ [TextField]  [Encrypt & Send]          │
├─────────────────────────────────────────┤
│ Encryption Log (TextArea, read-only):  │
│                                         │
└─────────────────────────────────────────┘
```

**Components:**
- TextField for server fingerprint (manual input or load from clipboard)
- TextField for plaintext (numeric only validation)
- Button: "Encrypt & Send"
- TextArea for encryption steps
- Button: "Reveal Full Keys" (toggle)

**Logic:**
- On "Encrypt & Send":
  1. Validate numeric input
  2. Generate ephemeral keypair
  3. Load server PublicKey (from fingerprint or hardcoded for demo)
  4. Encrypt plaintext → Message
  5. Append encryption steps to TextArea (show ephemeral fingerprint, nonce hex, ciphertext hex preview)
  6. Send Message via ClientSender
  7. Display "Sent!" confirmation

**Acceptance:** Window accepts input, encrypts, sends to server.

---

### Task 4.3: Implement AnimationHelper.java
**File:** `src/main/java/com/cryptodemo/ui/AnimationHelper.java`

**Purpose:** Helper for step-by-step animated text append.

**Methods:**
```java
public class AnimationHelper {
    // Append text to TextArea with delay between lines
    public static void appendWithDelay(TextArea textArea, List<String> lines, int delayMs) {
        // Use JavaFX Timeline or Platform.runLater() with Thread.sleep()
        // Append each line with delayMs between
    }
}
```

**Usage:**
- Encryption: append lines like "Generated ephemeral key...", "Performed ECDH...", "Encrypted plaintext..."
- Decryption: append lines like "Received message...", "Reconstructed ephemeral key...", "Decrypted plaintext..."

**Acceptance:** TextArea updates line-by-line with visual delay.

---

## MILESTONE 5: Integration & Main Apps

### Task 5.1: Implement ServerApp.java
**File:** `src/main/java/com/cryptodemo/ServerApp.java`

**Purpose:** Main entry point for server.

```java
public class ServerApp extends Application {
    @Override
    public void start(Stage primaryStage) {
        // Generate server keypair
        KeyPair serverKeyPair = KeyManager.generateServerKeyPair();
        
        // Create ServerWindow
        ServerWindow window = new ServerWindow(serverKeyPair);
        
        // Start ServerListener with callback to window
        ServerListener listener = new ServerListener(serverKeyPair, message -> {
            Platform.runLater(() -> window.handleMessage(message));
        });
        listener.start(5000);
        
        // Show window
        Scene scene = new Scene(window.getRoot(), 500, 400);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Encryption Demo - Server");
        primaryStage.show();
        
        primaryStage.setOnCloseRequest(e -> listener.stop());
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}
```

**Acceptance:** `mvn javafx:run` launches server window, listens on port.

---

### Task 5.2: Implement ClientApp.java
**File:** `src/main/java/com/cryptodemo/ClientApp.java`

**Purpose:** Main entry point for client.

```java
public class ClientApp extends Application {
    @Override
    public void start(Stage primaryStage) {
        // For demo, hardcode server's public key or load from config
        // In real use: user pastes fingerprint, app reconstructs key
        
        // Create ClientWindow with server pubkey
        ClientWindow window = new ClientWindow(serverPublicKey);
        
        Scene scene = new Scene(window.getRoot(), 500, 400);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Encryption Demo - Client");
        primaryStage.show();
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}
```

**Acceptance:** `mvn javafx:run` launches client window.

---

## MILESTONE 6: End-to-End Testing & Polish

### Task 6.1: End-to-End Test
**Scenario:**
1. Start ServerApp → displays fingerprint `ABC123...`
2. Start ClientApp → paste fingerprint `ABC123...`, enter `42`
3. Click "Encrypt & Send"
4. ServerApp log shows: "Received message...", "Decrypted: 42", "✓ Success"
5. ClientApp log shows: "Ephemeral key: XYZ...", "Nonce: ...", "Sent!"

**Edge cases:**
- Tampered ciphertext: modify JSON before sending → server shows "❌ Decryption failed"
- Wrong server key: client uses different key → decryption fails
- Invalid plaintext: non-numeric input → client validation error

**Acceptance:** Full demo works localhost, encryption/decryption succeed, tampering detected.

---

### Task 6.2: UI Polish
**Enhancements:**
- Color-code log entries (green for success, red for errors)
- Add timestamp to each log line
- Developer toggle: show full hex keys vs fingerprints
- Add "Copy to Clipboard" button for fingerprints
- Add status indicator (🟢 Listening / 🔴 Stopped)

**Acceptance:** UI is clean, professional, easy to demo.

---

### Task 6.3: Documentation
**Files to update:**
- `README.md`: Add screenshots, troubleshooting, FAQ
- Inline code comments: Javadoc for all public methods
- Add `ARCHITECTURE.md`: Diagram of message flow

**Acceptance:** New developer can understand project in <15 minutes.

---

## MILESTONE 7: Security Hardening (Optional for Demo)

### Task 7.1: Add Security Warnings
- Display prominent warning in UI: "DEMO ONLY – NOT SECURE FOR PRODUCTION"
- README section: explain why this is not production-ready (no key exchange protocol, no cert pinning, no replay protection)

### Task 7.2: Add Replay Protection (Optional)
- Server tracks seen nonces (in-memory cache, 5-minute expiration)
- Reject duplicate nonces

### Task 7.3: Add Timestamp Validation (Optional)
- Server rejects messages older than 1 minute (clock skew tolerance)

---

## Build & Run Instructions (Final)

### Build
```bash
mvn clean package
```

### Run Server
```bash
mvn javafx:run -Pserver
# Or: java -jar target/encryption-demo-server.jar
```

### Run Client
```bash
mvn javafx:run -Pclient
# Or: java -jar target/encryption-demo-client.jar
```

### Expected Behavior
1. Server window opens, shows fingerprint `1a2b3c4d...`
2. Client window opens, paste fingerprint, enter `42`, click "Encrypt & Send"
3. Server log shows "Decrypted: 42 ✓"
4. Client log shows encryption steps

---

## Acceptance Criteria (Entire Project)

✅ **Crypto:**
- ECDH (X25519) + AES-256-GCM implemented
- Tampering detected (auth tag verification)
- Fingerprints shown by default

✅ **Network:**
- Server listens on localhost:5000
- Client sends JSON messages
- No external dependencies beyond localhost

✅ **UI:**
- Two separate JavaFX windows (Server, Client)
- Step-by-step animation of encryption/decryption
- Developer toggle for full key display

✅ **Testing:**
- Unit tests for crypto (round-trip, tampering)
- Integration test (server ↔ client)
- Demo runs without errors

✅ **Documentation:**
- README with build/run instructions
- Code comments explaining crypto steps
- Security warnings prominent

---

## Handoff Notes for Cursor

**Start here:**
1. Run Task 1.1 to create Maven project with dependencies
2. Implement Milestone 2 (crypto layer) — this is the core logic
3. Add unit tests for `CryptoEngine` — verify encryption works
4. Implement Milestone 3 (network layer) — test with mock JSON
5. Implement Milestone 4 (UI) — wire up crypto + network
6. Integrate in Milestone 5 — launch both apps
7. Test end-to-end in Milestone 6

**Key gotchas:**
- **BouncyCastle provider:** Must register with `Security.addProvider(new BouncyCastleProvider())` in main() before using X25519
- **JavaFX threading:** All UI updates must use `Platform.runLater()`
- **AES-GCM tag:** Some Cipher implementations append tag to ciphertext; you must split it manually or use `cipher.getTag()`
- **HKDF:** If Java < 19, use BouncyCastle's `HKDFBytesGenerator`; otherwise use `javax.crypto.KDF`

**Questions? Blockers?**
- Check PRD document for architecture details
- Reference: [RFC 7748](https://tools.ietf.org/html/rfc7748) for X25519
- Reference: [NIST SP 800-38D](https://csrc.nist.gov/publications/detail/sp/800-38d/final) for AES-GCM

---

## Timeline Estimate

| Milestone | Hours | Notes |
|-----------|-------|-------|
| M1: Setup | 0.5 | Maven/Gradle boilerplate |
| M2: Crypto | 3-4 | Core logic, unit tests |
| M3: Network | 1-2 | Sockets are straightforward |
| M4: UI | 2-3 | JavaFX layout + logic |
| M5: Integration | 0.5 | Wire everything together |
| M6: Testing & Polish | 1-2 | E2E test, UI tweaks |
| M7: Security (optional) | 1 | Replay protection, warnings |
| **Total** | **8-12** | Depends on Java/JavaFX experience |

---

## Success Definition

**You've succeeded when:**
1. You can launch Server, see fingerprint `ABC123...`
2. You can launch Client, paste `ABC123...`, enter `999`, click send
3. Server log shows: `Decrypted: 999 ✓ Auth tag valid`
4. You modify the ciphertext in transit → Server shows: `❌ Decryption failed: AEADBadTagException`
5. A non-technical person can watch the demo and understand "keys are exchanged, data is encrypted, tampering is detected"

**Now go build it! 🚀**