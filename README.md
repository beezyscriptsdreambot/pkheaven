# Beezy's PK Heaven - OSRS Player, Gear, Stats & Loot Tracker

A real-time Old School RuneScape player tracking tool that displays nearby players on an interactive Oldschool Runescape world map. It consists of a Node.js backend server, a browser-based frontend with a live map, and a DreamBot script that scans and reports nearby players.

## ⚠️ Important Disclaimer

**This project is for educational, research, and demonstration purposes only.**

- It demonstrates real-time data collection, WebSocket broadcasting, and map rendering techniques.
- Using automation tools like DreamBot **violates Jagex's Terms of Service** and can result in permanent account bans.
- The author does **not encourage** any rule-breaking behavior.
- **Use at your own risk**. The author assumes no liability for bans, losses, or misuse.

By using this project, you agree to comply with all applicable game rules and laws.

## How It Works

The DreamBot script runs inside the Dreambot client and continuously scans for nearby players. When a player's position changes, the script sends a POST request to the backend server. The server immediately broadcasts the updated player data to all connected frontend clients via WebSocket. The frontend renders every player as a marker on an interactive map using Leaflet.js.



## Demo

https://github.com/user-attachments/assets/169165c1-9fd3-4717-89c5-ec64819a528c

## Project Structure

```
pkheaven/
├── backend/
│   ├── .env
│   ├── package.json
│   └── server.js
├── dreambotscript/
│   ├── Gui/
│   │   ├── AreaHelper.java
│   │   └── TrackerGui.java
│   ├── Nodes/
│   │   ├── AutoWalkNode.java
│   │   ├── WalkAreaNode.java
│   │   └── WorldHopNode.java
│   ├── Main.java
│   └── TrackerThread.java
├── frontend/
│   └── index.html
├── precompiledScript/
│   └── pkheaven.jar
├── LICENSE
└── README.md
```



## Requirements

- Node.js (v18 or higher recommended)
- A running DreamBot client with the script loaded
- A modern web browser



## Setup and Installation

### 1. Configure the environment

Open `backend/.env` and set a secure API key:

```
API_KEY=your_secret_key_here
PORT=3000
```

The default value `changeme` is intentionally insecure. Always replace it before exposing the server to a network.

### 2. Install dependencies

Navigate to the `backend` folder and install the required packages:

```bash
cd backend
npm install
```

### 3. Start the server

```bash
node server.js
```

For development with automatic restarts on file changes:

```bash
npm run dev
```

The server starts on `http://localhost:3000` by default.

### 4. Open the frontend

Open your browser and navigate to:

```
http://localhost:3000
```

The map will load and display a "Connecting..." status until the WebSocket connection is established.

### 5. Start the DreamBot script
If you don't know or want to compile the script yourself you can use the precompiled `pkheaven.jar` file in the precompiledScript folder and drop it in your Script folder.
Otherwise, compile the `Main.java` using your IDE. Load the compiled  `.jar` into your DreamBot script folder and start it from the DreamBot client. Make sure the `API_KEY` and `BACKEND_URL` constants in the script match the values in your `.env` file.



## Configuration

### Backend (.env)

| Variable  | Default    | Description                                   |
|-----------|------------|-----------------------------------------------|
| `API_KEY` | `changeme` | Shared secret between script and server       |
| `PORT`    | `3000`     | Port the HTTP and WebSocket server listens on |

### DreamBot Script (Main.java)

| Constant             | Default                        | Description                          |
|----------------------|--------------------------------|--------------------------------------|
| `API_KEY`            | `changeme`                     | Must match the server's API_KEY      |
| `BACKEND_URL`        | `http://localhost:3000/update` | POST endpoint for player data        |
| `MIN_SEND_INTERVAL_MS` | `500`                        | Minimum milliseconds between POSTs  |



## API Reference

### POST /update

Receives player data from the DreamBot script.

**Headers:**
```
Content-Type: application/json
```

**Body:**
```json
{
  "apiKey": "your_secret_key_here",
  "players": [
    {
      "name": "PlayerName",
      "x": 3200,
      "y": 3400,
      "combatLevel": 99,
      "gear": "Mid gear",
      "gearValue": 1000000,
      "region": "Edgeville",
      "inCombat": false
    }
  ]
}
```

**Responses:**

| Status | Meaning                          |
|--------|----------------------------------|
| 200    | Data accepted and broadcast      |
| 400    | Malformed request body           |
| 403    | Invalid or missing API key       |
| 429    | Rate limit exceeded              |

### GET /health

Returns server status.

```json
{
  "status": "ok",
  "players": 3,
  "uptime": "120s"
}
```

### WebSocket /ws

The frontend connects to this endpoint to receive real-time player updates. The server pushes a JSON array of all active players whenever the data changes or a player is removed.



## Map Details

The map uses tile images sourced from the [osrs_map_tiles](https://github.com/Explv/osrs_map_tiles) repository, proxied through the backend to avoid CORS issues and cached for 24 hours.

Player markers are color-coded:

| Marker Color | Meaning                        |
|--------------|--------------------------------|
| Gold fill    | Gear value 1,000,000 gp or above |
| White fill   | Gear value below 1,000,000 gp  |
| Red border   | Player is currently in combat  |
| Green border | Player is not in combat        |

Click any player card in the sidebar to pan the map to that player's position.



## Player Expiry

Players are automatically removed from the map and sidebar if no update has been received for them within 30 seconds. A cleanup interval runs every 1.5 seconds and broadcasts the updated list when players are removed.



## Security Notes

- The API key is the only authentication mechanism. Use a long, random string in production.
- The server does not use HTTPS by default. If exposing the server outside localhost, place it behind a reverse proxy such as nginx with TLS enabled.
- The rate limiter resets every 60 seconds per IP address.



## Dependencies

### Backend

| Package    | Version  | Purpose                         |
|------------|----------|---------------------------------|
| express    | ^4.19.2  | HTTP server and routing         |
| ws         | ^8.17.0  | WebSocket server                |
| cors       | ^2.8.5   | Cross-origin request handling   |
| dotenv     | ^16.4.5  | Environment variable loading    |
| nodemon    | ^3.1.0   | Dev: auto-restart on file change |

### Frontend

| Library    | Version | Purpose                      |
|------------|---------|------------------------------|
| Leaflet.js | 1.9.4   | Interactive map rendering    |

