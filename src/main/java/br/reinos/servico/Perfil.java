package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Estatísticas de cada jogador e recompensas pela cabeça de alguém.
 *  /perfil [jogador]                      abates PvP, mortes, monstros, tempo jogado, vendas, recompensas
 *  /perfil top [pvp|monstros|tempo|vendas] os 10 primeiros
 *  /recompensa <jogador> <valor>          paga coroas que vão para quem matar o jogador
 *  /recompensa lista                      cabeças com recompensa
 * Recompensa não é paga a quem é do mesmo reino do alvo, nem por morte sem matador. Tudo em perfil.yml.
 */
public final class Perfil implements CommandExecutor, Listener {
    public enum Stat { PVP("abates PvP"), MORTES("mortes"), MONSTROS("monstros"), TEMPO("minutos jogados"), VENDAS("vendas no mercado"), RECOMPENSAS("coroas de recompensa"), DUELOS("duelos vencidos");
        final String nome; Stat(String nome) { this.nome = nome; } }

    private final ReinosPlugin p;
    private final File arquivo;
    private final Map<UUID, long[]> stats = new HashMap<>();
    private final Map<UUID, String> nomes = new HashMap<>();
    private final Map<UUID, Double> cabecas = new HashMap<>();
    private final Map<UUID, Long> entrou = new HashMap<>();
    private boolean sujo;

    public Perfil(ReinosPlugin p) {
        this.p = p;
        this.arquivo = new File(p.getDataFolder(), "perfil.yml");
        carregar();
        for (Player pl : Bukkit.getOnlinePlayers()) { entrou.put(pl.getUniqueId(), System.currentTimeMillis()); nomes.put(pl.getUniqueId(), pl.getName()); }
        Bukkit.getScheduler().runTaskTimer(p, () -> { if (sujo) salvar(); }, 1200L, 1200L);
    }

    private long[] de(UUID u) { return stats.computeIfAbsent(u, k -> new long[Stat.values().length]); }
    public void somar(UUID u, Stat s, long v) { de(u)[s.ordinal()] += v; sujo = true; }

    // ================================================================ eventos

    @EventHandler
    public void entrar(PlayerJoinEvent e) {
        entrou.put(e.getPlayer().getUniqueId(), System.currentTimeMillis());
        nomes.put(e.getPlayer().getUniqueId(), e.getPlayer().getName());
    }

