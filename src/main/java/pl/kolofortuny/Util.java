package pl.kolofortuny;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

final class Util {
    static final MiniMessage MM = MiniMessage.miniMessage();

    private Util() {}

    /** MiniMessage bez domyślnej kursywy (do nazw i lore itemów). */
    static Component c(String s) {
        return MM.deserialize("<!italic>" + s);
    }

    static String f1(double d) {
        return String.format(Locale.US, "%.1f", d);
    }

    static String f2(double d) {
        return String.format(Locale.US, "%.2f", d);
    }

    static ItemStack item(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta mt = it.getItemMeta();
        mt.displayName(c(name));
        if (lore.length > 0) {
            mt.lore(Arrays.stream(lore).map(Util::c).toList());
        }
        it.setItemMeta(mt);
        return it;
    }

    static ItemStack filler(Material m) {
        ItemStack it = new ItemStack(m);
        ItemMeta mt = it.getItemMeta();
        mt.setHideTooltip(true);
        it.setItemMeta(mt);
        return it;
    }

    static ItemStack voucher(KoloPlugin pl, int amount) {
        ItemStack it = new ItemStack(Material.PAPER, amount);
        ItemMeta m = it.getItemMeta();
        m.displayName(c("<gradient:#ffd700:#ff8c00><bold>Bon na Koło Fortuny</bold></gradient>"));
        m.lore(java.util.List.of(
                c("<gray>Kliknij nim <yellow>PPM</yellow> w Koło Fortuny,"),
                c("<gray>aby zakręcić i wylosować nagrodę!")));
        m.setItemModel(new NamespacedKey("kolo", "bon"));
        m.setEnchantmentGlintOverride(true);
        m.getPersistentDataContainer().set(pl.keyBon, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    static boolean isVoucher(KoloPlugin pl, ItemStack it) {
        if (it == null || it.getType().isAir() || !it.hasItemMeta()) return false;
        return it.getItemMeta().getPersistentDataContainer().has(pl.keyBon, PersistentDataType.BYTE);
    }

    static Component nameOf(ItemStack it) {
        ItemMeta m = it.getItemMeta();
        Component n = (m != null && m.hasDisplayName())
                ? m.displayName()
                : Component.translatable(it.getType().translationKey());
        return n.append(Component.text(" x" + it.getAmount(), NamedTextColor.GRAY));
    }

    static String rarity(double pct) {
        if (pct <= 3) return "<gold>Legendarny";
        if (pct <= 10) return "<light_purple>Epicki";
        if (pct <= 25) return "<aqua>Rzadki";
        if (pct <= 50) return "<green>Niezwykły";
        return "<gray>Zwykły";
    }

    static void give(Player p, ItemStack it) {
        Map<Integer, ItemStack> left = p.getInventory().addItem(it);
        for (ItemStack rest : left.values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), rest);
        }
    }
}
