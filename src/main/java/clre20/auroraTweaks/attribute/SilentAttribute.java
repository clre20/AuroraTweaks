package clre20.auroraTweaks.attribute;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;

/**
 * 直接用 API 加減屬性修飾器，取代 Skript 呼叫原版 /attribute 指令（那會在主控台留下每一行回應）。
 * 修飾器不存在時移除不會出錯；新增時若已有同名修飾器會先換掉。
 */
public final class SilentAttribute {

    /** 數值上限，避免打錯數字把屬性設成天文數字 */
    public static final double MAX_AMOUNT = 1_000_000;

    public enum Result { OK, BAD_ATTRIBUTE, BAD_KEY, BAD_AMOUNT, BAD_OPERATION, NOT_SUPPORTED }

    private SilentAttribute() {
    }

    public static Attribute attribute(String id) {
        NamespacedKey key = NamespacedKey.fromString(id.toLowerCase(Locale.ROOT));
        return key == null ? null : Registry.ATTRIBUTE.get(key);
    }

    public static NamespacedKey key(String id) {
        return NamespacedKey.fromString(id.toLowerCase(Locale.ROOT));
    }

    /** 對應原版指令的 add_value / add_multiplied_base / add_multiplied_total */
    public static AttributeModifier.Operation operation(String id) {
        return switch (id.toLowerCase(Locale.ROOT)) {
            case "add_value" -> AttributeModifier.Operation.ADD_NUMBER;
            case "add_multiplied_base" -> AttributeModifier.Operation.ADD_SCALAR;
            case "add_multiplied_total" -> AttributeModifier.Operation.MULTIPLY_SCALAR_1;
            default -> null;
        };
    }

    public static Result remove(Player player, String attributeId, String keyId) {
        Attribute attribute = attribute(attributeId);
        if (attribute == null) return Result.BAD_ATTRIBUTE;
        NamespacedKey key = key(keyId);
        if (key == null) return Result.BAD_KEY;
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return Result.NOT_SUPPORTED;
        removeKey(instance, key);
        return Result.OK;
    }

    public static Result add(Player player, String attributeId, String keyId, String amountText, String operationId) {
        Attribute attribute = attribute(attributeId);
        if (attribute == null) return Result.BAD_ATTRIBUTE;
        NamespacedKey key = key(keyId);
        if (key == null) return Result.BAD_KEY;
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            return Result.BAD_AMOUNT;
        }
        if (!Double.isFinite(amount) || Math.abs(amount) > MAX_AMOUNT) return Result.BAD_AMOUNT;
        AttributeModifier.Operation op = operation(operationId);
        if (op == null) return Result.BAD_OPERATION;
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return Result.NOT_SUPPORTED;
        removeKey(instance, key);
        instance.addModifier(new AttributeModifier(key, amount, op, EquipmentSlotGroup.ANY));
        return Result.OK;
    }

    private static void removeKey(AttributeInstance instance, NamespacedKey key) {
        List<AttributeModifier> matches = new ArrayList<>();
        for (AttributeModifier m : instance.getModifiers()) {
            if (key.equals(m.getKey())) matches.add(m);
        }
        for (AttributeModifier m : matches) instance.removeModifier(m);
    }
}
