package clre20.auroraTweaks.update;

import clre20.auroraTweaks.AuroraTweaks;
import clre20.auroraTweaks.command.AuroraTweaksCommand;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/** 具備 auroratweaks.version 權限的管理員登入 3 秒後，若有新版本則提醒。 */
public final class UpdateListener implements Listener {

    private static final long DELAY_TICKS = 60L;

    private final AuroraTweaks plugin;

    public UpdateListener(AuroraTweaks plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        // 有 HttpHub 時由它統一提醒，避免重複
        if (!plugin.getConfig().getBoolean("update-checker.notify-on-join", true)
                || !plugin.getConfig().getBoolean("update-checker.check-on-startup", true)
                || plugin.getServer().getPluginManager().isPluginEnabled("HttpHub")) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission(AuroraTweaksCommand.PERM_VERSION)) {
            return;
        }
        UUID uuid = player.getUniqueId();
        plugin.getUpdateChecker().check(r -> {
            if (r.status() != UpdateChecker.Status.OUTDATED) {
                return;
            }
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                Player online = plugin.getServer().getPlayer(uuid);
                if (online != null) {
                    plugin.getMessages().send(online, "update.join-notify", "current", r.current(), "latest", r.latest(), "url", UpdateChecker.RELEASES_URL);
                }
            }, DELAY_TICKS);
        });
    }
}
