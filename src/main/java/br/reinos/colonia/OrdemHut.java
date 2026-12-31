package br.reinos.colonia;

import br.reinos.dados.ArquivoDuravel;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;

/** O endereço do atril e o índice persistente permitem retomar a obra após reinício. */
record OrdemHut(String id, ProjetoHut projeto, int cidadao, int feitas) {
    OrdemHut {
        if (cidadao < 0 || feitas < 0 || feitas > projeto.pecas().size())
            throw new IllegalArgumentException("Progresso de obra inválido");
    }

    OrdemHut avancar() { return new OrdemHut(id, projeto, cidadao, feitas + 1); }

    static Map<String, OrdemHut> carregar(File arquivo) throws Exception {
        Map<String, OrdemHut> ordens = new LinkedHashMap<>();
        if (!arquivo.exists()) return ordens;
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(arquivo);
        for (String id : yaml.getKeys(false)) {
            var sec = yaml.getConfigurationSection(id);
            if (sec == null || sec.getInt("planta") != ProjetoHut.VERSAO) throw new IOException("Planta desconhecida em " + id);
            ProjetoHut projeto = new ProjetoHut(sec.getString("reino"), sec.getLong("fundacao"),
                UUID.fromString(sec.getString("dono")), UUID.fromString(sec.getString("mundo")),
                sec.getInt("x"), sec.getInt("y"), sec.getInt("z"),
                Hut.Tipo.valueOf(sec.getString("tipo")), sec.getInt("giro"));
            OrdemHut ordem = new OrdemHut(id, projeto, sec.getInt("cidadao", -1), sec.getInt("feitas", -1));
            if (ordens.put(projeto.reino(), ordem) != null) throw new IOException("Duas obras no mesmo reino");
        }
        return ordens;
    }

    static void salvar(File arquivo, Map<String, OrdemHut> ordens) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        for (OrdemHut ordem : ordens.values()) {
            ProjetoHut p = ordem.projeto;
            var sec = yaml.createSection(ordem.id);
            sec.set("planta", ProjetoHut.VERSAO);
            sec.set("reino", p.reino());
            sec.set("fundacao", p.fundacao());
            sec.set("dono", p.dono().toString());
            sec.set("mundo", p.mundo().toString());
            sec.set("x", p.x());
            sec.set("y", p.y());
            sec.set("z", p.z());
            sec.set("tipo", p.tipo().name());
            sec.set("giro", p.giro());
            sec.set("cidadao", ordem.cidadao);
            sec.set("feitas", ordem.feitas);
        }
        ArquivoDuravel.salvar(yaml, arquivo);
    }
}
