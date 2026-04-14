import org.dreambot.api.methods.interactive.Players;
import org.dreambot.api.methods.grandexchange.LivePrices;
import org.dreambot.api.script.AbstractScript;
import org.dreambot.api.script.Category;
import org.dreambot.api.script.ScriptManifest;
import org.dreambot.api.wrappers.interactive.Player;
import org.dreambot.api.wrappers.interactive.composite.PlayerComposite;
import org.dreambot.api.wrappers.items.Item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

@ScriptManifest(
        name = "Beezy's PK Heaven Script",
        description = "Sends player positions, gear and combat data to the tracker server.",
        author = "Beezy",
        version = 1.3,
        category = Category.MISC
)
public class Main extends AbstractScript {

    private static final String API_KEY = "changeme";
    private static final String BACKEND_URL = "http://localhost:3000/update";
    private static final int MIN_SEND_INTERVAL_MS = 500;
    private static final int ITEM_OFFSET = 2048;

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


        Player local = Players.getLocal();
        int[] appearance = local.getAppearance();
        log("=== LOCAL PLAYER APPEARANCE ===");
        for (int i = 0; i < appearance.length; i++) {
            log("Slot " + i + " raw=" + appearance[i] + " | -512=" + (appearance[i]-512) + " | -2048=" + (appearance[i]-2048) + " | -1536=" + (appearance[i]-1536));
        }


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
            long gearValue = calculateGearValue(player);
            String gear = buildGearJson(player);
            boolean inCombat = player.isInCombat();

            if (count > 0) sb.append(",");
            sb.append("{")
                    .append("\"name\":\"").append(escapeJson(name)).append("\",")
                    .append("\"x\":").append(x).append(",")
                    .append("\"y\":").append(y).append(",")
                    .append("\"gear\":").append(gear).append(",")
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

    private long calculateGearValue(Player player) {
        int[] appearance = player.getAppearance();
        if (appearance == null) return 0L;

        long total = 0L;
        for (int raw : appearance) {
            int itemId = raw - ITEM_OFFSET;
            if (itemId <= 0) continue;
            int price = LivePrices.get(itemId);
            if (price > 0) total += price;
        }
        return total;
    }

    private String buildGearJson(Player player) {
        int[] appearance = player.getAppearance();
        if (appearance == null) return "[]";

        StringBuilder gb = new StringBuilder("[");
        boolean first = true;

        for (int slot = 0; slot < appearance.length; slot++) {
            int itemId = appearance[slot] - ITEM_OFFSET;
            if (itemId <= 0) continue;
            int price = LivePrices.get(itemId);
            if (price <= 0) continue;

            if (!first) gb.append(",");
            gb.append("{")
                    .append("\"slot\":").append(slot).append(",")
                    .append("\"itemId\":").append(itemId).append(",")
                    .append("\"price\":").append(price)
                    .append("}");
            first = false;
        }

        gb.append("]");
        return gb.toString();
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
                if (status != 200) log("Backend error: HTTP " + status);
                conn.disconnect();
            } catch (Exception e) {
                log("Connection error: " + e.getMessage());
            }
        }).start();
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