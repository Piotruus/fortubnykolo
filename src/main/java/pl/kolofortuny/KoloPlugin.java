package pl.kolofortuny;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class KoloPlugin extends JavaPlugin {

    NamespacedKey keyBon;
    NamespacedKey keyObj;
    Manager mgr;
    Menus menus;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        keyBon = new NamespacedKey(this, "bon");
        keyObj = new NamespacedKey(this, "wheel");
        mgr = new Manager(this);
        mgr.load();
        menus = new Menus(this);
        getServer().getPluginManager().registerEvents(new Events(this), this);
        getServer().getPluginManager().registerEvents(menus, this);
        Cmd cmd = new Cmd(this);
        PluginCommand pc = getCommand("kolo");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }
        // światy są już załadowane po starcie - stawiamy koła
        Bukkit.getScheduler().runTask(this, mgr::spawnAll);
    }

    @Override
    public void onDisable() {
        if (mgr != null) {
            mgr.despawnAll();
            mgr.save();
        }
    }

    /** Wiadomość z config.yml (MiniMessage) z podmianą {klucz} -> wartość. */
    Component msg(String key, String... kv) {
        String s = getConfig().getString("messages." + key, key);
        for (int i = 0; i + 1 < kv.length; i += 2) {
            s = s.replace("{" + kv[i] + "}", kv[i + 1]);
        }
        return Util.MM.deserialize(s);
    }

    void sendPack(Player p) {
        String url = getConfig().getString("resource-pack.url", "");
        if (url == null || url.isBlank()) return;
        String sha = getConfig().getString("resource-pack.sha1", "").trim();
        boolean force = getConfig().getBoolean("resource-pack.required", false);
        try {
            if (sha.length() == 40) {
                byte[] hash = new byte[20];
                for (int i = 0; i < 20; i++) {
                    hash[i] = (byte) Integer.parseInt(sha.substring(i * 2, i * 2 + 2), 16);
                }
                p.setResourcePack(url, hash, force);
            } else {
                p.setResourcePack(url);
            }
        } catch (Exception ex) {
            getLogger().warning("Nie udało się wysłać paczki tekstur: " + ex.getMessage());
        }
    }
}
