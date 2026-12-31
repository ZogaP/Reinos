package br.reinos.servico;

import br.reinos.ReinosPlugin;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class ServidorPack {
   public static final String ARQUIVO = "REINOS-pack.zip";
   private final ReinosPlugin p;
   private HttpServer http;
   private byte[] pack;
   private String sha1 = "";
   private String embutido = "";
   private final Map<String, byte[]> extras = new ConcurrentHashMap<>();

   public ServidorPack(ReinosPlugin p) {
      this.p = p;
   }

   public static String sha1(byte[] b) {
      try {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(b));
      } catch (Exception var2) {
         throw new IllegalStateException(var2);
      }
   }

   public boolean externo() {
      return !this.p.getConfig().getString("pack.url", "").isBlank();
   }

   public int porta() {
      return this.p.getConfig().getInt("pack.servidor-embutido.porta", 8164);
   }

   public boolean ativo() {
      return this.http != null;
   }

   public String sha1() {
      return this.externo() ? this.p.getConfig().getString("pack.sha1", "") : this.sha1;
   }

   /**
    * Os clientes recebem o pack que acompanha este JAR? Em "auto", compara o SHA-1 entregue com o embutido.
    * Protege servidores com pack.url antiga: sem os arquivos novos, roupas e visuais apareceriam quebrados.
    */
   public boolean renaissance() {
      String modo = this.p.getConfig().getString("renaissance.ativo", "auto");
      if (!"auto".equalsIgnoreCase(modo)) {
         return "sim".equalsIgnoreCase(modo) || "true".equalsIgnoreCase(modo);
      }
      return this.conferePackDoJar();
   }

   public boolean conferePackDoJar() {
      return !this.embutido.isEmpty() && this.embutido.equalsIgnoreCase(this.sha1());
   }

   private void lerEmbutido() {
      try (InputStream in = this.p.getResource("REINOS-pack.zip")) {
         this.embutido = in == null ? "" : sha1(in.readAllBytes());
      } catch (IOException e) {
         this.embutido = "";
      }
      if (this.externo() && !this.renaissance()) {
         this.p.getLogger().warning("O pack em pack.url não é o deste JAR (SHA-1 esperado " + this.embutido
            + "). Roupas de ofício e /visual ficam desligados até atualizar pack.url e pack.sha1.");
      }
   }

   public void iniciar() {
      this.lerEmbutido();
      if (!this.externo() && this.p.getConfig().getBoolean("pack.servidor-embutido.ativo", true)) {
         try {
            Path local = this.p.getDataFolder().toPath().resolve("REINOS-pack.zip");
            if (Files.exists(local)) {
               this.pack = Files.readAllBytes(local);
            } else {
               label69: {
                  try (InputStream in = this.p.getResource("REINOS-pack.zip")) {
                     if (in != null) {
                        this.pack = in.readAllBytes();
                        break label69;
                     }

                     this.p.getLogger().warning("Pack não encontrado dentro do plugin.");
                  }

                  return;
               }
            }

            this.sha1 = sha1(this.pack);
            this.http = HttpServer.create(new InetSocketAddress(this.porta()), 0);
            this.http.createContext("/REINOS-pack.zip", ex -> {
               HttpExchange twrVar0$ = ex;

               label57: {
                  label58: {
                     try {
                        if (!ex.getRequestMethod().equals("GET") && !ex.getRequestMethod().equals("HEAD")) {
                           ex.sendResponseHeaders(405, -1L);
                           break label57;
                        }

                        ex.getResponseHeaders().add("Content-Type", "application/zip");
                        ex.getResponseHeaders().add("Cache-Control", "no-cache");
                        if (ex.getRequestMethod().equals("HEAD")) {
                           ex.sendResponseHeaders(200, -1L);
                           break label58;
                        }

                        ex.sendResponseHeaders(200, this.pack.length);
                        ex.getResponseBody().write(this.pack);
                     } catch (Throwable var6x) {
                        if (ex != null) {
                           try {
                              twrVar0$.close();
                           } catch (Throwable var5) {
                              var6x.addSuppressed(var5);
                           }
                        }

                        throw var6x;
                     }

                     if (ex != null) {
                        ex.close();
                     }

                     return;
                  }

                  if (ex != null) {
                     ex.close();
                  }

                  return;
               }

               if (ex != null) {
                  ex.close();
               }
            });
            this.http.createContext("/", ex -> {
               HttpExchange twrVar0$ = ex;

               try {
                  ex.sendResponseHeaders(404, -1L);
               } catch (Throwable var5) {
                  if (ex != null) {
                     try {
                        twrVar0$.close();
                     } catch (Throwable var4) {
                        var5.addSuppressed(var4);
                     }
                  }

                  throw var5;
               }

               if (ex != null) {
                  ex.close();
               }
            });
            this.http.setExecutor(Executors.newFixedThreadPool(2, r -> {
               Thread t = new Thread(r, "REINOS-pack");
               t.setDaemon(true);
               return t;
            }));
            this.http.start();
            this.p
               .getLogger()
               .info(
                  "Pack de texturas servido em http://<endereço do servidor>:"
                     + this.porta()
                     + "/REINOS-pack.zip (SHA-1 "
                     + this.sha1
                     + ", "
                     + this.pack.length / 1024
                     + " KB)"
               );
         } catch (IOException var7) {
            this.http = null;
            this.p
               .getLogger()
               .warning(
                  "Não consegui abrir a porta " + this.porta() + " para o pack (" + var7.getMessage() + "). Mude pack.servidor-embutido.porta ou use pack.url."
               );
         }
      }
   }

   public void parar() {
      if (this.http != null) {
         this.http.stop(0);
         this.http = null;
      }
   }

   public boolean servirExtra(String nome, byte[] dados) {
      if (this.http != null && nome != null && nome.matches("[A-Za-z0-9._-]+") && !nome.equals("REINOS-pack.zip")) {
         boolean novo = this.extras.put(nome, dados) == null;
         if (novo) {
            this.http.createContext("/" + nome, ex -> {
               HttpExchange twrVar0$ = ex;

               label66: {
                  label67: {
                     try {
                        byte[] b = this.extras.get(nome);
                        if (b != null && (ex.getRequestMethod().equals("GET") || ex.getRequestMethod().equals("HEAD"))) {
                           ex.getResponseHeaders().add("Content-Type", "application/zip");
                           ex.getResponseHeaders().add("Cache-Control", "no-cache");
                           if (ex.getRequestMethod().equals("HEAD")) {
                              ex.sendResponseHeaders(200, -1L);
                              break label66;
                           }

                           ex.sendResponseHeaders(200, b.length);
                           ex.getResponseBody().write(b);
                           break label67;
                        }

                        ex.sendResponseHeaders(b == null ? 404 : 405, -1L);
                     } catch (Throwable var7) {
                        if (ex != null) {
                           try {
                              twrVar0$.close();
                           } catch (Throwable var6) {
                              var7.addSuppressed(var6);
                           }
                        }

                        throw var7;
                     }

                     if (ex != null) {
                        ex.close();
                     }

                     return;
                  }

                  if (ex != null) {
                     ex.close();
                  }

                  return;
               }

               if (ex != null) {
                  ex.close();
               }
            });
         }

         return true;
      } else {
         return false;
      }
   }

   public String urlExtra(Player pl, String nome) {
      if (!this.externo() && this.ativo() && this.extras.containsKey(nome)) {
         String u = this.url(pl);
         return u.isBlank() ? "" : u.substring(0, u.lastIndexOf(47) + 1) + nome;
      } else {
         return "";
      }
   }

   public String url(Player pl) {
      if (this.externo()) {
         return this.p.getConfig().getString("pack.url");
      } else if (!this.ativo()) {
         return "";
      } else {
         Object host = this.p.getConfig().getString("pack.servidor-embutido.endereco", "");
         if (host == null || ((String)host).isBlank()) {
            InetSocketAddress vh = pl.getVirtualHost();
            host = vh != null ? vh.getHostString() : Bukkit.getIp();
         }

         if (host == null || ((String)host).isBlank() || ((String)host).equals("0.0.0.0")) {
            host = "localhost";
         }

         if (((String)host).contains(":") && !((String)host).startsWith("[")) {
            host = "[" + (String)host + "]";
         }

         return "http://" + (String)host + ":" + this.porta() + "/REINOS-pack.zip";
      }
   }
}
