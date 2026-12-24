package clre20.auroraTweaks.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** messages.yml：所有指令回應文字都從這裡取得，支援 &amp; 色碼與 {變數}。 */
public final class Messages {

    private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.legacyAmpersand();

    private final JavaPlugin plugin;
    private Map<String, String> strings = Map.of();
    private Map<String, List<String>> lists = Map.of();

    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        YamlConfiguration cfg = YamlMerger.loadAndMerge(plugin, "messages.yml");
        Map<String, String> s = new HashMap<>();
        Map<String, List<String>> l = new HashMap<>();
        for (String key : cfg.getKeys(true)) {
            if (cfg.isList(key)) {
                l.put(key, List.copyOf(cfg.getStringList(key)));
            } else if (cfg.isString(key)) {
                s.put(key, cfg.getString(key, ""));
            }
        }
        strings = s;
        lists = l;
    }

    /** 找不到 key 時回傳 key 本身，避免 NPE。 */
    public String raw(String key, String... placeholders) {
        return apply(strings.getOrDefault(key, key), placeholders);
    }

    public void send(CommandSender to, String key, String... placeholders) {
        String text = raw(key, placeholders);
        if (!text.isEmpty()) {
            to.sendMessage(SERIALIZER.deserialize(strings.getOrDefault("prefix", "") + text));
        }
    }

    public void sendList(CommandSender to, String key, String... placeholders) {
        for (String line : lists.getOrDefault(key, List.of())) {
            to.sendMessage(SERIALIZER.deserialize(apply(line, placeholders)));
        }
    }

    private static String apply(String text, String... placeholders) {
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace("{" + placeholders[i] + "}", placeholders[i + 1] == null ? "" : placeholders[i + 1]);
        }
        return text;
    }
}
