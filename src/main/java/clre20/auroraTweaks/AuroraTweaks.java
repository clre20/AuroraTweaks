package clre20.auroraTweaks;

import clre20.auroraTweaks.command.AuroraTweaksCommand;
import clre20.auroraTweaks.config.Messages;
import clre20.auroraTweaks.config.YamlMerger;
import clre20.auroraTweaks.update.UpdateChecker;
import clre20.auroraTweaks.update.UpdateListener;
import java.lang.reflect.Field;
import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class AuroraTweaks extends JavaPlugin {

    private final Messages messages = new Messages(this);
    private UpdateChecker updateChecker;

    @Override
    public void onLoad() {
        // 新版加的設定項目自動補進舊的 config.yml，原本的值保留
        YamlMerger.loadAndMerge(this, "config.yml");
        reloadConfig();
        if (getConfig().getBoolean("geyser.disable-raknet-rate-limit", true)) {
            System.setProperty("Geyser.RakRateLimitingDisabled", "true");
            getLogger().info("Geyser RakNet 速率限制：已關閉");
        }
    }

    @Override
    public void onEnable() {
        messages.load();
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

        AuroraTweaksCommand command = new AuroraTweaksCommand(this);
        PluginCommand pc = Objects.requireNonNull(getCommand("auroratweaks"));
        pc.setExecutor(command);
        pc.setTabCompleter(command);

        updateChecker = new UpdateChecker(this);
        getServer().getPluginManager().registerEvents(new UpdateListener(this), this);
        if (getConfig().getBoolean("update-checker.check-on-startup", true)) {
            updateChecker.checkOnStartup();
        }
    }

    @Override
    public void onDisable() {
        if (updateChecker != null) {
            updateChecker.shutdown();
        }
    }

    /** 重新讀取 config.yml 與 messages.yml（自動補齊缺少的項目）。開關類設定仍要重開伺服器才會生效。 */
    public void reloadAll() {
        YamlMerger.loadAndMerge(this, "config.yml");
        reloadConfig();
        messages.load();
    }

    public Messages getMessages() {
        return messages;
    }

    public UpdateChecker getUpdateChecker() {
        return updateChecker;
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
