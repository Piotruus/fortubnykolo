package pl.kolofortuny;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/** Wszystkie GUI: lista kół, ustawienia (panel admina) i edytor dropu. */
final class Menus implements Listener {

    static final class Menu implements InventoryHolder {
        enum K { LIST, SETTINGS, EDIT }

        final K k;
        final Wheel w;
        Inventory inv;

        Menu(K k, Wheel w) {
            this.k = k;
            this.w = w;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private final KoloPlugin pl;

    Menus(KoloPlugin pl) {
        this.pl = pl;
    }

    // ---------------- otwieranie / rysowanie ----------------
    void open(Player p, Menu.K k, Wheel w) {
        int size;
        Component title;
        switch (k) {
            case LIST -> {
                size = 54;
                title = Util.c("<gradient:#ffd700:#ff8c00><bold>Koło Fortuny - panel admina");
            }
            case SETTINGS -> {
                size = 27;
                title = Util.c("<gold>Ustawienia koła: <yellow>" + w.id);
            }
            default -> {
                size = 27;
                title = Util.c("<gold>Drop koła: <yellow>" + w.id);
            }
        }
        Menu m = new Menu(k, w);
        m.inv = Bukkit.createInventory(m, size, title);
        render(m);
        p.openInventory(m.inv);
    }

    private void render(Menu m) {
        Inventory inv = m.inv;
        inv.clear();
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, Util.filler(Material.BLACK_STAINED_GLASS_PANE));
        }
        switch (m.k) {
            case LIST -> rList(m);
            case SETTINGS -> rSettings(m);
            case EDIT -> rEdit(m);
        }
    }

    private void rList(Menu m) {
        Inventory inv = m.inv;
        int i = 0;
        for (Wheel w : pl.mgr.wheels.values()) {
            if (i >= 45) break;
            inv.setItem(i++, Util.item(Material.NETHER_STAR, "<yellow>" + w.id,
                    "<gray>Świat: <white>" + w.world,
                    "<gray>Pozycja: <white>" + Util.f1(w.x) + ", " + Util.f1(w.y) + ", " + Util.f1(w.z),
                    "<gray>Powiększenie: <white>x" + Util.f2(w.scale),
                    "",
                    "<green>Klik: <white>ustawienia"));
        }
        inv.setItem(45, Util.item(Material.PAPER, "<gold>Weź 1 Bon na koło", "<gray>Do testów - trafia do Twojego ekwipunku."));
        inv.setItem(49, Util.item(Material.LIME_CONCRETE, "<green><bold>+ Postaw nowe Koło Fortuny",
                "<gray>Pojawi się 2.5 bloku przed Tobą,", "<gray>zwrócone w Twoją stronę."));
        inv.setItem(53, Util.item(Material.BARRIER, "<red>Zamknij"));
    }

    private void rSettings(Menu m) {
        Wheel w = m.w;
        Inventory inv = m.inv;
        inv.setItem(0, Util.item(Material.ARROW, "<gray>« Lista kół"));
        inv.setItem(4, Util.item(Material.FIREWORK_ROCKET, "<green>Testowe kręcenie", "<gray>Za darmo, bez bonu."));
        inv.setItem(10, Util.item(Material.RED_CONCRETE, "<red>Zmniejsz koło", "<gray>-0.25  <dark_gray>(Shift: -1)"));
        inv.setItem(11, Util.item(Material.SPYGLASS, "<gold>Powiększenie: <yellow>x" + Util.f2(w.scale),
                "<gray>Obrys i hitbox dopasowują się automatycznie."));
        inv.setItem(12, Util.item(Material.LIME_CONCRETE, "<green>Powiększ koło", "<gray>+0.25  <dark_gray>(Shift: +1)"));
        inv.setItem(14, Util.item(Material.ORANGE_CONCRETE, "<yellow>Obróć w lewo", "<gray>-15°  <dark_gray>(Shift: -90°)"));
        inv.setItem(15, Util.item(Material.COMPASS, "<gold>Obrót: <yellow>" + Util.f1(w.yaw) + "°"));
        inv.setItem(16, Util.item(Material.ORANGE_CONCRETE, "<yellow>Obróć w prawo", "<gray>+15°  <dark_gray>(Shift: +90°)"));
        inv.setItem(18, Util.item(Material.LIGHT_BLUE_CONCRETE, "<aqua>Niżej", "<gray>-0.25  <dark_gray>(Shift: -1)"));
        inv.setItem(19, Util.item(Material.LADDER, "<gold>Wysokość Y: <yellow>" + Util.f2(w.y)));
        inv.setItem(20, Util.item(Material.LIGHT_BLUE_CONCRETE, "<aqua>Wyżej", "<gray>+0.25  <dark_gray>(Shift: +1)"));
        inv.setItem(22, Util.item(Material.CHEST, "<gold><bold>Edytuj drop", "<gray>To samo co Shift + PPM na kole."));
        inv.setItem(24, Util.item(Material.ENDER_PEARL, "<light_purple>Przenieś przede mnie", "<gray>Koło stanie 2.5 bloku przed Tobą."));
        inv.setItem(25, Util.item(Material.RECOVERY_COMPASS, "<aqua>Teleportuj do koła"));
        inv.setItem(26, Util.item(Material.TNT, "<red><bold>Usuń koło", "<gray>Przytrzymaj <yellow>Shift</yellow> i kliknij."));
    }

