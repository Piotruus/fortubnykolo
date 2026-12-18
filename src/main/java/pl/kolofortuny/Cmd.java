package pl.kolofortuny;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class Cmd implements CommandExecutor, TabCompleter {
    private final KoloPlugin pl;

    Cmd(KoloPlugin pl) {
        this.pl = pl;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (a.length == 0) {
            help(s);
            return true;
        }
        if (!s.hasPermission("kolo.admin")) {
            s.sendMessage(pl.msg("no-perm"));
            return true;
        }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "admin" -> {
                if (s instanceof Player p) {
                    pl.menus.open(p, Menus.Menu.K.LIST, null);
                } else {
                    s.sendMessage("Tylko dla graczy.");
                }
            }
            case "bon" -> {
                if (a.length < 2) {
                    s.sendMessage(Util.c("<gold>/kolo bon <gracz> [ilość]"));
                    return true;
                }
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t == null) {
                    s.sendMessage(pl.msg("unknown-player"));
                    return true;
                }
                int amount = 1;
                if (a.length >= 3) {
                    try {
                        amount = Math.max(1, Math.min(2304, Integer.parseInt(a[2])));
                    } catch (NumberFormatException ex) {
                        amount = 1;
                    }
                }
                Util.give(t, Util.voucher(pl, amount));
                s.sendMessage(pl.msg("bon-given", "amount", String.valueOf(amount), "player", t.getName()));
                t.sendMessage(pl.msg("bon-received", "amount", String.valueOf(amount)));
            }
            case "reload" -> {
                pl.reloadConfig();
                pl.mgr.despawnAll();
                pl.mgr.load();
                pl.mgr.spawnAll();
                s.sendMessage(pl.msg("reloaded"));
            }
            default -> help(s);
        }
        return true;
    }

    private void help(CommandSender s) {
        s.sendMessage(Util.c("<gold>/kolo admin <gray>- panel administracyjny"));
        s.sendMessage(Util.c("<gold>/kolo bon <gracz> [ilość] <gray>- daj bon na kręcenie kołem"));
        s.sendMessage(Util.c("<gold>/kolo reload <gray>- przeładuj"));
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        List<String> out = new ArrayList<>();
        if (!s.hasPermission("kolo.admin")) return out;
        if (a.length == 1) {
            for (String x : List.of("admin", "bon", "reload")) {
                if (x.startsWith(a[0].toLowerCase(Locale.ROOT))) out.add(x);
            }
        } else if (a.length == 2 && a[0].equalsIgnoreCase("bon")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(a[1].toLowerCase(Locale.ROOT))) out.add(p.getName());
            }
        } else if (a.length == 3 && a[0].equalsIgnoreCase("bon")) {
            out.addAll(List.of("1", "5", "10", "64"));
        }
        return out;
    }
}
