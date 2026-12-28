package br.reinos.colonia;

import br.reinos.dados.ArquivoDuravel;
import br.reinos.dados.PagamentoHut;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/** Diário de uma melhoria. O nível só é exposto depois de confirmar o pagamento. */
final class MelhoriasHut {
    private final Path arquivo;
    private PagamentoHut pendente;

    MelhoriasHut(Path arquivo) {
        this.arquivo = arquivo;
        if (!Files.exists(arquivo)) return;
        try {
            var dados = new YamlConfiguration();
            dados.load(arquivo.toFile());
            if (!dados.contains("id")) {
                if (!dados.getKeys(false).isEmpty()) throw new IllegalArgumentException("Ordem sem identificador");
                return;
            }
            var baixas = new ArrayList<PagamentoHut.Baixa>();
            ConfigurationSection secoes = dados.getConfigurationSection("baixas");
            if (secoes != null) {
                for (String chave : secoes.getKeys(false)) {
                    var secao = secoes.getConfigurationSection(chave);
                    baixas.add(new PagamentoHut.Baixa(secao.getString("posicao"),
                        UUID.fromString(secao.getString("identidade")), secao.getInt("quantidade")));
                }
            }
            this.pendente = new PagamentoHut(UUID.fromString(dados.getString("id")), dados.getString("hut"),
                dados.getString("reino"), dados.getLong("fundadoEm"), UUID.fromString(dados.getString("mundo")),
                dados.getInt("nivelAnterior"), dados.getInt("virtual"), baixas);
        } catch (IOException | InvalidConfigurationException | RuntimeException erro) {
            throw new IllegalStateException("Diário de melhoria inválido", erro);
        }
    }

    boolean temPendente() {
        return this.pendente != null;
    }

    PagamentoHut pendente() {
        return this.pendente;
    }

    void gravar(PagamentoHut ordem) throws IOException {
        var dados = new YamlConfiguration();
        if (ordem != null) {
            dados.set("id", ordem.id().toString());
            dados.set("hut", ordem.hut());
            dados.set("reino", ordem.reino());
            dados.set("fundadoEm", ordem.fundadoEm());
            dados.set("mundo", ordem.mundo().toString());
            dados.set("nivelAnterior", ordem.nivelAnterior());
            dados.set("virtual", ordem.virtual());
            int indice = 0;
            for (var baixa : ordem.baixas()) {
                var secao = dados.createSection("baixas." + indice++);
                secao.set("posicao", baixa.posicao());
                secao.set("identidade", baixa.identidade().toString());
                secao.set("quantidade", baixa.quantidade());
            }
        }
        try {
            ArquivoDuravel.salvar(dados, this.arquivo.toFile());
            this.pendente = ordem;
        } catch (ArquivoDuravel.SubstituicaoSemConfirmacao erro) {
            if (ordem != null) this.pendente = ordem;
            throw erro;
        }
    }
}
