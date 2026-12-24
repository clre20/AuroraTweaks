package clre20.auroraTweaks;

import java.lang.reflect.Field;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class AuroraTweaks extends JavaPlugin {

    @Override
    public void onLoad() {
        saveDefaultConfig();
        // 新版加的設定項目自動補進舊的 config.yml，原本的值保留
        getConfig().options().copyDefaults(true);
        saveConfig();
        if (getConfig().getBoolean("geyser.disable-raknet-rate-limit", true)) {
            System.setProperty("Geyser.RakRateLimitingDisabled", "true");
            getLogger().info("Geyser RakNet 速率限制：已關閉");
        }
    }

    @Override
    public void onEnable() {
        if (getConfig().getBoolean("connection-throttle.disable", true)) {
            disableConnectionThrottle();
        }
        if (getConfig().getBoolean("merchant-return.enabled", true)) {
            getServer().getPluginManager().registerEvents(new MerchantReturn(this), this);
            getLogger().info("交易介面退回物品：已啟用 (背包 → 腳下)");
        }
        if (getConfig().getBoolean("skin-placeholder.enabled", true)) {
            // 本插件是 STARTUP 載入，比 PlaceholderAPI 早啟用；等伺服器開完再註冊
            getServer().getScheduler().runTask(this, this::registerSkinPlaceholder);
        }
    }

    private void registerSkinPlaceholder() {
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") == null) {
            getLogger().warning("找不到 PlaceholderAPI，皮膚貼圖佔位符沒有註冊");
            return;
        }
        String fallback = getConfig().getString("skin-placeholder.fallback-texture", SkinPlaceholder.STEVE);
        if (new SkinPlaceholder(this, fallback).register()) {
            getLogger().info("皮膚貼圖佔位符：已註冊 %auroratweaks_skin_url%");
        }
    }

    private void disableConnectionThrottle() {
        long before = Bukkit.getConnectionThrottle();
        try {
            Field field = Bukkit.getServer().getClass().getDeclaredField("configuration");
            field.setAccessible(true);
            ((YamlConfiguration) field.get(Bukkit.getServer())).set("settings.connection-throttle", -1);
            getLogger().info("連線頻率限制 connection-throttle：" + before + " → " + Bukkit.getConnectionThrottle() + " (只改記憶體，不寫回 bukkit.yml)");
        } catch (ClassCastException | ReflectiveOperationException e) {
            getLogger().severe("無法關閉連線頻率限制：" + e);
        }
    }
}
