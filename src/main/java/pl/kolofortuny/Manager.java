package pl.kolofortuny;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.HashMap;

final class Manager {
    final KoloPlugin pl;
    final Map<String, Wheel> wheels = new LinkedHashMap<>();
    final Map<UUID, List<ItemStack>> pending = new HashMap<>();
    final Random rnd = new Random();
    private final File fWheels;
    private final File fData;

    Manager(KoloPlugin pl) {
        this.pl = pl;
        pl.getDataFolder().mkdirs();
        fWheels = new File(pl.getDataFolder(), "wheels.yml");
        fData = new File(pl.getDataFolder(), "data.yml");
    }

    // ---------------- zapis / odczyt ----------------
    void load() {
        wheels.clear();
        pending.clear();
        YamlConfiguration y = YamlConfiguration.loadConfiguration(fWheels);
        ConfigurationSection root = y.getConfigurationSection("wheels");
        if (root != null) {
            for (String id : root.getKeys(false)) {
                ConfigurationSection c = root.getConfigurationSection(id);
                if (c == null) continue;
                Wheel w = new Wheel(id);
                w.world = c.getString("world", "world");
                w.x = c.getDouble("x");
                w.y = c.getDouble("y");
                w.z = c.getDouble("z");
                w.yaw = (float) c.getDouble("yaw");
                w.scale = c.getDouble("scale", 3.0);
                ConfigurationSection it = c.getConfigurationSection("items");
                if (it != null) {
                    for (String k : it.getKeys(false)) {
                        int i;
                        try {
                            i = Integer.parseInt(k);
                        } catch (NumberFormatException ex) {
                            continue;
                        }
                        if (i < 0 || i >= Wheel.N) continue;
                        w.items[i] = it.getItemStack(k + ".item");
                        w.weights[i] = Math.max(1, it.getInt(k + ".w", 10));
                    }
                }
                wheels.put(id, w);
            }
        }
        YamlConfiguration d = YamlConfiguration.loadConfiguration(fData);
        ConfigurationSection pe = d.getConfigurationSection("pending");
        if (pe != null) {
            for (String u : pe.getKeys(false)) {
                try {
                    List<ItemStack> l = new ArrayList<>();
                    for (Object ob : pe.getList(u, List.of())) {
                        if (ob instanceof ItemStack st) l.add(st);
                    }
                    pending.put(UUID.fromString(u), l);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Wheel w : wheels.values()) {
            String b = "wheels." + w.id + ".";
            y.set(b + "world", w.world);
            y.set(b + "x", w.x);
            y.set(b + "y", w.y);
            y.set(b + "z", w.z);
            y.set(b + "yaw", (double) w.yaw);
            y.set(b + "scale", w.scale);
            for (int i = 0; i < Wheel.N; i++) {
                if (w.items[i] != null) {
                    y.set(b + "items." + i + ".item", w.items[i]);
                    y.set(b + "items." + i + ".w", w.weights[i]);
                }
            }
        }
        try {
            y.save(fWheels);
        } catch (IOException e) {
            pl.getLogger().warning("Nie można zapisać wheels.yml: " + e.getMessage());
        }
        YamlConfiguration d = new YamlConfiguration();
        for (Map.Entry<UUID, List<ItemStack>> e : pending.entrySet()) {
            if (!e.getValue().isEmpty()) d.set("pending." + e.getKey(), e.getValue());
        }
        try {
            d.save(fData);
        } catch (IOException e) {
            pl.getLogger().warning("Nie można zapisać data.yml: " + e.getMessage());
        }
    }

    // ---------------- zarządzanie kołami ----------------
    Wheel create(Location l) {
        int n = 1;
        while (wheels.containsKey("kolo" + n)) n++;
        Wheel w = new Wheel("kolo" + n);
        w.world = l.getWorld().getName();
        w.x = l.getX();
        w.y = l.getY();
        w.z = l.getZ();
        w.yaw = l.getYaw();
        wheels.put(w.id, w);
        save();
        w.spawn(pl);
        return w;
    }

    void remove(Wheel w) {
        w.despawn();
        wheels.remove(w.id);
        save();
    }

    void spawnAll() {
        for (Wheel w : wheels.values()) {
            try {
                Location l = w.location();
                if (l == null) continue;
                l.getWorld().getChunkAt(l); // wymuś załadowanie chunka
                w.spawn(pl);
            } catch (Exception ex) {
                pl.getLogger().warning("Nie udało się postawić koła " + w.id + ": " + ex.getMessage());
            }
        }
    }

    void despawnAll() {
        for (Wheel w : wheels.values()) w.despawn();
    }

    // ---------------- kręcenie ----------------
    void trySpin(Player p, Wheel w, boolean free) {
        if (w.spinning) {
            p.sendMessage(pl.msg("busy"));
            return;
        }
        int total = w.totalWeight();
        if (total == 0) {
            p.sendMessage(pl.msg("empty-wheel"));
            return;
        }
        if (!free && pl.getConfig().getBoolean("wheel.require-voucher", true)) {
            ItemStack h = p.getInventory().getItemInMainHand();
            if (!Util.isVoucher(pl, h)) {
                p.sendMessage(pl.msg("need-voucher"));
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                return;
            }
            ItemStack rest = h.clone();
            rest.setAmount(h.getAmount() - 1);
            p.getInventory().setItemInMainHand(rest.getAmount() <= 0 ? null : rest);
        }
        int r = rnd.nextInt(total);
        int win = -1;
        for (int i = 0; i < Wheel.N; i++) {
            if (w.items[i] == null) continue;
            r -= Math.max(1, w.weights[i]);
            if (r < 0) {
                win = i;
                break;
            }
        }
        if (win < 0) return;
        double pct = 100.0 * Math.max(1, w.weights[win]) / total;
        w.spin(pl, p.getUniqueId(), win, w.items[win].clone(), pct);
    }

    /** Wywoływane po zakończeniu animacji. */
    void reward(UUID who, ItemStack res, double pct, Wheel w) {
        Player p = Bukkit.getPlayer(who);
        if (p == null) {
            pending.computeIfAbsent(who, k -> new ArrayList<>()).add(res);
            save();
            return;
        }
        Util.give(p, res.clone());
        p.showTitle(Title.title(pl.msg("won-title"), Util.nameOf(res)));
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        double lim = pl.getConfig().getDouble("wheel.broadcast-below-percent", 10.0);
        if (pct <= lim) {
            Component msg = Component.empty()
                    .append(pl.msg("broadcast-pre", "player", p.getName()))
                    .append(Util.nameOf(res))
                    .append(pl.msg("broadcast-post", "chance", Util.f1(pct)));
            Bukkit.broadcast(msg);
        }
    }

    void deliverPending(Player p) {
        List<ItemStack> l = pending.remove(p.getUniqueId());
        if (l == null || l.isEmpty()) return;
        for (ItemStack it : l) {
            Util.give(p, it);
            p.sendMessage(Util.c("<green>Odebrano nagrodę z koła: ").append(Util.nameOf(it)));
        }
        save();
    }
}
