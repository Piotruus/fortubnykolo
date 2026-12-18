package pl.kolofortuny;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Jedno koło fortuny: dane (zapisywane) + encje 3D (display entities). */
final class Wheel {
    static final int N = 8;
    static final double STEP = Math.PI * 2 / N;

    final String id;
    String world = "world";
    double x, y, z;
    float yaw;
    double scale = 3.0;
    final ItemStack[] items = new ItemStack[N];
    final int[] weights = new int[N];

    // --- stan w czasie działania ---
    final List<UUID> ents = new ArrayList<>();
    UUID disc;
    final UUID[] slotDisp = new UUID[N];
    boolean spinning;
    boolean flip;
    double angle;
    BukkitTask task;
    Runnable onFinish;

    Wheel(String id) {
        this.id = id;
        Arrays.fill(weights, 10);
    }

    // ---------------- geometria ----------------
    Location location() {
        World w = Bukkit.getWorld(world);
        return w == null ? null : new Location(w, x, y, z, yaw, 0f);
    }

    Vector forward() {
        double r = Math.toRadians(yaw);
        return new Vector(-Math.sin(r), 0, Math.cos(r));
    }

    Vector right() {
        double r = Math.toRadians(yaw);
        return new Vector(Math.cos(r), 0, Math.sin(r));
    }

    double halfW() { return 0.625 * scale; }
    double halfD() { return 0.375 * scale; }
    double height() { return 1.2 * scale; }

    int totalWeight() {
        int t = 0;
        for (int i = 0; i < N; i++) {
            if (items[i] != null) t += Math.max(1, weights[i]);
        }
        return t;
    }

    /** Czy punkt (gracz) jest w strefie odbijania: obrys koła powiększony o hitbox gracza + margines. */
    boolean blocks(Location p, double margin) {
        if (p.getWorld() == null || !p.getWorld().getName().equals(world)) return false;
        double dx = p.getX() - x, dz = p.getZ() - z, dy = p.getY() - y;
        if (dy < -1.8 || dy > height()) return false;
        double rad = Math.toRadians(yaw);
        double c = Math.cos(rad), s = Math.sin(rad);
        double lx = dx * c + dz * s;
        double lf = -dx * s + dz * c;
        return Math.abs(lx) < halfW() + 0.3 + margin && Math.abs(lf) < halfD() + 0.3 + margin;
    }

    /** Kierunek "na zewnątrz" od koła dla danego punktu (jednostkowy, poziomy). */
    Vector outward(Location p) {
        double dx = p.getX() - x, dz = p.getZ() - z;
        double rad = Math.toRadians(yaw);
        double c = Math.cos(rad), s = Math.sin(rad);
        double lx = dx * c + dz * s;
        double lf = -dx * s + dz * c;
        double rx = Math.abs(lx) / (halfW() + 0.3);
        double rf = Math.abs(lf) / (halfD() + 0.3);
        Vector v = rx > rf ? right().multiply(Math.signum(lx == 0 ? 1 : lx))
                           : forward().multiply(Math.signum(lf == 0 ? 1 : lf));
        return v.normalize();
    }

    // ---------------- encje ----------------
    boolean isSpawned() {
        if (ents.isEmpty()) return false;
        Entity e = Bukkit.getEntity(ents.get(0));
        return e != null && e.isValid();
    }

    static Transformation tf(float tx, float ty, float tz, Quaternionf rot, float sc) {
        return new Transformation(new Vector3f(tx, ty, tz), rot, new Vector3f(sc, sc, sc), new Quaternionf());
    }

