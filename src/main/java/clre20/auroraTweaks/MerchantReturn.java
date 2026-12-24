package clre20.auroraTweaks;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** 關閉交易介面時，交易欄的物品先放進背包，放不下的掉在腳下 (只有本人撿得到)。 */
final class MerchantReturn implements Listener {

    private final AuroraTweaks plugin;

    MerchantReturn(AuroraTweaks plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        Inventory inv = event.getInventory();
        if (inv.getType() != InventoryType.MERCHANT || !(event.getPlayer() instanceof Player player)) {
            return;
        }
        List<ItemStack> leftover = new ArrayList<>();
        for (int slot = 0; slot < 2; slot++) {
            ItemStack item = inv.getItem(slot);
            if (item != null && !item.isEmpty()) {
                inv.setItem(slot, null);
                leftover.addAll(player.getInventory().addItem(item).values());
            }
        }
        if (leftover.isEmpty()) {
            return;
        }
        for (ItemStack item : leftover) {
            Item dropped = player.getWorld().dropItem(player.getLocation(), item);
            dropped.setOwner(player.getUniqueId());
            dropped.setPickupDelay(0);
        }
        send(player, "merchant-return.message-dropped", count(leftover));
    }

    private void send(Player player, String path, int amount) {
        String text = plugin.getConfig().getString(path, "");
        if (!text.isEmpty()) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(text.replace("{amount}", String.valueOf(amount))));
        }
    }

    private static int count(Collection<ItemStack> items) {
        return items.stream().mapToInt(ItemStack::getAmount).sum();
    }
}
