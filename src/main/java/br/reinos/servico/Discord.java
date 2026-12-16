package br.reinos.servico;

import br.reinos.ReinosPlugin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.BroadcastMessageEvent;

/**
 * Manda para um canal do Discord os mesmos anúncios que o servidor faz no chat (a crônica: guerras, invasões,
 * casamentos, quedas de reino...). Usa um webhook do canal, sem bot e sem outro plugin.
 * Desligado enquanto discord.webhook estiver vazio no config.yml.
 * Os anúncios são juntados e enviados a cada 5 segundos, fora da thread principal, sem marcar ninguém.
 */
public final class Discord implements Listener {
    private static final PlainTextComponentSerializer PLANO = PlainTextComponentSerializer.plainText();
    private final ReinosPlugin p;
    private final ConcurrentLinkedQueue<String> fila = new ConcurrentLinkedQueue<>();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private volatile boolean avisouErro;

    public Discord(ReinosPlugin p) {
        this.p = p;
        Bukkit.getScheduler().runTaskTimerAsynchronously(p, this::enviar, 100L, 100L);
    }

    private String webhook() {
        return p.getConfig().getString("discord.webhook", "").trim();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void anuncio(BroadcastMessageEvent e) {
        if (webhook().isEmpty()) return;
        String txt = PLANO.serialize(e.message()).trim();
        if (txt.length() < 6) return;
        fila.add(txt);
        while (fila.size() > 50) fila.poll();   // Discord fora do ar: não acumula para sempre
    }

    private void enviar() {
        String url = webhook();
        if (url.isEmpty() || fila.isEmpty()) return;
        List<String> linhas = new ArrayList<>();
        int tam = 0;
        for (String s; (s = fila.peek()) != null; ) {
            if (tam + s.length() + 1 > 1900) break;
            linhas.add(fila.poll());
            tam += s.length() + 1;
        }
        if (linhas.isEmpty()) {   // uma linha sozinha maior que o limite
            String s = fila.poll();
            linhas.add(s.substring(0, Math.min(s.length(), 1900)));
        }
        String corpo = "{\"username\":" + json(p.getConfig().getString("discord.nome", "Crônica de REINOS"))
            + ",\"content\":" + json(String.join("\n", linhas))
            + ",\"allowed_mentions\":{\"parse\":[]}}";
        try {
            HttpResponse<Void> r = http.send(HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build(), HttpResponse.BodyHandlers.discarding());
            if (r.statusCode() == 429) {   // limite do Discord: devolve para a fila e tenta na próxima rodada
                for (int i = linhas.size() - 1; i >= 0; i--) fila.add(linhas.get(i));
            } else if (r.statusCode() >= 300) {
                erro("o Discord respondeu " + r.statusCode() + " (confira discord.webhook no config.yml)");
            } else {
                avisouErro = false;
            }
        } catch (Exception ex) {
            erro(ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }

    private void erro(String msg) {
        if (avisouErro) return;   // avisa uma vez até voltar a funcionar
        avisouErro = true;
        p.getLogger().warning("Avisos no Discord falharam: " + msg);
    }

    /** Texto como string JSON. */
    public static String json(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> { }
                case '\t' -> b.append("\\t");
                default -> {
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
                }
            }
        }
        return b.append('"').toString();
    }
}