    private void rEdit(Menu m) {
        Wheel w = m.w;
        Inventory inv = m.inv;
        int total = w.totalWeight();
        inv.setItem(0, Util.item(Material.ARROW, "<gray>« Ustawienia koła"));
        inv.setItem(4, Util.item(Material.BOOK, "<gold><bold>Edytor dropu",
                "<gray>Weź item na kursor i kliknij slot,",
                "<gray>aby ustawić nagrodę (kursor zostaje).",
                "",
                "<yellow>LPM / PPM <gray>(pusty kursor): szansa +1 / -1",
                "<yellow>Shift + LPM / PPM: <gray>+10 / -10",
                "<yellow>Q: <gray>usuń nagrodę ze slotu"));
        for (int i = 0; i < Wheel.N; i++) {
            inv.setItem(9 + i, rewardIcon(w, i, total));
        }
        inv.setItem(22, Util.item(Material.CLOCK, "<gold>Suma wag: <yellow>" + total,
                "<gray>Szansa = waga slotu / suma wag."));
    }

    private ItemStack rewardIcon(Wheel w, int i, int total) {
        ItemStack it = w.items[i];
        if (it == null) {
            return Util.item(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "<gray>Pusty slot #" + (i + 1),
                    "<yellow>Kliknij z itemem na kursorze,", "<yellow>aby ustawić nagrodę.");
        }
        ItemStack c = it.clone();
        ItemMeta mt = c.getItemMeta();
        List<Component> lore = mt.hasLore() ? new ArrayList<>(mt.lore()) : new ArrayList<>();
        double pct = 100.0 * w.weights[i] / Math.max(1, total);
        lore.add(Component.empty());
        lore.add(Util.c("<gold>Slot #" + (i + 1)));
        lore.add(Util.c("<gray>Waga: <white>" + w.weights[i]));
        lore.add(Util.c("<gray>Szansa: <yellow>" + Util.f1(pct) + "%"));
        lore.add(Util.c("<gray>Rzadkość: " + Util.rarity(pct)));
        mt.lore(lore);
        c.setItemMeta(mt);
        return c;
    }

