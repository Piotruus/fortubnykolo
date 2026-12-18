package pl.kolofortuny;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

final class Events implements Listener {
    private final KoloPlugin pl;

    Events(KoloPlugin pl) {
        this.pl = pl;
    }

    /** PPM w koło: kręcenie (z bonem) albo Shift + PPM (admin) = edycja dropu. */
    @EventHandler
    public void onInteract(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof Interaction ia)) return;
        String id = ia.getPersistentDataContainer().get(pl.keyObj, PersistentDataType.STRING);
        if (id == null) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        Wheel w = pl.mgr.wheels.get(id);
        if (w == null) return;
        Player p = e.getPlayer();
        if (p.isSneaking() && p.hasPermission("kolo.admin")) {
            pl.menus.open(p, Menus.Menu.K.EDIT, w);
            return;
        }
        if (!p.hasPermission("kolo.use")) {
            p.sendMessage(pl.msg("no-perm"));
            return;
        }
        pl.mgr.trySpin(p, w, false);
    }

    /** Odbijanie od koła: nie da się przez nie przejść (domyślnie 0.25 bloku od krawędzi). */
    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        if (!pl.getConfig().getBoolean("repel.enabled", true)) return;
        if (!e.hasChangedPosition()) return;
        Player p = e.getPlayer();
        if (p.getGameMode() == GameMode.SPECTATOR || p.hasPermission("kolo.bypass")) return;
        Location to = e.getTo();
        Location from = e.getFrom();
        double margin = pl.getConfig().getDouble("repel.distance", 0.25);
        for (Wheel w : pl.mgr.wheels.values()) {
            if (!w.blocks(to, margin)) continue;
            Vector out = w.outward(to);
            if (w.blocks(from, margin)) {
                // gracz już jest w strefie (np. koło postawiono obok niego) - pozwól mu tylko wyjść
                Vector mv = to.toVector().subtract(from.toVector());
                if (mv.dot(out) >= 0) continue;
            }
            e.setCancelled(true);
            p.setVelocity(out.multiply(0.28).setY(0.1));
            return;
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(pl, () -> pl.sendPack(p), 40L);
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (p.isOnline()) pl.mgr.deliverPending(p);
        }, 60L);
    }

    /** Encje display są nietrwałe - po załadowaniu chunka stawiamy je ponownie. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        for (Wheel w : pl.mgr.wheels.values()) {
            if (!w.world.equals(e.getWorld().getName())) continue;
            if (((int) Math.floor(w.x) >> 4) != e.getChunk().getX()) continue;
            if (((int) Math.floor(w.z) >> 4) != e.getChunk().getZ()) continue;
            Bukkit.getScheduler().runTask(pl, () -> {
                if (!w.isSpawned() && pl.mgr.wheels.containsKey(w.id)) w.spawn(pl);
            });
        }
    }
}
