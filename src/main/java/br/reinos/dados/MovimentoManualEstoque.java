package br.reinos.dados;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

/** Ordem de transferência manual. Cada alteração pode ser reaplicada com o recibo do seu inventário. */
public record MovimentoManualEstoque(UUID id, UUID jogador, String reino, long fundadoEm, boolean deposito,
                                    List<Slot> pessoal, List<Recipiente> recipientes, Map<String, Integer> virtual) {
    public MovimentoManualEstoque {
        pessoal = List.copyOf(pessoal);
        recipientes = List.copyOf(recipientes);
        virtual = Map.copyOf(virtual);
    }

    public record Slot(int indice, ItemStack antes, ItemStack depois) {}
    public record Recipiente(String posicao, UUID identidade, List<Slot> slots) {
        public Recipiente {
            slots = List.copyOf(slots);
        }
    }

    public void gravar(ConfigurationSection dados) {
        dados.set("id", id.toString());
        dados.set("jogador", jogador.toString());
        dados.set("reino", reino);
        dados.set("fundadoEm", fundadoEm);
        dados.set("deposito", deposito);
        gravarSlots(dados.createSection("pessoal"), pessoal);
        var fisicos = dados.createSection("recipientes");
        int indice = 0;
        for (Recipiente r : recipientes) {
            var recipiente = fisicos.createSection(Integer.toString(indice++));
            recipiente.set("posicao", r.posicao());
            recipiente.set("identidade", r.identidade().toString());
            gravarSlots(recipiente.createSection("slots"), r.slots());
        }
        dados.createSection("virtual", virtual);
    }

    public static MovimentoManualEstoque ler(ConfigurationSection dados) {
        var fisicos = dados.getConfigurationSection("recipientes");
        var recipientes = new ArrayList<Recipiente>();
        for (String chave : fisicos.getKeys(false)) {
            var r = fisicos.getConfigurationSection(chave);
            recipientes.add(new Recipiente(r.getString("posicao"), UUID.fromString(r.getString("identidade")),
                lerSlots(r.getConfigurationSection("slots"))));
        }
        var virtual = dados.getConfigurationSection("virtual");
        var saldos = new LinkedHashMap<String, Integer>();
        for (String chave : virtual.getKeys(false)) saldos.put(chave, virtual.getInt(chave));
        return new MovimentoManualEstoque(UUID.fromString(dados.getString("id")), UUID.fromString(dados.getString("jogador")),
            dados.getString("reino"), dados.getLong("fundadoEm"), dados.getBoolean("deposito"),
            lerSlots(dados.getConfigurationSection("pessoal")), recipientes, saldos);
    }

    private static void gravarSlots(ConfigurationSection dados, List<Slot> slots) {
        for (Slot slot : slots) {
            var secao = dados.createSection(Integer.toString(slot.indice()));
            secao.set("antes", slot.antes());
            secao.set("depois", slot.depois());
        }
    }

    private static List<Slot> lerSlots(ConfigurationSection dados) {
        var slots = new ArrayList<Slot>();
        for (String chave : dados.getKeys(false)) {
            var secao = dados.getConfigurationSection(chave);
            slots.add(new Slot(Integer.parseInt(chave), secao.getItemStack("antes"), secao.getItemStack("depois")));
        }
        return slots;
    }
}
