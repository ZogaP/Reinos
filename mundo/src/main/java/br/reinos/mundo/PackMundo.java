package br.reinos.mundo;

import com.sun.net.httpserver.HttpServer;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.Executors;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.plugin.Plugin;

/**
 * Entrega o pack do REINOS Mundo SOMANDO ao do REINOS (addResourcePack, não substitui).
 * Usa o servidor de pack do REINOS (mesma porta) quando ele existe; senão abre a própria porta.
 */
public final class PackMundo implements Listener {
    public static final String ARQUIVO = "REINOS-Mundo-pack.zip";
    private final MundoPlugin p;
    private byte[] pack;
    private String sha1 = "";
    private UUID id;
    private HttpServer http;
    private Object servidorReinos;
    private final Map<UUID, Long> enviado = new HashMap<>();
    /** Jogadores que já estão com o nosso pack carregado (evita reenviar em laço). */
    private final java.util.Set<UUID> carregado = new java.util.HashSet<>();

    public PackMundo(MundoPlugin p) {
        this.p = p;
        try (InputStream in = p.getResource("mundo-pack.zip")) {
            pack = Objects.requireNonNull(in).readAllBytes();
            sha1 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(pack));
        } catch (Exception e) {
            pack = null;
            p.getLogger().warning("Pack do REINOS Mundo não encontrado no .jar: " + e.getMessage());
        }
    }

    /** O jogador recebe o pack que veio neste JAR? Com pack.url de outra versão, os visuais novos não existem para ele. */
    public boolean doJar() { return pack != null && (!externo() || sha1.equalsIgnoreCase(sha1())); }

    public String sha1() { return externo() ? p.getConfig().getString("pack.sha1", "") : sha1; }
    public UUID id() { return id; }
    boolean externo() { return !p.getConfig().getString("pack.url", "").isBlank(); }
    public String modo() { return externo() ? "url externa" : servidorReinos != null ? "servidor do REINOS" : http != null ? "porta " + p.getConfig().getInt("pack.porta", 8165) : "desligado"; }
    public int tamanhoKb() { return pack == null ? 0 : pack.length / 1024; }

    public void iniciar() {
        if (pack == null) return;
        if (!doJar()) p.getLogger().warning("O pack em pack.url não é o deste JAR (SHA-1 esperado " + sha1 + "). Móveis ficam com a aparência antiga.");
        id = UUID.nameUUIDFromBytes(("reinos_mundo:" + sha1()).getBytes());
        if (externo()) return;
        // 1) tenta o servidor de pack do REINOS (uma porta só para os amigos abrirem)
        try {
            Plugin r = Bukkit.getPluginManager().getPlugin("Reinos");
            if (r != null && r.isEnabled()) {
                Object sp = r.getClass().getField("servidorPack").get(r);
                Object ok = sp.getClass().getMethod("servirExtra", String.class, byte[].class).invoke(sp, ARQUIVO, pack);
                if (Boolean.TRUE.equals(ok)) { servidorReinos = sp; p.getLogger().info("Pack servido junto com o do REINOS (" + pack.length / 1024 + " KB, SHA-1 " + sha1 + ")"); return; }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            p.getLogger().info("REINOS sem servirExtra (" + e.getClass().getSimpleName() + "); abrindo porta própria.");
        }
        // 2) porta própria
        int porta = p.getConfig().getInt("pack.porta", 8165);
        try {
            http = HttpServer.create(new InetSocketAddress(porta), 0);
            http.createContext("/" + ARQUIVO, ex -> {
                try (ex) {
                    if (!ex.getRequestMethod().equals("GET")) { ex.sendResponseHeaders(405, -1); return; }
                    ex.getResponseHeaders().add("Content-Type", "application/zip");
                    ex.sendResponseHeaders(200, pack.length);
                    ex.getResponseBody().write(pack);
                }
            });
            http.setExecutor(Executors.newFixedThreadPool(2, r -> { Thread t = new Thread(r, "REINOS-Mundo-pack"); t.setDaemon(true); return t; }));
            http.start();
            p.getLogger().info("Pack servido na porta " + porta + " (" + pack.length / 1024 + " KB)");
        } catch (Exception e) {
            http = null;
            p.getLogger().warning("Não consegui abrir a porta " + porta + " para o pack: " + e.getMessage());
        }
    }

    public void parar() { if (http != null) { http.stop(0); http = null; } }

    public String url(Player pl) {
        if (externo()) return p.getConfig().getString("pack.url");
        if (servidorReinos != null) {
            try { return (String) servidorReinos.getClass().getMethod("urlExtra", Player.class, String.class).invoke(servidorReinos, pl, ARQUIVO); }
            catch (ReflectiveOperationException e) { return ""; }
        }
        if (http == null) return "";
        String host = p.getConfig().getString("pack.endereco", "");
        if (host == null || host.isBlank()) { InetSocketAddress vh = pl.getVirtualHost(); host = vh != null ? vh.getHostString() : Bukkit.getIp(); }
        if (host == null || host.isBlank() || host.equals("0.0.0.0")) host = "localhost";
        if (host.contains(":") && !host.startsWith("[")) host = "[" + host + "]";
        return "http://" + host + ":" + p.getConfig().getInt("pack.porta", 8165) + "/" + ARQUIVO;
    }

    public boolean enviar(Player pl) {
        String u = url(pl);
        if (u == null || u.isBlank() || id == null) return false;
        ResourcePackInfo info = ResourcePackInfo.resourcePackInfo(id, URI.create(u), sha1());
        pl.sendResourcePacks(ResourcePackRequest.resourcePackRequest().packs(info).replace(false)
                .required(p.getConfig().getBoolean("pack.obrigatorio", false))
                .prompt(Component.text("O REINOS Mundo traz criaturas, magia, móveis e plantas novas.", NamedTextColor.GREEN)).build());
        enviado.put(pl.getUniqueId(), System.currentTimeMillis());
        return true;
    }

    @EventHandler
    public void entrou(PlayerJoinEvent e) {
        Player pl = e.getPlayer();
        // se o REINOS não mandar pack nenhum, manda o nosso depois de 10 s
        Bukkit.getScheduler().runTaskLater(p, () -> { if (pl.isOnline() && !enviado.containsKey(pl.getUniqueId())) enviar(pl); }, 200);
    }

    @EventHandler
    public void saiu(PlayerQuitEvent e) { enviado.remove(e.getPlayer().getUniqueId()); carregado.remove(e.getPlayer().getUniqueId()); }

    /** Quando o pack do REINOS termina (ele usa "substituir"), soma o nosso por cima. */
    @EventHandler
    public void status(PlayerResourcePackStatusEvent e) {
        Player pl = e.getPlayer();
        if (id != null && id.equals(e.getID())) {
            if (e.getStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) carregado.add(pl.getUniqueId());
            else if (e.getStatus() == PlayerResourcePackStatusEvent.Status.DISCARDED || e.getStatus() == PlayerResourcePackStatusEvent.Status.FAILED_DOWNLOAD
                    || e.getStatus() == PlayerResourcePackStatusEvent.Status.INVALID_URL || e.getStatus() == PlayerResourcePackStatusEvent.Status.FAILED_RELOAD
                    || e.getStatus() == PlayerResourcePackStatusEvent.Status.DECLINED) carregado.remove(pl.getUniqueId());
            if (e.getStatus() == PlayerResourcePackStatusEvent.Status.FAILED_DOWNLOAD || e.getStatus() == PlayerResourcePackStatusEvent.Status.INVALID_URL)
                pl.sendMessage(Component.text("O pack do REINOS Mundo não baixou (" + e.getStatus() + "). As criaturas vão aparecer como papel. Use /mundo pack.", NamedTextColor.RED));
            return;
        }
        boolean fim = switch (e.getStatus()) {
            case SUCCESSFULLY_LOADED, DECLINED, FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED -> true;
            default -> false;
        };
        if (!fim) return;
        // o nosso pack já está aplicado: o cliente só recarregou tudo (isso gera status de novo para o outro pack) — não reenviar
        if (carregado.contains(pl.getUniqueId())) return;
        Long ult = enviado.get(pl.getUniqueId());
        if (ult != null && System.currentTimeMillis() - ult < 3000) return;
        Bukkit.getScheduler().runTaskLater(p, () -> { if (pl.isOnline() && !carregado.contains(pl.getUniqueId())) enviar(pl); }, 10);
    }
}
