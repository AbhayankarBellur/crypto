# Step-by-Step Run Guide: Encryption Demo

This guide walks you through running both the server and client applications with **Developer Mode** enabled to see the complete encryption/decryption process in real-time.

## Prerequisites Check

1. **Verify Java Version**
   ```bash
   java -version
   ```
   - Must be Java 17 or higher
   - If not installed, download from: https://adoptium.net/

2. **Verify Maven Installation**
   ```bash
   mvn -version
   ```
   - Must be Maven 3.6 or higher
   - If not installed, download from: https://maven.apache.org/

3. **Verify Project Directory**
   - Ensure you're in the project root directory (`encryption-demo/` or `crypto/`)
   - You should see `pom.xml` in the current directory

---

## Step 1: Build the Project

First, compile and package the application:

```bash
mvn clean package
```

**Expected Output:**
- Should see "BUILD SUCCESS" message
- If you see errors, ensure Java 17+ and Maven are properly installed
- This may take 1-2 minutes on first build (downloading dependencies)

**What This Does:**
- Downloads all required dependencies (JavaFX, BouncyCastle, Gson)
- Compiles all Java source files
- Runs unit tests (if any)
- Creates executable JAR file

---

## Step 2: Start the Server Application

Open a **new terminal/command prompt window** and navigate to the project directory.

### On Windows:
```bash
mvn javafx:run -Pserver
```

### On macOS/Linux:
```bash
mvn javafx:run -Pserver
```

**Expected Result:**
- A JavaFX window titled **"Encryption Demo - Server"** should open
- You should see:
  - Status: "🟢 Listening on localhost:5000" (in green)
  - Server Public Key Fingerprint: A 16-character hex string (e.g., `1a2b3c4d5e6f7a8b`)
  - A "Copy to Clipboard" button
  - A "Reveal Full Keys" toggle button (currently OFF)
  - A large text area showing: "[Waiting for encrypted messages...]"
  - A red warning: "⚠️ DEMO ONLY – NOT SECURE FOR PRODUCTION"

**Keep this window open!** Do not close it.

---

## Step 3: Enable Developer Mode on Server

In the **Server window**:

1. **Click the "Reveal Full Keys" toggle button**
   - The button should become selected/highlighted
   - The fingerprint field should now show a **64-character hex string** (the full public key)
   - Example format: `a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2`

2. **Click the "Copy to Clipboard" button**
   - This copies the full 64-character hex key to your clipboard
   - You should see a brief message (if implemented) or just trust it copied
   - **Important:** This is the server's full public key - keep it copied!

**What You Should See:**
- The fingerprint field now displays: `[64 hex characters]` (much longer than before)
- The "Reveal Full Keys" button appears selected/pressed

---

## Step 4: Start the Client Application

Open a **second terminal/command prompt window** and navigate to the project directory.

### On Windows:
```bash
mvn javafx:run -Pclient
```

### On macOS/Linux:
```bash
mvn javafx:run -Pclient
```

**Expected Result:**
- A second JavaFX window titled **"Encryption Demo - Client"** should open
- You should see:
  - Status: "Connecting to localhost:5000"
  - Server Public Key Fingerprint field (empty, with placeholder text)
  - A "Load from Clipboard" button
  - A "Reveal Full Keys" toggle button (currently OFF)
  - A message input field with placeholder "Enter a number (e.g., 42)"
  - An "Encrypt & Send" button
  - A large text area showing: "[Ready to encrypt and send messages...]"
  - A red warning: "⚠️ DEMO ONLY – NOT SECURE FOR PRODUCTION"

**Keep both windows visible!** Position them side-by-side if possible.

---

## Step 5: Enable Developer Mode on Client

In the **Client window**:

1. **Click the "Reveal Full Keys" toggle button**
   - The button should become selected/highlighted
   - The prompt text in the fingerprint field should change to: "Paste full 64-char hex key here"
   - This enables developer mode for the client

**What You Should See:**
- The "Reveal Full Keys" button appears selected/pressed
- The fingerprint field prompt text changes

---

## Step 6: Load Server Public Key in Client

In the **Client window**:

1. **Click inside the "Server Public Key Fingerprint" text field**
   - The field should be empty or show placeholder text

2. **Paste the server's public key**
   - Press `Ctrl+V` (Windows/Linux) or `Cmd+V` (macOS)
   - Or click "Load from Clipboard" button
   - The field should now contain the 64-character hex string you copied from the server

3. **Verify the key loaded**
   - The encryption log (large text area) may show: "[Server public key loaded from hex]"
   - The client now knows the server's public key and can encrypt messages for it

**What You Should See:**
- The fingerprint field contains: `[64 hex characters]` (matches what you copied from server)
- Possible log message indicating the key was loaded successfully

---

## Step 7: Enter a Message to Encrypt

In the **Client window**:

1. **Click inside the "Enter numeric message" text field**

2. **Type a numeric value**
   - Example: `42`
   - Example: `12345`
   - Example: `999`
   - **Must be numeric only** (digits, optional negative sign)

3. **Verify the input**
   - The field should show your number
   - Don't click "Encrypt & Send" yet - let's prepare to watch the process!

---

## Step 8: Prepare to Watch the Process

Before clicking "Encrypt & Send", arrange your windows:

1. **Position both windows side-by-side**
   - Server window on the left
   - Client window on the right
   - Both log areas should be visible

2. **Scroll to the bottom of both log areas**
   - Client log should show: "[Ready to encrypt and send messages...]"
   - Server log should show: "[Waiting for encrypted messages...]"

3. **Be ready to watch!**
   - The process will happen in real-time with animated steps
   - Each step appears with a ~350ms delay for visibility

---

## Step 9: Encrypt and Send the Message

In the **Client window**:

