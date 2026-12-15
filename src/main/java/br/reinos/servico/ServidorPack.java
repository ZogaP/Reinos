/*
 * Decompiled with CFR 0.152.
 */
package br.reinos.servico;

import br.reinos.ReinosPlugin;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.Executors;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class ServidorPack {
    public static final String ARQUIVO = "REINOS-pack.zip";
    private final ReinosPlugin p;
    private HttpServer http;
    private byte[] pack;
    private String sha1 = "";

    public ServidorPack(ReinosPlugin p) {
        this.p = p;
    }

    public static String sha1(byte[] b) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(b));
        }
        catch (Exception e) {
            throw new IllegalStateException(e);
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

    public void iniciar() {
        if (this.externo() || !this.p.getConfig().getBoolean("pack.servidor-embutido.ativo", true)) {
            return;
        }
        try {
            Path local = this.p.getDataFolder().toPath().resolve(ARQUIVO);
            if (Files.exists(local, new LinkOption[0])) {
                this.pack = Files.readAllBytes(local);
            } else {
                try (InputStream in = this.p.getResource(ARQUIVO);){
                    if (in == null) {
                        this.p.getLogger().warning("Pack n\u00e3o encontrado dentro do plugin.");
                        return;
                    }
                    this.pack = in.readAllBytes();
                }
            }
            this.sha1 = ServidorPack.sha1(this.pack);
            this.http = HttpServer.create(new InetSocketAddress(this.porta()), 0);
            this.http.createContext("/REINOS-pack.zip", ex -> {
                try (HttpExchange twrVar0$ = ex;){
                    if (!ex.getRequestMethod().equals("GET") && !ex.getRequestMethod().equals("HEAD")) {
                        ex.sendResponseHeaders(405, -1L);
                        return;
                    }
                    ex.getResponseHeaders().add("Content-Type", "application/zip");
                    ex.getResponseHeaders().add("Cache-Control", "no-cache");
                    if (ex.getRequestMethod().equals("HEAD")) {
                        ex.sendResponseHeaders(200, -1L);
                        return;
                    }
                    ex.sendResponseHeaders(200, this.pack.length);
                    ex.getResponseBody().write(this.pack);
                }
            });
            this.http.createContext("/", ex -> {
                try (HttpExchange twrVar0$ = ex;){
                    ex.sendResponseHeaders(404, -1L);
                }
            });
            this.http.setExecutor(Executors.newFixedThreadPool(2, r -> {
                Thread t = new Thread(r, "REINOS-pack");
                t.setDaemon(true);
                return t;
            }));
            this.http.start();
            this.p.getLogger().info("Pack de texturas servido em http://<endere\u00e7o do servidor>:" + this.porta() + "/REINOS-pack.zip (SHA-1 " + this.sha1 + ", " + this.pack.length / 1024 + " KB)");
        }
        catch (IOException e) {
            this.http = null;
            this.p.getLogger().warning("N\u00e3o consegui abrir a porta " + this.porta() + " para o pack (" + e.getMessage() + "). Mude pack.servidor-embutido.porta ou use pack.url.");
        }
    }

    public void parar() {
        if (this.http != null) {
            this.http.stop(0);
            this.http = null;
        }
    }

    private final java.util.Map<String, byte[]> extras = new java.util.concurrent.ConcurrentHashMap<>();

    /** Outro plugin (ex.: REINOS Mundo) pede para servir um pack extra na mesma porta. */
    public boolean servirExtra(String nome, byte[] dados) {
        if (this.http == null || nome == null || !nome.matches("[A-Za-z0-9._-]+") || nome.equals(ARQUIVO)) {
            return false;
        }
        boolean novo = this.extras.put(nome, dados) == null;
        if (novo) {
            this.http.createContext("/" + nome, ex -> {
                try (HttpExchange twrVar0$ = ex;){
                    byte[] b = this.extras.get(nome);
                    if (b == null || !ex.getRequestMethod().equals("GET") && !ex.getRequestMethod().equals("HEAD")) {
                        ex.sendResponseHeaders(b == null ? 404 : 405, -1L);
                        return;
                    }
                    ex.getResponseHeaders().add("Content-Type", "application/zip");
                    ex.getResponseHeaders().add("Cache-Control", "no-cache");
                    if (ex.getRequestMethod().equals("HEAD")) {
                        ex.sendResponseHeaders(200, -1L);
                        return;
                    }
                    ex.sendResponseHeaders(200, b.length);
                    ex.getResponseBody().write(b);
                }
            });
        }
        return true;
    }

    public String urlExtra(Player pl, String nome) {
        if (this.externo() || !this.ativo() || !this.extras.containsKey(nome)) {
            return "";
        }
        String u = this.url(pl);
        return u.isBlank() ? "" : u.substring(0, u.lastIndexOf('/') + 1) + nome;
    }

    public String url(Player pl) {
        if (this.externo()) {
            return this.p.getConfig().getString("pack.url");
        }
        if (!this.ativo()) {
            return "";
        }
        Object host = this.p.getConfig().getString("pack.servidor-embutido.endereco", "");
        if (host == null || ((String)host).isBlank()) {
            InetSocketAddress vh = pl.getVirtualHost();
            Object object = host = vh != null ? vh.getHostString() : Bukkit.getIp();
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

