package br.reinos.mundo;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.IOException;
import java.net.URI;
import java.nio.file.*;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;

/** Copia o datapack de biomas de dentro do .jar e o registra antes de o servidor carregar os mundos. */
public class MundoBootstrap implements PluginBootstrap {
    @Override
    public void bootstrap(BootstrapContext ctx) {
        Path destino = ctx.getDataDirectory().resolve("datapack").resolve("reinos_mundo");
        try {
            extrair(ctx.getPluginSource(), destino);
        } catch (IOException e) {
            ctx.getLogger().error("Não consegui extrair o datapack de biomas: " + e.getMessage());
            return;
        }
        ctx.getLifecycleManager().registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY, ev -> {
            try {
                ev.registrar().discoverPack(destino, "biomas", c -> c.title(Component.text("REINOS Mundo: biomas")).autoEnableOnServerStart(true));
            } catch (IOException e) {
                ctx.getLogger().error("Datapack de biomas não registrado: " + e.getMessage());
            }
        });
    }

    static void extrair(Path jar, Path destino) throws IOException {
        if (Files.exists(destino)) {
            try (Stream<Path> s = Files.walk(destino)) {
                for (Path p : s.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
            }
        }
        try (FileSystem zip = FileSystems.newFileSystem(URI.create("jar:" + jar.toUri()), Map.of())) {
            Path raiz = zip.getPath("/datapack/reinos_mundo");
            try (Stream<Path> s = Files.walk(raiz)) {
                for (Path p : s.toList()) {
                    Path alvo = destino.resolve(raiz.relativize(p).toString());
                    if (Files.isDirectory(p)) Files.createDirectories(alvo);
                    else { Files.createDirectories(alvo.getParent()); Files.copy(p, alvo, StandardCopyOption.REPLACE_EXISTING); }
                }
            }
        }
    }
}
