/*
 * Decompiled with CFR 0.152.
 */
package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.servico.Corpos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public final class Provador
implements Listener {
    private final ReinosPlugin p;
    private final NamespacedKey kProva;
    private final Map<UUID, List<UUID>> abertos = new HashMap<UUID, List<UUID>>();
    private final Map<UUID, Raca> racas = new HashMap<UUID, Raca>();

    public Provador(ReinosPlugin p) {
        this.p = p;
        this.kProva = new NamespacedKey(p, "provador");
    }

    public boolean aberto(Player pl) {
        return this.abertos.containsKey(pl.getUniqueId());
    }

    public void abrir(Player pl, Raca r) {
        this.fechar(pl);
        pl.closeInventory();
        Location o = pl.getLocation();
        double yaw = Math.toRadians(o.getYaw());
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        double raio = 3.6 + (r.escala - 1.0) * 2.0;
        ArrayList<UUID> lista = new ArrayList<UUID>();
        int k = 0;
        for (char sexo : new char[]{'F', 'M'}) {
            int v = 1;
            while (v <= 4) {
                double ang = Math.toRadians(-75.0 + (double)k * 21.428571428571427);
                double dx = fx * Math.cos(ang) - fz * Math.sin(ang);
                double dz = fx * Math.sin(ang) + fz * Math.cos(ang);
                Location l = this.chao(o.clone().add(dx * raio, 0.0, dz * raio));
                Location olhar = l.clone();
                olhar.setDirection(o.toVector().subtract(l.toVector()).setY(0));
                int var = v++;
                char sx = sexo;
                Mannequin m = pl.getWorld().spawn(olhar, Mannequin.class, mm -> {
                    mm.setVisibleByDefault(false);
                    mm.setPersistent(false);
                    mm.setImmovable(true);
                    mm.setGravity(false);
                    mm.setSilent(true);
                    mm.setInvulnerable(true);
                    mm.setProfile(Corpos.perfil(Corpos.skinCidadao(r, sx == 'F', var - 1), sx == 'F'));
                    mm.customName(Component.text((sx == 'F' ? r.feminino : r.masculino) + " \u00b7 " + var, (TextColor)NamedTextColor.GOLD));
                    mm.setCustomNameVisible(true);
                    mm.setDescription(Component.text("clique para escolher", (TextColor)NamedTextColor.GRAY));
                    this.p.vida.escalar((LivingEntity)mm, r.escala);
                    if (r.acessorio != null) {
                        mm.getEquipment().setHelmet(this.p.racas.itemAcessorio(r.acessorio));
                    }
                    mm.getPersistentDataContainer().set(this.kProva, PersistentDataType.STRING, String.valueOf(pl.getUniqueId()) + "|" + sx + var);
                });
                pl.showEntity(this.p, m);
                lista.add(m.getUniqueId());
                ++k;
            }
        }
        this.abertos.put(pl.getUniqueId(), lista);
        this.racas.put(pl.getUniqueId(), r);
        pl.playSound(pl.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.2f);
        pl.sendMessage((Component)Component.text("Provador: olhe em volta e clique com o bot\u00e3o direito no visual que voc\u00ea quer. ", (TextColor)NamedTextColor.GOLD).append((Component)Component.text("[voltar \u00e0s ra\u00e7as]", (TextColor)NamedTextColor.YELLOW).clickEvent((ClickEvent)ClickEvent.runCommand("/origem"))));
        UUID dono = pl.getUniqueId();
        Bukkit.getScheduler().runTaskLater((Plugin)this.p, () -> {
            Player q = Bukkit.getPlayer(dono);
            if (q != null && this.abertos.get(dono) == lista) {
                this.fechar(q);
                q.sendMessage(Component.text("O provador fechou. Use /origem para abrir de novo.", (TextColor)NamedTextColor.GRAY));
                this.p.menus.abrirRacas(q);
            }
        }, 6000L);
    }

    private Location chao(Location l) {
        int i;
        Block b = l.getBlock();
        for (i = 0; i < 4 && !b.isPassable(); ++i) {
            b = b.getRelative(0, 1, 0);
        }
        for (i = 0; i < 4 && b.getRelative(0, -1, 0).isPassable(); ++i) {
            b = b.getRelative(0, -1, 0);
        }
        return b.getLocation().add(0.5, 0.0, 0.5);
    }

    public void fechar(Player pl) {
        List<UUID> l = this.abertos.remove(pl.getUniqueId());
        this.racas.remove(pl.getUniqueId());
        if (l != null) {
            for (UUID u : l) {
                Entity e = Bukkit.getEntity(u);
                if (e == null) continue;
                e.remove();
            }
        }
    }

    public void fecharTodos() {
        for (UUID u : new ArrayList<UUID>(this.abertos.keySet())) {
            Player pl = Bukkit.getPlayer(u);
            if (pl == null) continue;
            this.fechar(pl);
        }
        this.abertos.clear();
    }

    @EventHandler
    public void clique(PlayerInteractEntityEvent e) {
        String s = e.getRightClicked().getPersistentDataContainer().get(this.kProva, PersistentDataType.STRING);
        if (s == null) {
            return;
        }
        e.setCancelled(true);
        Player pl = e.getPlayer();
        String[] parte = s.split("\\|");
        if (!parte[0].equals(pl.getUniqueId().toString())) {
            return;
        }
        Raca r = this.racas.get(pl.getUniqueId());
        if (r == null) {
            return;
        }
        Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
        if (this.p.reinos.quemTemRaca(r, pl.getUniqueId()) != null) {
            pl.sendMessage(net.kyori.adventure.text.Component.text("Algu\u00e9m acabou de escolher essa ra\u00e7a. Escolha outra.", net.kyori.adventure.text.format.NamedTextColor.RED));
            this.fechar(pl);
            this.p.menus.abrirRacas(pl);
            return;
        }
        j.raca = r;
        j.sexo = parte[1].charAt(0);
        j.variacao = parte[1].charAt(1) - 48;
        pl.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, e.getRightClicked().getLocation().add(0.0, 1.0, 0.0), 20, 0.4, 0.8, 0.4);
        pl.playSound(pl.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.4f);
        this.fechar(pl);
        this.p.menus.abrirClasses(pl);
    }

    @EventHandler
    public void cliqueAt(PlayerInteractAtEntityEvent e) {
        if (e.getRightClicked().getPersistentDataContainer().has(this.kProva, PersistentDataType.STRING)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void dano(EntityDamageEvent e) {
        if (e.getEntity().getPersistentDataContainer().has(this.kProva, PersistentDataType.STRING)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void saiu(PlayerQuitEvent e) {
        this.fechar(e.getPlayer());
    }
}

