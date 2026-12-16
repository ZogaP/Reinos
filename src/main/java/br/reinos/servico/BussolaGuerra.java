package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.Mundo;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Guerra declarada revela o inimigo: os dois lados ganham a Bússola de Guerra, que aponta para o centro
 * do reino inimigo mais próximo enquanto a guerra durar. Com a paz, a bússola se desfaz.
 */
public final class BussolaGuerra implements Listener {
    private final ReinosPlugin p;
    private final NamespacedKey chave;
    private final Set<String> guerrasVistas = new HashSet<>();
    private boolean primeira = true;

    public BussolaGuerra(ReinosPlugin p) {
        this.p = p;
        this.chave = new NamespacedKey(p, "bussola_guerra");
        Bukkit.getScheduler().runTaskTimer(p, this::tique, 60L, 60L);
    }

    private boolean ligado() { return p.getConfig().getBoolean("guerra.bussola", true); }

    /** Reinos em guerra com r. */
    public List<Dados.Reino> inimigos(Dados.Reino r) {
        List<Dados.Reino> l = new ArrayList<>();
        if (r == null) return l;
        for (Dados.Reino o : p.armazem.reinos.values())
            if (o != r && p.diplomacia.relacao(r, o) == Mundo.Relacao.GUERRA) l.add(o);
        return l;
    }

    private Dados.Reino maisProximo(Player pl, List<Dados.Reino> inimigos) {
        Dados.Reino melhor = null; double d = Double.MAX_VALUE;
        for (Dados.Reino o : inimigos) {
            if (o.mundo == null || !o.mundo.equals(pl.getWorld().getName())) continue;
            double dd = Math.hypot(o.x - pl.getLocation().getX(), o.z - pl.getLocation().getZ());
            if (dd < d) { d = dd; melhor = o; }
        }
        if (melhor == null && !inimigos.isEmpty()) melhor = inimigos.get(0);
        return melhor;
    }

    public boolean eBussola(ItemStack it) {
        return it != null && it.getType() == Material.COMPASS && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(chave);
    }

    private boolean temBussola(Player pl) {
        for (ItemStack it : pl.getInventory().getContents()) if (eBussola(it)) return true;
        return false;
    }

    /** Entrega a bússola (comando /reino bussola ou começo de guerra). */
    public Reinos.R dar(Player pl) {
        if (!ligado()) return Reinos.R.erro("A bússola de guerra está desligada neste servidor.");
        Dados.Reino r = p.armazem.reinoDe(pl.getUniqueId());
        if (r == null) return Reinos.R.erro("Você não tem reino.");
        List<Dados.Reino> in = inimigos(r);
        if (in.isEmpty()) return Reinos.R.erro("Seu reino não está em guerra. A bússola só aparece com guerra declarada.");
        if (temBussola(pl)) return Reinos.R.erro("Você já tem a Bússola de Guerra.");
        ItemStack b = new ItemStack(Material.COMPASS);
        b.editMeta(m -> m.getPersistentDataContainer().set(chave, PersistentDataType.BYTE, (byte) 1));
        atualizar(pl, b, in);
        pl.getInventory().addItem(b).values().forEach(s -> pl.getWorld().dropItemNaturally(pl.getLocation(), s));
        return Reinos.R.ok("Você recebeu a Bússola de Guerra: ela aponta para o reino inimigo mais próximo.");
    }

    private void atualizar(Player pl, ItemStack it, List<Dados.Reino> inimigos) {
        Dados.Reino alvo = maisProximo(pl, inimigos);
        if (alvo == null) return;
        World w = alvo.mundo == null ? null : Bukkit.getWorld(alvo.mundo);
        it.editMeta(CompassMeta.class, m -> {
            if (w != null) { m.setLodestone(new Location(w, alvo.x + .5, alvo.y, alvo.z + .5)); m.setLodestoneTracked(false); }
            m.displayName(Component.text("Bússola de Guerra · " + alvo.nome, NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Aponta para o centro de " + alvo.nome + ".", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            if (inimigos.size() > 1) lore.add(Component.text("Em guerra também com: " + inimigos.stream().filter(o -> o != alvo).map(o -> o.nome).reduce((a, b) -> a + ", " + b).orElse(""), NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Some quando a guerra acabar.", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false));
            m.lore(lore);
        });
    }

    private void tique() {
        // guerras novas: avisa e entrega a bússola aos dois lados
        Set<String> agora = new HashSet<>();
        for (Dados.Reino r : p.armazem.reinos.values()) for (Dados.Reino o : inimigos(r)) if (r.id.compareTo(o.id) < 0) agora.add(r.id + "|" + o.id);
        if (!primeira && ligado()) {
            for (String g : agora) {
                if (guerrasVistas.contains(g)) continue;
                String[] ids = g.split("\\|");
                Dados.Reino a = p.armazem.reinos.get(ids[0]), b = p.armazem.reinos.get(ids[1]);
                if (a == null || b == null) continue;
                for (Player pl : Bukkit.getOnlinePlayers()) {
                    Dados.Reino meu = p.armazem.reinoDe(pl.getUniqueId());
                    if (meu != a && meu != b) continue;
                    pl.sendMessage(Component.text("⚔ Guerra entre " + a.nome + " e " + b.nome + "! A guerra revela o inimigo: siga a Bússola de Guerra.", NamedTextColor.RED));
                    if (!temBussola(pl)) dar(pl);
                }
            }
        }
        guerrasVistas.clear(); guerrasVistas.addAll(agora); primeira = false;
        // atualiza ou desfaz as bússolas
        for (Player pl : Bukkit.getOnlinePlayers()) {
            List<Dados.Reino> in = ligado() ? inimigos(p.armazem.reinoDe(pl.getUniqueId())) : List.of();
            var inv = pl.getInventory();
            for (int i = 0; i < inv.getSize(); i++) {
                ItemStack it = inv.getItem(i);
                if (!eBussola(it)) continue;
                if (in.isEmpty()) { inv.setItem(i, null); pl.sendActionBar(Component.text("A guerra acabou: a Bússola de Guerra se desfez.", NamedTextColor.GRAY)); }
                else atualizar(pl, it, in);
            }
        }
    }

    @EventHandler
    public void entrou(PlayerJoinEvent e) {
        Player pl = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(p, () -> {
            if (!pl.isOnline() || !ligado() || temBussola(pl)) return;
            if (!inimigos(p.armazem.reinoDe(pl.getUniqueId())).isEmpty()) { Reinos.R r = dar(pl); if (r.ok()) pl.sendMessage(Component.text(r.msg(), NamedTextColor.RED)); }
        }, 60L);
    }
}
