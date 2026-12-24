package clre20.auroraTweaks.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** 讀取資料夾中的 YAML，與 jar 內預設檔比對，自動補齊缺少的項目（保留使用者原本的值）。 */
public final class YamlMerger {

    private YamlMerger() {
    }

    public static YamlConfiguration loadAndMerge(JavaPlugin plugin, String fileName) {
        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            plugin.saveResource(fileName, false);
        }
        YamlConfiguration user = new YamlConfiguration();
        try {
            user.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            // 檔案壞掉：備份成 .broken 後改用預設檔，避免整個插件無法啟動
            plugin.getLogger().log(Level.SEVERE, fileName + " 讀取失敗，已備份成 " + fileName + ".broken 並改用預設檔", e);
            File broken = new File(plugin.getDataFolder(), fileName + ".broken");
            if (broken.exists() && !broken.delete()) {
                plugin.getLogger().warning("無法刪除舊的 " + broken.getName());
            }
            if (!file.renameTo(broken)) {
                plugin.getLogger().warning("無法備份 " + fileName);
            }
            plugin.saveResource(fileName, true);
            user = new YamlConfiguration();
            try {
                user.load(file);
            } catch (IOException | InvalidConfigurationException ex) {
                plugin.getLogger().log(Level.SEVERE, "預設的 " + fileName + " 也讀不到", ex);
            }
        }

        YamlConfiguration defaults = loadDefaults(plugin, fileName);
        if (defaults == null) {
            return user;
        }
        boolean changed = false;
        for (String key : defaults.getKeys(true)) {
            if (defaults.isConfigurationSection(key)) {
                if (!user.contains(key)) {
                    user.createSection(key);
                    copyComments(defaults, user, key);
                    changed = true;
                }
                continue;
            }
            if (!user.contains(key, true)) {
                user.set(key, defaults.get(key));
                copyComments(defaults, user, key);
                changed = true;
            }
        }
        if (changed) {
            try {
                user.save(file);
                plugin.getLogger().info(fileName + " 已補上新版的設定項目");
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, fileName + " 寫回失敗", e);
            }
        }
        user.setDefaults(defaults);
        return user;
    }

    private static void copyComments(YamlConfiguration from, YamlConfiguration to, String key) {
        List<String> comments = from.getComments(key);
        if (!comments.isEmpty()) {
            to.setComments(key, comments);
        }
        List<String> inline = from.getInlineComments(key);
        if (!inline.isEmpty()) {
            to.setInlineComments(key, inline);
        }
    }

    private static YamlConfiguration loadDefaults(JavaPlugin plugin, String fileName) {
        try (InputStream in = plugin.getResource(fileName)) {
            if (in == null) {
                return null;
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return YamlConfiguration.loadConfiguration(reader);
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "jar 內的 " + fileName + " 讀不到", e);
            return null;
        }
    }
}