    static ItemStack model(String name) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta m = it.getItemMeta();
        m.setItemModel(new NamespacedKey("kolo", name));
        it.setItemMeta(m);
        return it;
    }

    private ItemStack shown(int i) {
        if (items[i] == null) return new ItemStack(Material.AIR);
        ItemStack c = items[i].clone();
        c.setAmount(1);
        return c;
    }

    private ItemDisplay disp(World w, Location l, ItemStack it, Transformation t) {
        ItemDisplay d = w.spawn(l, ItemDisplay.class, ent -> {
            ent.setItemStack(it);
            ent.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            ent.setBrightness(new Display.Brightness(15, 15));
            ent.setViewRange(2f);
            ent.setTransformation(t);
            ent.setPersistent(false);
        });
        ents.add(d.getUniqueId());
        return d;
    }

    void spawn(KoloPlugin pl) {
        despawn();
        Location base = location();
        if (base == null) return;
        World w = base.getWorld();
        flip = pl.getConfig().getBoolean("wheel.item-flip", false);
        float s = (float) scale;

        // 1) stojak + rama + ozdoby (statyczny model 3D)
        disp(w, base, model("wheel_stand"), tf(0, 0.5f * s, 0, new Quaternionf(), s));
        // 2) obracająca się tarcza
        ItemDisplay dd = disp(w, base, model("wheel_disc"),
                tf(0, 0.625f * s, 0, new Quaternionf().rotateZ((float) angle), 0.78f * s));
        disc = dd.getUniqueId();
        // 3) itemy-nagrody na polach
        for (int i = 0; i < N; i++) {
            ItemDisplay di = disp(w, base, shown(i), tf(0, 0, 0, new Quaternionf(), 0.156f * s));
            slotDisp[i] = di.getUniqueId();
        }
        apply(angle, false);

        // 4) napis nad kołem
        List<String> lines = pl.getConfig().getStringList("wheel.title");
        if (!lines.isEmpty()) {
            Location tl = base.clone().add(0, 1.2 * scale + 0.3, 0);
            float k = Math.max(0.7f, 0.4f * s);
            Component txt = Util.MM.deserialize(String.join("<newline>", lines));
            TextDisplay td = w.spawn(tl, TextDisplay.class, ent -> {
                ent.text(txt);
                ent.setBillboard(Display.Billboard.CENTER);
                ent.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                ent.setShadowed(true);
                ent.setAlignment(TextDisplay.TextAlignment.CENTER);
                ent.setViewRange(2f);
                ent.setTransformation(tf(0, 0, 0, new Quaternionf(), k));
                ent.setPersistent(false);
            });
            ents.add(td.getUniqueId());
        }

        // 5) niewidzialne hitboxy do klikania
        double fw = halfW() * 2, fd = halfD() * 2, hh = height();
        float hw = (float) Math.max(0.8, fd);
        int n = (int) Math.ceil(fw / hw);
        double st = fw / n;
        Vector rt = right();
        for (int i = 0; i < n; i++) {
            double off = -fw / 2 + st * (i + 0.5);
            Location hl = base.clone().add(rt.clone().multiply(off));
            Interaction ia = w.spawn(hl, Interaction.class, ent -> {
                ent.setInteractionWidth(hw);
                ent.setInteractionHeight((float) hh);
                ent.setResponsive(true);
                ent.setPersistent(false);
                ent.getPersistentDataContainer().set(pl.keyObj, PersistentDataType.STRING, id);
            });
            ents.add(ia.getUniqueId());
        }
    }

    void despawn() {
        if (spinning && onFinish != null) {
            Runnable r = onFinish;
            r.run();
        }
        if (task != null) {
            task.cancel();
            task = null;
        }
        spinning = false;
        for (UUID u : ents) {
            Entity e = Bukkit.getEntity(u);
            if (e != null) e.remove();
        }
        ents.clear();
        disc = null;
        Arrays.fill(slotDisp, null);
    }

    void refreshItems() {
        for (int i = 0; i < N; i++) {
            if (slotDisp[i] == null) continue;
            Entity e = Bukkit.getEntity(slotDisp[i]);
            if (e instanceof ItemDisplay di) di.setItemStack(shown(i));
        }
    }

    /** Ustawia obrót tarczy i pozycje itemów dla danego kąta. */
    void apply(double theta, boolean smooth) {
        if (disc == null) return;
        float s = (float) scale;
        int dur = smooth ? 2 : 0;
        Entity de = Bukkit.getEntity(disc);
        if (de instanceof ItemDisplay d) {
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(dur);
            d.setTransformation(tf(0, 0.625f * s, 0, new Quaternionf().rotateZ((float) theta), 0.78f * s));
        }
        double r = 0.24 * s;
        for (int i = 0; i < N; i++) {
            if (slotDisp[i] == null) continue;
            Entity e = Bukkit.getEntity(slotDisp[i]);
            if (!(e instanceof ItemDisplay di)) continue;
            double a = i * STEP + theta;
            float tx = (float) (-Math.sin(a) * r);
            float ty = (float) (0.625 * s + Math.cos(a) * r);
            Quaternionf q = new Quaternionf();
            if (flip) q.rotateY((float) Math.PI);
            di.setInterpolationDelay(0);
            di.setInterpolationDuration(dur);
            di.setTransformation(tf(tx, ty, 0.03f * s, q, 0.156f * s));
        }
    }

    /** Animacja kręcenia. Wynik (win) jest już wylosowany - animacja tylko go "trafia". */
    void spin(KoloPlugin pl, UUID who, int win, ItemStack result, double pct) {
        spinning = true;
        final double th0 = angle;
        final double twoPi = Math.PI * 2;
        final double delta = (((-win * STEP - th0) % twoPi) + twoPi) % twoPi;
        final double total = delta + twoPi * (5 + ThreadLocalRandom.current().nextInt(3));
        final int dur = Math.max(40, pl.getConfig().getInt("wheel.spin-ticks", 140));
        final Location base = location();
        final Location ctr = base.clone().add(0, 0.625 * scale, 0).add(forward().multiply(0.3));

        Runnable fin = () -> {
            spinning = false;
            onFinish = null;
            if (task != null) {
                task.cancel();
                task = null;
            }
            angle = th0 + total;
            apply(angle, false);
            World w = base.getWorld();
            w.spawnParticle(Particle.FIREWORK, ctr, 70, 0.6 * scale / 3, 0.6 * scale / 3, 0.2, 0.15);
            w.spawnParticle(Particle.TOTEM_OF_UNDYING, ctr, 40, 0.5 * scale / 3, 0.5 * scale / 3, 0.2, 0.3);
            w.playSound(base, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.5f, 1f);
            w.playSound(base, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
            pl.mgr.reward(who, result, pct, this);
        };
        onFinish = fin;

        task = new BukkitRunnable() {
            int t = 0;
            int last = -1;

            @Override
            public void run() {
                t++;
                double p = Math.min(1.0, t / (double) dur);
                double e = 1 - Math.pow(1 - p, 3.5);
                angle = th0 + total * e;
                apply(angle, true);
                int sl = Math.floorMod((int) Math.round(-angle / STEP), N);
                if (sl != last) {
                    last = sl;
                    base.getWorld().playSound(base, Sound.BLOCK_NOTE_BLOCK_HAT, 1.2f, (float) (0.7 + 0.9 * p));
                }
                if (t % 3 == 0 && p < 1.0) {
                    base.getWorld().spawnParticle(Particle.END_ROD, ctr, 2, 0.5 * scale / 3, 0.5 * scale / 3, 0.1, 0.01);
                }
                if (p >= 1.0) fin.run();
            }
        }.runTaskTimer(pl, 1L, 1L);
    }
}
