package br.reinos.mundo;

import java.lang.reflect.Method;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Avisos acima da barra de itens. Passam pelo REINOS, que junta o aviso ao painel de poderes; sem ele, vão direto ao jogador. */
final class Avisos {
    private static Plugin reinos;
    private static Method avisar;

    private Avisos() {}

    static void enviar(Player pl, Component aviso) {
        try {
            Plugin r = Bukkit.getPluginManager().getPlugin("Reinos");
            if (r != null && r.isEnabled()) {
                if (r != reinos) { avisar = r.getClass().getMethod("avisar", Player.class, Component.class); reinos = r; }
                avisar.invoke(r, pl, aviso);
                return;
            }
        } catch (ReflectiveOperationException e) {
            // REINOS anterior ao painel: segue pelo caminho direto
        }
        pl.sendActionBar(aviso);
    }
}
