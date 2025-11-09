# Quick Start Guide - Encryption Demo

## 🚀 Fast Setup (5 Steps)

### 1. Build
```bash
mvn clean package
```

### 2. Start Server (Terminal 1)
```bash
mvn javafx:run -Pserver
```

### 3. Enable Developer Mode & Copy Key
- In Server window: Click **"Reveal Full Keys"** toggle
- Click **"Copy to Clipboard"** button

### 4. Start Client (Terminal 2)
```bash
mvn javafx:run -Pclient
```

### 5. Configure Client & Send
- Click **"Reveal Full Keys"** toggle in Client window
- Paste the 64-char hex key (or click "Load from Clipboard")
- Enter a number (e.g., `42`)
- Click **"Encrypt & Send"**

## 📋 Developer Mode Checklist

- ✅ Server: "Reveal Full Keys" **ON**
- ✅ Server: Full key copied (64 hex chars)
- ✅ Client: "Reveal Full Keys" **ON**  
- ✅ Client: Key pasted in field
- ✅ Client: Number entered

## 🎯 What to Watch

**Client Window (Right):**
- Ephemeral keypair generation
- ECDH key agreement steps
- Encryption process
- Message sent confirmation

**Server Window (Left):**
- Message received
- Ephemeral key reconstruction
- ECDH key agreement
- Decryption process
- Plaintext revealed ✓

## ⚠️ Common Issues

| Problem | Solution |
|---------|----------|
| Port 5000 in use | Close other apps using that port |
| Can't load key | Enable "Reveal Full Keys" on both windows |
| Connection failed | Start server before client |
| Invalid input | Enter numbers only (no letters) |

## 📖 Full Guide

See `RUN_GUIDE.md` for detailed instructions and troubleshooting.








