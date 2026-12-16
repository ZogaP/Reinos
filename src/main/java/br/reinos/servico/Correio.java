package br.reinos.servico;

import br.reinos.ReinosPlugin;
import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Correio e dicas.
 *  /carta <jogador> <mensagem>   deixa uma carta; quem está offline lê ao entrar
 *  /cartas [limpar]              lê as cartas recebidas
 * Dicas: a cada dicas.intervalo-minutos, uma linha de dicas.lista vai para o chat (desligue com dicas.ativo).
 * Cartas ficam em correio.yml; no máximo correio.max-por-jogador guardadas por destinatário.
 */
public final class Correio implements CommandExecutor, Listener {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.of("America/Sao_Paulo"));
    private final ReinosPlugin p;
    private final File arquivo;
    private final Map<UUID, List<String>> caixa = new HashMap<>();
    private int proximaDica;

    public Correio(ReinosPlugin p) {
        this.p = p;
        this.arquivo = new File(p.getDataFolder(), "correio.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(arquivo);
        for (String k : y.getKeys(false)) {
            try { caixa.put(UUID.fromString(k), new ArrayList<>(y.getStringList(k))); } catch (IllegalArgumentException ignorada) { }
        }
        long t = Math.max(1, p.getConfig().getLong("dicas.intervalo-minutos", 10)) * 1200L;
        Bukkit.getScheduler().runTaskTimer(p, this::dica, t, t);
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!(s instanceof Player pl)) { s.sendMessage("Só jogadores."); return true; }
        if (cmd.getName().equalsIgnoreCase("cartas")) {
            if (a.length > 0 && a[0].equalsIgnoreCase("limpar")) {
                caixa.remove(pl.getUniqueId());
                salvar();
                pl.sendMessage(Component.text("Caixa de cartas vazia.", NamedTextColor.GRAY));
            } else ler(pl, true);
            return true;
        }
        if (a.length < 2) { pl.sendMessage(Component.text("Use /carta <jogador> <mensagem>.", NamedTextColor.RED)); return true; }
        OfflinePlayer alvo = Bukkit.getOfflinePlayerIfCached(a[0]);
        if (alvo == null) { pl.sendMessage(Component.text("Jogador não encontrado: " + a[0], NamedTextColor.RED)); return true; }
        String texto = String.join(" ", java.util.Arrays.copyOfRange(a, 1, a.length));
        if (texto.length() > 240) texto = texto.substring(0, 240);
        List<String> l = caixa.computeIfAbsent(alvo.getUniqueId(), k -> new ArrayList<>());
        int max = p.getConfig().getInt("correio.max-por-jogador", 20);
        if (l.size() >= max) { pl.sendMessage(Component.text("A caixa de " + alvo.getName() + " está cheia.", NamedTextColor.RED)); return true; }
        l.add(DATA.format(Instant.now()) + " · " + pl.getName() + ": " + texto);
        salvar();
        pl.sendMessage(Component.text("Carta deixada para " + alvo.getName() + ".", NamedTextColor.GOLD));
        Player on = alvo.getPlayer();
        if (on != null) on.sendMessage(Component.text("✉ Nova carta de " + pl.getName() + ". Leia com /cartas.", NamedTextColor.GOLD));
        return true;
    }

    private void ler(Player pl, boolean vazio) {
        List<String> l = caixa.get(pl.getUniqueId());
        if (l == null || l.isEmpty()) {
            if (vazio) pl.sendMessage(Component.text("Nenhuma carta.", NamedTextColor.GRAY));
            return;
        }
        pl.sendMessage(Component.text("✉ Cartas (" + l.size() + ") — /cartas limpar apaga", NamedTextColor.GOLD));
        for (String c : l) pl.sendMessage(Component.text(" " + c, NamedTextColor.WHITE));
    }

    @EventHandler
    public void entrou(PlayerJoinEvent e) {
        List<String> l = caixa.get(e.getPlayer().getUniqueId());
        if (l != null && !l.isEmpty()) {
            Bukkit.getScheduler().runTaskLater(p, () -> ler(e.getPlayer(), false), 60L);
        }
    }

    private void dica() {
        if (!p.getConfig().getBoolean("dicas.ativo", true) || Bukkit.getOnlinePlayers().isEmpty()) return;
        List<String> l = p.getConfig().getStringList("dicas.lista");
        if (l.isEmpty()) return;
        String d = l.get(proximaDica++ % l.size());
        for (Player pl : Bukkit.getOnlinePlayers()) pl.sendMessage(Component.text("Dica: " + d, NamedTextColor.DARK_AQUA));
    }

    private void salvar() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<UUID, List<String>> e : caixa.entrySet()) if (!e.getValue().isEmpty()) y.set(e.getKey().toString(), e.getValue());
        try { y.save(arquivo); } catch (Exception ex) { p.getLogger().warning("Não salvou correio.yml: " + ex.getMessage()); }
    }
}
