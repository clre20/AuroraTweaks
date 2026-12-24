package clre20.auroraTweaks.command;

import clre20.auroraTweaks.AuroraTweaks;
import clre20.auroraTweaks.attribute.SilentAttribute;
import clre20.auroraTweaks.update.UpdateChecker;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.bukkit.Registry;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

/**
 * /auroratweaks help | reload | version | attr ...
 * attr 成功時不輸出任何文字（給 Skript 用，避免主控台被洗版），失敗才回錯誤。
 */
public final class AuroraTweaksCommand implements TabExecutor {

    public static final String PERM_RELOAD = "auroratweaks.reload";
    public static final String PERM_VERSION = "auroratweaks.version";
    public static final String PERM_ATTR = "auroratweaks.attr";

    private static final Pattern UUID_PATTERN = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final List<String> OPERATIONS = List.of("add_value", "add_multiplied_base", "add_multiplied_total");

    private final AuroraTweaks plugin;

    public AuroraTweaksCommand(AuroraTweaks plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                if (!check(sender, PERM_RELOAD)) return true;
                plugin.reloadAll();
                plugin.getMessages().send(sender, "command.reloaded");
            }
            case "version" -> {
                if (!check(sender, PERM_VERSION)) return true;
                version(sender);
            }
            case "attr" -> {
                if (!check(sender, PERM_ATTR)) return true;
                attr(sender, label, args);
            }
            default -> plugin.getMessages().sendList(sender, "command.help", "label", label);
        }
        return true;
    }

    private boolean check(CommandSender sender, String perm) {
        if (sender.hasPermission(perm)) return true;
        plugin.getMessages().send(sender, "command.no-permission");
        return false;
    }

    private void version(CommandSender sender) {
        plugin.getMessages().send(sender, "update.checking");
        plugin.getUpdateChecker().check(r -> {
            String key = switch (r.status()) {
                case OUTDATED -> "update.outdated";
                case UP_TO_DATE -> "update.up-to-date";
                case DEV_BUILD -> "update.dev-build";
                case NO_RELEASE -> "update.no-release";
                case FAILED -> "update.failed";
            };
            plugin.getMessages().send(sender, key, "current", r.current(), "latest", r.latest() == null ? "" : r.latest(), "url", UpdateChecker.RELEASES_URL);
        });
    }

    /** attr <玩家|UUID> <屬性> <名稱> remove ／ attr <玩家|UUID> <屬性> <名稱> <數值> <運算> */
    private void attr(CommandSender sender, String label, String[] args) {
        boolean remove = args.length == 5 && args[4].equalsIgnoreCase("remove");
        if (!remove && args.length != 6) {
            plugin.getMessages().send(sender, "attr.usage", "label", label);
            return;
        }
        Player target = UUID_PATTERN.matcher(args[1]).matches()
                ? plugin.getServer().getPlayer(UUID.fromString(args[1]))
                : plugin.getServer().getPlayerExact(args[1]);
        if (target == null) {
            plugin.getMessages().send(sender, "attr.player-offline", "player", args[1]);
            return;
        }
        SilentAttribute.Result result = remove
                ? SilentAttribute.remove(target, args[2], args[3])
                : SilentAttribute.add(target, args[2], args[3], args[4], args[5]);
        switch (result) {
            case OK -> { }
            case BAD_ATTRIBUTE -> plugin.getMessages().send(sender, "attr.bad-attribute", "value", args[2]);
            case BAD_KEY -> plugin.getMessages().send(sender, "attr.bad-key", "value", args[3]);
            case BAD_AMOUNT -> plugin.getMessages().send(sender, "attr.bad-amount", "value", args[4], "max", String.valueOf((long) SilentAttribute.MAX_AMOUNT));
            case BAD_OPERATION -> plugin.getMessages().send(sender, "attr.bad-operation", "value", args[5]);
            case NOT_SUPPORTED -> plugin.getMessages().send(sender, "attr.not-supported", "player", target.getName(), "value", args[2]);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.add("help");
            if (sender.hasPermission(PERM_RELOAD)) options.add("reload");
            if (sender.hasPermission(PERM_VERSION)) options.add("version");
            if (sender.hasPermission(PERM_ATTR)) options.add("attr");
        } else if (args[0].equalsIgnoreCase("attr") && sender.hasPermission(PERM_ATTR)) {
            switch (args.length) {
                case 2 -> plugin.getServer().getOnlinePlayers().forEach(p -> options.add(p.getName()));
                case 3 -> Registry.ATTRIBUTE.forEach(a -> options.add(a.getKey().toString()));
                case 4 -> options.add("penguin:");
                case 5 -> options.add("remove");
                case 6 -> options.addAll(OPERATIONS);
                default -> { }
            }
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(prefix)).limit(100).toList();
    }
}
