require('dotenv').config();
const express = require('express');
const { WebSocketServer } = require('ws');
const cors = require('cors');
const path = require('path');
const https = require('https');

const app = express();
const PORT = process.env.PORT || 3000;
const API_KEY = process.env.API_KEY || 'changeme';
const MAP_MAX_ZOOM = 11;
const GAME_TILE_SIZE_PX = 32;
const WORLD_PIXEL_Y_BASE = 364544;
const WORLD_X_OFFSET = 960;
const WORLD_Y_OFFSET = 6208;
const TILE_CENTER_OFFSET_PX = GAME_TILE_SIZE_PX / 4;

app.use(express.json());
app.use(cors());

app.get('/tiles/:plane/:z/:x/:y\\.png', (req, res) => {
    const { plane, z, x, y } = req.params;
    const url = `https://raw.githubusercontent.com/Explv/osrs_map_tiles/master/${plane}/${z}/${x}/${y}.png`;

    https.get(url, (tileRes) => {
        if (tileRes.statusCode !== 200) {
            return res.status(tileRes.statusCode).end();
        }
        res.set('Content-Type', 'image/png');
        res.set('Cache-Control', 'public, max-age=86400');
        tileRes.pipe(res);
    }).on('error', (err) => {
        console.error('Tile error:', err.message);
        res.status(404).end();
    });
});

app.use(express.static(path.join(__dirname, '../frontend')));

const players = {};
const requestCounts = {};

setInterval(() => {
    Object.keys(requestCounts).forEach(k => delete requestCounts[k]);
}, 60000);

function worldPixelToLatLng(pixelX, pixelY, zoom = MAP_MAX_ZOOM) {
    const scale = 256 * Math.pow(2, zoom);
    const lng = (pixelX / scale) * 360 - 180;
    const n = Math.PI - (2 * Math.PI * pixelY) / scale;
    const lat = (180 / Math.PI) * Math.atan(Math.sinh(n));

    return { lat, lng };
}

function osrsToMapLatLng(x, y) {
    const pixelX = (x - WORLD_X_OFFSET) * GAME_TILE_SIZE_PX + TILE_CENTER_OFFSET_PX;
    const pixelY = WORLD_PIXEL_Y_BASE - (y - WORLD_Y_OFFSET) * GAME_TILE_SIZE_PX;

    return worldPixelToLatLng(pixelX, pixelY);
}

function broadcastPlayers() {
    const data = JSON.stringify(Object.values(players));
    wss.clients.forEach(client => {
        if (client.readyState === 1) {
            client.send(data);
        }
    });
}

app.post('/update', (req, res) => {
    const ip = req.headers['x-forwarded-for'] || req.socket.remoteAddress;

    requestCounts[ip] = (requestCounts[ip] || 0) + 1;
    if (requestCounts[ip] > 600000000000000) {
        return res.status(429).json({ error: 'Rate limit exceeded' });
    }

    const { apiKey, players: playerList } = req.body;

    if (!apiKey || apiKey !== API_KEY) {
        return res.status(403).json({ error: 'Unauthorized' });
    }

    if (!Array.isArray(playerList)) {
        return res.status(400).json({ error: 'players must be an array' });
    }

    let changed = false;
    playerList.forEach(p => {
        const { name, x, y, gear, gearValue, region, combatLevel } = p;
        if (!name || typeof x !== 'number' || typeof y !== 'number') return;

        const cleanX = Math.floor(x);
        const cleanY = Math.floor(y);
        const { lat, lng } = osrsToMapLatLng(cleanX, cleanY);

        players[name] = {
            name: String(name).substring(0, 32),
            x: cleanX,
            y: cleanY,
            lat,
            lng,
            gear: (() => {
                if (!gear) return [];
                if (Array.isArray(gear)) return gear;
                try { return JSON.parse(gear); } catch (e) { return []; }
            })(),
            gearValue: typeof gearValue === 'number' ? Math.max(0, gearValue) : 0,
            region: region ? String(region).substring(0, 64) : 'Unknown',
            combatLevel: typeof combatLevel === 'number' ? combatLevel : 0,
            inCombat: p.inCombat === true,
            lastSeen: Date.now()
        };
        changed = true;
    });
    if (changed) broadcastPlayers();

    res.json({ ok: true, received: playerList.length });
});

app.get('/health', (req, res) => {
    res.json({
        status: 'ok',
        players: Object.keys(players).length,
        uptime: Math.floor(process.uptime()) + 's'
    });
});

const server = app.listen(PORT, () => {
    console.log('OSRS Tracker running on http://localhost:' + PORT);
    console.log('API key configured: ' + (API_KEY !== 'changeme' ? 'Yes' : 'WARNING: Default key in use!'));
});

const wss = new WebSocketServer({ server });

wss.on('connection', (ws, req) => {
    const ip = req.socket.remoteAddress;
    console.log('Frontend connected (' + ip + ')');

    if (Object.keys(players).length > 0) {
        ws.send(JSON.stringify(Object.values(players)));
    }

    ws.on('error', (err) => console.error('WebSocket error:', err.message));
    ws.on('close', () => console.log('Frontend disconnected (' + ip + ')'));
});

setInterval(() => {
    const now = Date.now();
    let removed = false;

    Object.keys(players).forEach(k => {
        if (now - players[k].lastSeen > 30000) {
            delete players[k];
            removed = true;
        }
    });


    if (removed) broadcastPlayers();
}, 1500);