    // ---------------- obsługa kliknięć ----------------
    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof Menu m)) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;
        boolean inTop = e.getClickedInventory() == top;
        if (inTop || e.isShiftClick() || e.getClick() == ClickType.DOUBLE_CLICK
                || e.getAction() == InventoryAction.COLLECT_TO_CURSOR
                || e.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            e.setCancelled(true);
        }
        if (!inTop) return;
        int s = e.getSlot();
        switch (m.k) {
            case LIST -> cList(m, p, s);
            case SETTINGS -> cSettings(m, p, s, e.isShiftClick());
            case EDIT -> cEdit(m, p, s, e);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof Menu)) return;
        for (int s : e.getRawSlots()) {
            if (s < top.getSize()) {
                e.setCancelled(true);
                return;
            }
        }
    }

    private void click(Player p) {
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.3f);
    }

    private void cList(Menu m, Player p, int s) {
        List<Wheel> list = new ArrayList<>(pl.mgr.wheels.values());
        if (s < 45 && s < list.size()) {
            click(p);
            open(p, Menu.K.SETTINGS, list.get(s));
        } else if (s == 45) {
            Util.give(p, Util.voucher(pl, 1));
            click(p);
        } else if (s == 49) {
            Wheel w = pl.mgr.create(placeLoc(p));
            click(p);
            open(p, Menu.K.SETTINGS, w);
        } else if (s == 53) {
            p.closeInventory();
        }
    }

    private void cSettings(Menu m, Player p, int s, boolean shift) {
        Wheel w = m.w;
        boolean changed = false;
        switch (s) {
            case 0 -> {
                open(p, Menu.K.LIST, null);
                return;
            }
            case 4 -> {
                p.closeInventory();
                pl.mgr.trySpin(p, w, true);
                return;
            }
            case 10 -> {
                w.scale = Math.max(0.5, w.scale - (shift ? 1.0 : 0.25));
                changed = true;
            }
            case 12 -> {
                w.scale = Math.min(12.0, w.scale + (shift ? 1.0 : 0.25));
                changed = true;
            }
            case 14 -> {
                w.yaw = norm(w.yaw - (shift ? 90f : 15f));
                changed = true;
            }
            case 16 -> {
                w.yaw = norm(w.yaw + (shift ? 90f : 15f));
                changed = true;
            }
            case 18 -> {
                w.y -= shift ? 1.0 : 0.25;
                changed = true;
            }
            case 20 -> {
                w.y += shift ? 1.0 : 0.25;
                changed = true;
            }
            case 22 -> {
                open(p, Menu.K.EDIT, w);
                return;
            }
            case 24 -> {
                Location l = placeLoc(p);
                w.world = l.getWorld().getName();
                w.x = l.getX();
                w.y = l.getY();
                w.z = l.getZ();
                w.yaw = l.getYaw();
                changed = true;
            }
            case 25 -> {
                Location l = w.location();
                if (l != null) {
                    Vector f = w.forward();
                    Location t = l.clone().add(f.clone().multiply(2.5));
                    t.setDirection(f.clone().multiply(-1));
                    p.closeInventory();
                    p.teleport(t);
                }
                return;
            }
            case 26 -> {
                if (shift) {
                    pl.mgr.remove(w);
                    open(p, Menu.K.LIST, null);
                } else {
                    p.sendMessage(Util.c("<red>Przytrzymaj Shift, aby usunąć koło."));
                }
                return;
            }
            default -> {
                return;
            }
        }
        if (changed) {
            click(p);
            w.spawn(pl);
            pl.mgr.save();
            render(m);
        }
    }

    private void cEdit(Menu m, Player p, int s, InventoryClickEvent e) {
        Wheel w = m.w;
        if (s == 0) {
            open(p, Menu.K.SETTINGS, w);
            return;
        }
        if (s < 9 || s > 16) return;
        int i = s - 9;
        ItemStack cur = e.getCursor();
        if (cur != null && !cur.getType().isAir()) {
            w.items[i] = cur.clone();
            if (w.weights[i] <= 0) w.weights[i] = 10;
        } else if (w.items[i] != null) {
            switch (e.getClick()) {
                case LEFT -> w.weights[i] += 1;
                case RIGHT -> w.weights[i] = Math.max(1, w.weights[i] - 1);
                case SHIFT_LEFT -> w.weights[i] += 10;
                case SHIFT_RIGHT -> w.weights[i] = Math.max(1, w.weights[i] - 10);
                case DROP, CONTROL_DROP -> w.items[i] = null;
                default -> {
                    return;
                }
            }
        } else {
            return;
        }
        click(p);
        pl.mgr.save();
        w.refreshItems();
        render(m);
    }

    // ---------------- pomocnicze ----------------
    private static float norm(float yaw) {
        float y = yaw % 360f;
        if (y > 180f) y -= 360f;
        if (y <= -180f) y += 360f;
        return y;
    }

    /** Miejsce 2.5 bloku przed graczem, koło zwrócone przodem do gracza. */
    private Location placeLoc(Player p) {
        Vector d = p.getLocation().getDirection().setY(0);
        if (d.lengthSquared() < 1.0e-4) d = new Vector(0, 0, 1);
        d.normalize();
        Location l = p.getLocation().clone().add(d.clone().multiply(2.5));
        l.setDirection(d.clone().multiply(-1));
        l.setPitch(0f);
        return l;
    }
}
