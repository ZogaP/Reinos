package br.reinos.servico;

import br.reinos.ReinosPlugin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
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

public final class Discord implements Listener {
   private static final PlainTextComponentSerializer PLANO = PlainTextComponentSerializer.plainText();
   private final ReinosPlugin p;
   private final ConcurrentLinkedQueue<String> fila = new ConcurrentLinkedQueue<>();
   private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
   private volatile boolean avisouErro;

   public Discord(ReinosPlugin p) {
      this.p = p;
      Bukkit.getScheduler().runTaskTimerAsynchronously(p, this::enviar, 100L, 100L);
   }

   private String webhook() {
      return this.p.getConfig().getString("discord.webhook", "").trim();
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void anuncio(BroadcastMessageEvent e) {
      if (!this.webhook().isEmpty()) {
         String txt = PLANO.serialize(e.message()).trim();
         if (txt.length() >= 6) {
            this.fila.add(txt);

            while (this.fila.size() > 50) {
               this.fila.poll();
            }
         }
      }
   }

   private void enviar() {
      String url = this.webhook();
      if (!url.isEmpty() && !this.fila.isEmpty()) {
         List<String> linhas = new ArrayList<>();
         int tam = 0;

         String s;
         while ((s = this.fila.peek()) != null && tam + s.length() + 1 <= 1900) {
            linhas.add(this.fila.poll());
            tam += s.length() + 1;
         }

         if (linhas.isEmpty()) {
            s = this.fila.poll();
            linhas.add(s.substring(0, Math.min(s.length(), 1900)));
         }

         s = "{\"username\":"
            + json(this.p.getConfig().getString("discord.nome", "Crônica de REINOS"))
            + ",\"content\":"
            + json(String.join("\n", linhas))
            + ",\"allowed_mentions\":{\"parse\":[]}}";

         try {
            HttpResponse<Void> r = this.http
               .send(
                  HttpRequest.newBuilder(URI.create(url))
                     .timeout(Duration.ofSeconds(15L))
                     .header("Content-Type", "application/json")
                     .POST(BodyPublishers.ofString(s))
                     .build(),
                  BodyHandlers.discarding()
               );
            if (r.statusCode() == 429) {
               for (int i = linhas.size() - 1; i >= 0; i--) {
                  this.fila.add(linhas.get(i));
               }
            } else if (r.statusCode() >= 300) {
               this.erro("o Discord respondeu " + r.statusCode() + " (confira discord.webhook no config.yml)");
            } else {
               this.avisouErro = false;
            }
         } catch (Exception var7) {
            this.erro(var7.getClass().getSimpleName() + ": " + var7.getMessage());
         }
      }
   }

   private void erro(String msg) {
      if (!this.avisouErro) {
         this.avisouErro = true;
         this.p.getLogger().warning("Avisos no Discord falharam: " + msg);
      }
   }

   public static String json(String s) {
      StringBuilder b = new StringBuilder("\"");

      for (char c : s.toCharArray()) {
         switch (c) {
            case '\t':
               b.append("\\t");
               break;
            case '\n':
               b.append("\\n");
            case '\r':
               break;
            case '"':
               b.append("\\\"");
               break;
            case '\\':
               b.append("\\\\");
               break;
            default:
               if (c < ' ') {
                  b.append(String.format("\\u%04x", Integer.valueOf(c)));
               } else {
                  b.append(c);
               }
         }
      }

      return b.append('"').toString();
   }
}
