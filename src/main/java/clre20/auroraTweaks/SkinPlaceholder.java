package clre20.auroraTweaks;

import java.net.URL;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * %auroratweaks_skin_url%：在線玩家目前皮膚的貼圖網址。
 * 給 DecentHolograms 的 PLAYER_HEAD (...) 用：網址超過 16 字會直接用貼圖組頭顱，不會去查 Mojang，
 * 所以基岩版 (名字有 .) 或還沒載入皮膚的玩家不會再噴查詢失敗的警告，改顯示 fallback-texture。
 */
final class SkinPlaceholder extends PlaceholderExpansion {

    /** Minecraft 預設 Steve 皮膚 */
    static final String STEVE = "http://textures.minecraft.net/texture/31f477eb1a7beee631c2ca64d06f8f68fa93a3386d04452ab27f43acdf1b60cb";

    private final AuroraTweaks plugin;
    private final String fallback;

    SkinPlaceholder(AuroraTweaks plugin, String fallback) {
        this.plugin = plugin;
        this.fallback = fallback == null || fallback.isBlank() ? STEVE : fallback;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "auroratweaks";
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getPluginMeta().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer offline, @NotNull String params) {
        if (!params.equalsIgnoreCase("skin_url")) {
            return null;
        }
        Player player = offline == null ? null : offline.getPlayer();
        if (player == null) {
            return fallback;
        }
        URL skin = player.getPlayerProfile().getTextures().getSkin();
        return skin == null ? fallback : skin.toString();
    }
}
