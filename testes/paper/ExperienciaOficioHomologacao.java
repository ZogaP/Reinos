import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.ExperienciaOficio.Oficio;
import br.reinos.servico.ServidorPack;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.nio.file.Files;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class ExperienciaOficioHomologacao extends JavaPlugin {
    @Override public void onEnable() {
        Bukkit.getScheduler().runTaskLater(this, this::testar, 20);
    }

    private void testar() {
        try {
            var p = JavaPlugin.getPlugin(ReinosPlugin.class);
            var mundo = Bukkit.getWorlds().getFirst();
            mundo.getChunkAt(32, 32).addPluginChunkTicket(this);
            var local = new Location(mundo, 520.5, 140, 520.5);
            p.getConfig().set("cidadaos.exigir-casa", false);
            p.getConfig().set("cidadaos.rotina", "desligada");
            local.getBlock().getRelative(0, -1, 0).setType(Material.STONE, false);
            var arquivo = getDataFolder().toPath().resolve("morador");
            boolean reinicio = Files.exists(arquivo);
            var vila = p.armazem.reinos.get("oficio_teste");
            Villager morador;
            if (!reinicio) {
                vila = new Dados.Reino("oficio_teste", "Ofício");
                vila.mundo = mundo.getName();
                vila.x = 520; vila.y = 140; vila.z = 520;
                vila.cotaVila = 100;
                p.armazem.reinos.put(vila.id, vila);
                var reino = vila;
                morador = mundo.spawn(local, Villager.class, aldeao -> {
                    aldeao.setPersistent(true);
                    aldeao.getPersistentDataContainer().set(p.vida.kReino, PersistentDataType.STRING, reino.id);
                    aldeao.getPersistentDataContainer().set(p.vida.kPapel, PersistentDataType.STRING, "cidadao");
                    aldeao.getPersistentDataContainer().set(p.vida.kIndice, PersistentDataType.INTEGER, 0);
                    aldeao.getPersistentDataContainer().set(p.vida.kProfissao, PersistentDataType.STRING, "LENHADOR");
                });
                for (int n = 1; n <= 20; n++) p.armazem.receberCarga(vila, morador.getUniqueId(), "madeira", n, 1);
                Files.createDirectories(arquivo.getParent());
                Files.writeString(arquivo, morador.getUniqueId().toString());
            } else {
                morador = (Villager) Bukkit.getEntity(UUID.fromString(Files.readString(arquivo)));
            }
            verificar(morador != null && vila != null, "morador ou vila ausente");
            p.armazem.receberCarga(vila, morador.getUniqueId(), "madeira", 20, 1);
            verificar(p.armazem.experienciaOficio(morador.getUniqueId(), Oficio.LENHADOR) == 20,
                "experiência perdeu persistência ou repetiu o recibo");
            p.getConfig().set("pack.url", "https://example.invalid/teste.zip");
            p.getConfig().set("renaissance.ativo", "auto");
            try (var pacote = p.getResource("REINOS-pack.zip")) {
                p.getConfig().set("pack.sha1", ServidorPack.sha1(pacote.readAllBytes()));
            }
            p.corpos.vestir(morador, vila, "cidadao", 0);
            var corpo = (Mannequin) Bukkit.getEntity(p.corpos.corpoDe(morador));
            var peito = corpo.getEquipment().getChestplate();
            verificar(peito != null && peito.getData(DataComponentTypes.EQUIPPABLE).assetId().toString()
                .equals("reinos:insignia_oficial"), "camada do Claude ausente");
            p.getConfig().set("pack.sha1", "0");
            p.corpos.vestir(morador, vila, "cidadao", 0);
            verificar(corpo.getEquipment().getChestplate().isEmpty(), "insígnia visível sem o pack correto");
            mundo.save();
            getLogger().info("OFICIO PASS recibo idempotente, oficial e fallback reinicio=" + reinicio);
        } catch (Throwable erro) {
            getLogger().log(java.util.logging.Level.SEVERE, "OFICIO FAIL", erro);
        }
        Bukkit.shutdown();
    }

    private static void verificar(boolean ok, String motivo) {
        if (!ok) throw new IllegalStateException(motivo);
    }
}
