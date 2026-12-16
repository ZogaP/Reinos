package br.reinos.mundo;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.persistence.PersistentDataType;

/** Guia do REINOS: livro com comandos e regras. O texto fica em plugins/ReinosMundo/livro.txt (páginas separadas por "---"). */
final class Livro {
    private final MundoPlugin p;
    private final NamespacedKey chave;
    Livro(MundoPlugin p) {
        this.p = p;
        this.chave = new NamespacedKey(p, "guia");
        if (!new File(p.getDataFolder(), "livro.txt").exists()) p.saveResource("livro.txt", false);
    }

    List<String> paginas() {
        String txt;
        try { txt = Files.readString(new File(p.getDataFolder(), "livro.txt").toPath(), StandardCharsets.UTF_8); }
        catch (Exception e) {
            try (var in = p.getResource("livro.txt")) { txt = new String(in.readAllBytes(), StandardCharsets.UTF_8); }
            catch (Exception e2) { return List.of("Guia indisponível."); }
        }
        List<String> l = new ArrayList<>();
        for (String pg : txt.replace("\r", "").split("\n---\n")) {
            String t = pg.lines().filter(x -> !x.startsWith("#")).reduce((a, b) -> a + "\n" + b).orElse("").strip();
            if (!t.isEmpty()) l.add(t);
        }
        return l;
    }

    ItemStack criar() {
        ItemStack it = new ItemStack(Material.WRITTEN_BOOK);
        it.editMeta(BookMeta.class, m -> {
            m.setTitle("Guia do REINOS");
            m.setAuthor("REINOS");
            m.setGeneration(BookMeta.Generation.ORIGINAL);
            LegacyComponentSerializer leg = LegacyComponentSerializer.legacyAmpersand();
            for (String pg : paginas()) m.addPages(leg.deserialize(pg));   // addPages existe igual no 26.1 e no 26.3
            m.getPersistentDataContainer().set(chave, PersistentDataType.BYTE, (byte) 1);
        });
        return it;
    }
}
