
import org.dreambot.api.methods.interactive.Players;
import org.dreambot.api.script.AbstractScript;
import org.dreambot.api.script.Category;
import org.dreambot.api.script.ScriptManifest;
import org.dreambot.api.wrappers.interactive.Player;

import java.util.HashMap;
import java.util.List;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

@ScriptManifest(
        name = "Beezy's PK Heaven Script",
        description = "Sends player positions, gear and combat data to the tracker server.",
        author = "Beezy",
        version = 1.1,
        category = Category.MISC
)
public class Main extends AbstractScript {

    private static final String API_KEY = "changeme";
    private static final String BACKEND_URL = "http://localhost:3000/update";
    private static final int MIN_SEND_INTERVAL_MS = 500;

    private final Map<String, String> lastPositions = new HashMap<>();




    private long lastSendTime = 0;

    @Override
    public void onStart() {
        log("OSRS Player Tracker started.");
        log("Backend URL: " + BACKEND_URL);
    }

    @Override
    public int onLoop() {
        long now = System.currentTimeMillis();
        if (now - lastSendTime >= MIN_SEND_INTERVAL_MS) {
            scanAndSendPlayers();
        }
        return 100;
    }

    private void scanAndSendPlayers() {
        List<Player> nearbyPlayers = Players.all(p ->
                p != null &&
                        p.getName() != null &&
                        !p.getName().equals(Players.getLocal().getName())
        );

        if (nearbyPlayers.isEmpty()) {
            lastPositions.clear();
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\"apiKey\":\"").append(escapeJson(API_KEY)).append("\",\"players\":[");
        int count = 0;

        for (Player player : nearbyPlayers) {
            if (player.getTile() == null) continue;

            int x = player.getTile().getX();
            int y = player.getTile().getY();
            String name = player.getName();
            String posKey = x + "," + y;


            if (posKey.equals(lastPositions.get(name))) continue;
            lastPositions.put(name, posKey);

            int combatLevel = player.getLevel();
            String region = getRegionName(x, y);
            long gearValue = estimateGearValue(player);
            String gear = getGearSummary(player);
            boolean inCombat = player.isInCombat();

            if (count > 0) sb.append(",");
            sb.append("{")
                    .append("\"name\":\"").append(escapeJson(name)).append("\",")
                    .append("\"x\":").append(x).append(",")
                    .append("\"y\":").append(y).append(",")
                    .append("\"gear\":\"").append(escapeJson(gear)).append("\",")
                    .append("\"gearValue\":").append(gearValue).append(",")
                    .append("\"region\":\"").append(escapeJson(region)).append("\",")
                    .append("\"combatLevel\":").append(combatLevel).append(",")
                    .append("\"inCombat\":").append(inCombat)
                    .append("}");
            count++;
        }


        lastPositions.keySet().retainAll(
                nearbyPlayers.stream().map(Player::getName).collect(java.util.stream.Collectors.toSet())
        );


        if (count == 0) return;

        lastSendTime = System.currentTimeMillis();
        sb.append("]}");
        sendBatch(sb.toString());
    }

    private void sendBatch(String json) {
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(BACKEND_URL).openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.getBytes("UTF-8"));
                }

                int status = conn.getResponseCode();
                if (status != 200) {
                    log("Backend error: HTTP " + status);
                }

                conn.disconnect();
            } catch (Exception e) {
                log("Connection error: " + e.getMessage());
            }
        }).start();
    }
    private long estimateGearValue(Player player) {
        int cb = player.getLevel();
        if (cb >= 126) return 50_000_000L;
        if (cb >= 110) return 20_000_000L;
        if (cb >= 100) return 10_000_000L;
        if (cb >= 90)  return 5_000_000L;
        if (cb >= 80)  return 2_000_000L;
        if (cb >= 70)  return 1_000_000L;
        if (cb >= 60)  return 500_000L;
        if (cb >= 40)  return 200_000L;
        return 50_000L;
    }

    private String getGearSummary(Player player) {
        int cb = player.getLevel();
        if (cb >= 110) return "High-level gear";
        if (cb >= 90)  return "Mid-high gear";
        if (cb >= 70)  return "Mid gear";
        if (cb >= 50)  return "Low-mid gear";
        return "Low gear";
    }

    private String getRegionName(int x, int y) {
        if (x >= 3200 && x <= 3245 && y >= 3195 && y <= 3240) return "Lumbridge";
        if (x >= 3195 && x <= 3240 && y >= 3415 && y <= 3445) return "Varrock";
        if (x >= 3155 && x <= 3175 && y >= 3480 && y <= 3510) return "Grand Exchange";
        if (x >= 2955 && x <= 3000 && y >= 3330 && y <= 3380) return "Falador";
        if (x >= 3080 && x <= 3110 && y >= 3485 && y <= 3515) return "Edgeville";
        if (x >= 3075 && x <= 3110 && y >= 3240 && y <= 3270) return "Draynor Village";
        if (x >= 3075 && x <= 3095 && y >= 3415 && y <= 3435) return "Barbarian Village";
        if (x >= 3280 && x <= 3310 && y >= 3155 && y <= 3185) return "Al Kharid";
        if (y >= 3520 && y <= 3970) return "Wilderness";
        return "Unknown (" + x + ", " + y + ")";
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    @Override
    public void onExit() {
        log("OSRS Player Tracker stopped.");
    }
}