1. **Click the "Encrypt & Send" button**
   - The button may become disabled briefly
   - Watch the client log area - steps will appear one by one!

2. **Watch the Client Log (Right Window)**
   You should see steps appear sequentially:
   ```
   [HH:MM:SS] Starting encryption process...
   
   1. Generating ephemeral keypair (X25519)...
      Ephemeral public key (hex): [64 hex characters]
      Ephemeral private key (hex): [64 hex characters]...
   
   2. Performing ECDH key agreement...
      (Ephemeral private key + Server public key → Shared secret)
      Server public key (hex): [64 hex characters]
   
   3. Deriving AES-256 key using HKDF-SHA256...
   4. Encrypting plaintext with AES-256-GCM...
      Plaintext: 42
      Nonce (hex): [24 hex characters]
      Ciphertext (Base64 preview): [Base64 string]...
      Auth tag (Base64 preview): [Base64 string]...
   
   5. Sending encrypted message to server...
      ✓ Message sent successfully!
   
   [HH:MM:SS] ✓ Complete! Check server window for decryption.
   ```

3. **Watch the Server Log (Left Window)**
   After the client sends, watch the server log - steps will appear:
   ```
   [HH:MM:SS] Received encrypted message...
     Algorithm: ECDH-X25519+AES-256-GCM
     Timestamp: [timestamp]
     Reconstructed ephemeral public key...
       Ephemeral key (hex): [64 hex characters]
     Performed ECDH key agreement...
       (Server private key + Client ephemeral public key → Shared secret)
     Derived AES-256 key using HKDF-SHA256...
     Decrypting with AES-256-GCM...
       Nonce: [Base64 preview]...
     ✓ Decryption successful!
     Decrypted plaintext: 42
     ✓ Authentication tag verified
   ```

4. **Verify Success**
   - Client shows: "✓ Complete! Check server window for decryption."
   - Server shows: "Decrypted plaintext: [your number]" and "✓ Authentication tag verified"
   - The number should match what you typed!

---

## Step 10: Try Different Scenarios

Now that it works, try these scenarios:

### Scenario A: Send Another Message
1. In the client, type a different number (e.g., `999`)
2. Click "Encrypt & Send"
3. Watch the new encryption/decryption process
4. Notice each message uses a **new ephemeral keypair** (different hex values)

### Scenario B: Observe Key Details (Developer Mode)
- In both windows, the "Reveal Full Keys" mode shows:
  - Full 64-character hex keys
  - Ephemeral keypair details
  - Nonce and ciphertext previews
- Toggle OFF "Reveal Full Keys" to see fingerprint-only mode (16-char hex)

### Scenario C: Error Handling (Optional - Advanced)
If you want to test tamper detection:
1. You would need to modify the code to corrupt a message in transit
2. The server should show: "❌ Decryption failed: Authentication tag verification failed"
3. This demonstrates that GCM detects tampering

---

## Troubleshooting

### Problem: "Port 5000 already in use"
**Solution:**
- Another application is using port 5000
- Close any other servers running on that port
- Or modify `ServerListener.java` to use a different port

### Problem: Server window doesn't open
**Solution:**
- Check terminal for error messages
- Verify Java 17+ is installed: `java -version`
- Try: `mvn clean compile` first, then run again

### Problem: Client can't connect to server
**Solution:**
- Ensure server window shows "🟢 Listening on localhost:5000"
- Verify server started before client
- Check firewall isn't blocking localhost connections

### Problem: "Failed to load server public key"
**Solution:**
- Ensure "Reveal Full Keys" is enabled on **both** server and client
- Copy the full 64-character hex key (not the 16-char fingerprint)
- Verify no spaces or extra characters when pasting
- The key should be exactly 64 hex characters (0-9, a-f)

### Problem: "Please enter a valid numeric value"
**Solution:**
- Enter only digits (e.g., `42`, `123`, `-5`)
- Do not include letters or special characters
- Do not include decimal points (integers only for this demo)

### Problem: Animation too fast/slow
**Solution:**
- Animation speed is set to 350ms per step
- To change: Edit `AnimationHelper.java`, modify the delay parameter
- Default is: `AnimationHelper.appendWithDelay(decryptionLog, steps, 350);`

---

## What You've Demonstrated

By following this guide, you've successfully demonstrated:

✅ **Key Exchange**: Ephemeral client keys + server static key  
✅ **ECDH**: Elliptic Curve Diffie-Hellman key agreement  
✅ **Key Derivation**: HKDF-SHA256 to derive AES-256 key  
✅ **Authenticated Encryption**: AES-256-GCM with authentication tag  
✅ **Real-Time Visualization**: Step-by-step process visibility  
✅ **Industry Standards**: X25519 + AES-GCM (used in TLS, Signal, etc.)

---

## Next Steps

- **Experiment**: Try different numeric values
- **Learn**: Read the code to understand each step
- **Explore**: Check the `CryptoEngine.java` to see the crypto implementation
- **Test**: Try sending multiple messages and observe unique ephemeral keys

---

## Quick Reference Commands

```bash
# Build project
mvn clean package

# Start server (Terminal 1)
mvn javafx:run -Pserver

# Start client (Terminal 2)
mvn javafx:run -Pclient
```

**Remember:** Always start the server first, then the client!

---

## Developer Mode Quick Checklist

- [ ] Server window open and showing "🟢 Listening"
- [ ] Server: "Reveal Full Keys" toggle **ON**
- [ ] Server: Full 64-char key copied to clipboard
- [ ] Client window open
- [ ] Client: "Reveal Full Keys" toggle **ON**
- [ ] Client: Full 64-char key pasted in fingerprint field
- [ ] Client: Numeric message entered
- [ ] Ready to click "Encrypt & Send"!

---

**Enjoy exploring the encryption demo!** 🔐