    @EventHandler
    public void sair(PlayerQuitEvent e) {
        Long t = entrou.remove(e.getPlayer().getUniqueId());
        if (t != null) somar(e.getPlayer().getUniqueId(), Stat.TEMPO, (System.currentTimeMillis() - t) / 60000);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void morte(PlayerDeathEvent e) {
        Player morto = e.getEntity(), matador = morto.getKiller();
        somar(morto.getUniqueId(), Stat.MORTES, 1);
        if (matador == null || matador == morto) return;
        somar(matador.getUniqueId(), Stat.PVP, 1);
        Double premio = cabecas.get(morto.getUniqueId());
        if (premio == null) return;
        Dados.Reino rm = p.armazem.reinoDe(morto.getUniqueId());
        if (rm != null && rm == p.armazem.reinoDe(matador.getUniqueId())) return;   // mesmo reino não cobra
        cabecas.remove(morto.getUniqueId());
        p.armazem.jogador(matador.getUniqueId(), matador.getName()).coroas += premio;
        somar(matador.getUniqueId(), Stat.RECOMPENSAS, Math.round(premio));
        p.armazem.salvar();
        salvar();
        Bukkit.broadcast(Component.text("☠ " + matador.getName() + " cobrou a recompensa de " + Painel.formatar(premio)
            + " coroas pela cabeça de " + morto.getName() + ".", NamedTextColor.GOLD));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void abate(EntityDeathEvent e) {
        if (e.getEntity() instanceof Monster && e.getEntity().getKiller() != null) somar(e.getEntity().getKiller().getUniqueId(), Stat.MONSTROS, 1);
    }

    // ================================================================ comandos

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (cmd.getName().equalsIgnoreCase("recompensa")) return recompensa(s, a);
        if (a.length > 0 && a[0].equalsIgnoreCase("top")) { top(s, a.length > 1 ? a[1] : "pvp"); return true; }
        UUID alvo; String nome;
        if (a.length > 0) {
            OfflinePlayer o = Bukkit.getOfflinePlayerIfCached(a[0]);
            if (o == null) { s.sendMessage(Component.text("Jogador não encontrado: " + a[0], NamedTextColor.RED)); return true; }
            alvo = o.getUniqueId(); nome = o.getName();
        } else if (s instanceof Player pl) { alvo = pl.getUniqueId(); nome = pl.getName(); }
        else { s.sendMessage("Use /perfil <jogador>."); return true; }
        long[] v = de(alvo).clone();
        Long t = entrou.get(alvo);
        if (t != null) v[Stat.TEMPO.ordinal()] += (System.currentTimeMillis() - t) / 60000;
        Dados.Reino r = p.armazem.reinoDe(alvo);
        s.sendMessage(Component.text("— " + nome + (r != null ? " · " + r.nome : "") + " —", NamedTextColor.GOLD));
        for (Stat st : Stat.values()) {
            String valor = st == Stat.TEMPO ? horas(v[st.ordinal()]) : String.valueOf(v[st.ordinal()]);
            s.sendMessage(Component.textOfChildren(Component.text(" " + rotulo(st) + ": ", NamedTextColor.GRAY), Component.text(valor, NamedTextColor.WHITE)));
        }
        Double c = cabecas.get(alvo);
        if (c != null) s.sendMessage(Component.text(" Recompensa pela cabeça: " + Painel.formatar(c) + " coroas", NamedTextColor.RED));
        return true;
    }

    private static String rotulo(Stat st) {
        String n = st.nome;
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    private static String horas(long min) { return min < 60 ? min + " min" : (min / 60) + " h " + (min % 60) + " min"; }

    private void top(CommandSender s, String qual) {
        Stat st = switch (qual.toLowerCase(Locale.ROOT)) {
            case "monstros" -> Stat.MONSTROS;
            case "tempo" -> Stat.TEMPO;
            case "vendas" -> Stat.VENDAS;
            case "duelos" -> Stat.DUELOS;
            default -> Stat.PVP;
        };
        List<Map.Entry<UUID, long[]>> l = new ArrayList<>(stats.entrySet());
        l.sort((x, y) -> Long.compare(y.getValue()[st.ordinal()], x.getValue()[st.ordinal()]));
        s.sendMessage(Component.text("— Top 10: " + st.nome + " —", NamedTextColor.GOLD));
        for (int i = 0; i < Math.min(10, l.size()); i++) {
            long v = l.get(i).getValue()[st.ordinal()];
            if (v <= 0) break;
            String n = nomes.getOrDefault(l.get(i).getKey(), "?");
            s.sendMessage(Component.text((i + 1) + ". " + n + " — " + (st == Stat.TEMPO ? horas(v) : v), i < 3 ? NamedTextColor.YELLOW : NamedTextColor.WHITE));
        }
        s.sendMessage(Component.text("Outros: /perfil top pvp | monstros | tempo | vendas | duelos", NamedTextColor.DARK_GRAY));
    }

    private boolean recompensa(CommandSender s, String[] a) {
        if (a.length == 0 || a[0].equalsIgnoreCase("lista")) {
            s.sendMessage(Component.text("— Cabeças com recompensa —", NamedTextColor.GOLD));
            if (cabecas.isEmpty()) s.sendMessage(Component.text("Nenhuma.", NamedTextColor.GRAY));
            cabecas.entrySet().stream().sorted((x, y) -> Double.compare(y.getValue(), x.getValue())).limit(15).forEach(c ->
                s.sendMessage(Component.text(nomes.getOrDefault(c.getKey(), "?") + " — " + Painel.formatar(c.getValue()) + " coroas", NamedTextColor.WHITE)));
            return true;
        }
        if (!(s instanceof Player pl)) { s.sendMessage("Só jogadores."); return true; }
        if (!p.getConfig().getBoolean("recompensa.ativo", true)) { pl.sendMessage(Component.text("Recompensas estão desligadas.", NamedTextColor.GRAY)); return true; }
        if (a.length < 2) { pl.sendMessage(Component.text("Use /recompensa <jogador> <valor>.", NamedTextColor.RED)); return true; }
        OfflinePlayer alvo = Bukkit.getOfflinePlayerIfCached(a[0]);
        if (alvo == null || alvo.getUniqueId().equals(pl.getUniqueId())) { pl.sendMessage(Component.text("Jogador inválido.", NamedTextColor.RED)); return true; }
        double valor;
        try { valor = Math.floor(Double.parseDouble(a[1].replace(',', '.'))); } catch (NumberFormatException ex) { valor = -1; }
        double minimo = p.getConfig().getDouble("recompensa.minimo", 50);
        if (!(valor >= minimo && valor <= 1_000_000)) { pl.sendMessage(Component.text("Valor de " + Painel.formatar(minimo) + " a 1.000.000 coroas.", NamedTextColor.RED)); return true; }
        Dados.Jogador j = p.armazem.jogador(pl.getUniqueId(), pl.getName());
        if (j.coroas < valor) { pl.sendMessage(Component.text("Você tem só " + Painel.formatar(j.coroas) + " coroas.", NamedTextColor.RED)); return true; }
        j.coroas -= valor;
        cabecas.merge(alvo.getUniqueId(), valor, Double::sum);
        nomes.put(alvo.getUniqueId(), alvo.getName());
        p.armazem.salvar();
        salvar();
        Bukkit.broadcast(Component.text("☠ " + pl.getName() + " pôs " + Painel.formatar(valor) + " coroas pela cabeça de " + alvo.getName()
            + " (total " + Painel.formatar(cabecas.get(alvo.getUniqueId())) + ").", NamedTextColor.RED));
        return true;
    }

    // ================================================================ arquivo

    private void carregar() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(arquivo);
        ConfigurationSection sj = y.getConfigurationSection("jogadores");
        if (sj != null) for (String k : sj.getKeys(false)) {
            try {
                UUID u = UUID.fromString(k);
                nomes.put(u, sj.getString(k + ".nome", "?"));
                long[] v = de(u);
                for (Stat st : Stat.values()) v[st.ordinal()] = sj.getLong(k + "." + st.name().toLowerCase(Locale.ROOT));
            } catch (IllegalArgumentException ignorada) { }
        }
        ConfigurationSection sc = y.getConfigurationSection("recompensas");
        if (sc != null) for (String k : sc.getKeys(false)) {
            try { cabecas.put(UUID.fromString(k), sc.getDouble(k)); } catch (IllegalArgumentException ignorada) { }
        }
    }

    public void salvar() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<UUID, long[]> e : stats.entrySet()) {
            String k = "jogadores." + e.getKey();
            y.set(k + ".nome", nomes.getOrDefault(e.getKey(), "?"));
            for (Stat st : Stat.values()) y.set(k + "." + st.name().toLowerCase(Locale.ROOT), e.getValue()[st.ordinal()]);
        }
        for (Map.Entry<UUID, Double> c : cabecas.entrySet()) y.set("recompensas." + c.getKey(), c.getValue());
        try { y.save(arquivo); sujo = false; } catch (Exception ex) { p.getLogger().warning("Não salvou perfil.yml: " + ex.getMessage()); }
    }

    /** Ao desligar: soma o tempo de quem está online e grava. */
    public void encerrar() {
        for (Player pl : Bukkit.getOnlinePlayers()) {
            Long t = entrou.remove(pl.getUniqueId());
            if (t != null) somar(pl.getUniqueId(), Stat.TEMPO, (System.currentTimeMillis() - t) / 60000);
        }
        salvar();
    }
}
