package br.reinos.colonia;

import br.reinos.ReinosPlugin;
import br.reinos.colonia.MenuHuts.Tela;
import br.reinos.modelo.Dados;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Lectern;
import org.bukkit.entity.Player;

/** O jogador vê a planta por pacotes. Somente ObrasHut pode colocar blocos reais. */
final class MenuObras {
    private final ReinosPlugin plugin;
    private final ObrasHut obras;
    private final Map<Player, ProjetoHut> previas = new IdentityHashMap<>();

    MenuObras(ReinosPlugin plugin, ObrasHut obras) {
        this.plugin = plugin;
        this.obras = obras;
    }

    boolean interagir(Player p, Block b, Material mao) {
        Dados.Reino r = plugin.huts.reino(p);
        ProjetoHut visto = previas.get(p);
        if (visto != null && (mao == Material.STICK || ObrasHut.mesmoAtril(visto, b))) {
            limpar(p);
            if (r != null && p.getUniqueId().equals(r.dono) && r.id.equals(visto.reino())) opcoes(p, r, visto);
            return true;
        }
        if (r == null || !(b.getBlockData() instanceof Lectern atril) || atril.hasBook()) return false;
        OrdemHut atual = obras.ordem(r);
        if (atual != null && ObrasHut.mesmoAtril(atual.projeto(), b)) {
            progresso(p, r);
            return true;
        }
        if (mao != Material.STICK || !p.getUniqueId().equals(r.dono) || plugin.huts.achar(b) != null
            || plugin.reinos.reinoEm(b.getWorld().getName(), b.getX(), b.getZ()) != r) return false;
        tipos(p, r, b);
        return true;
    }

    void tipos(Player p, Dados.Reino r, Block b) {
        plugin.huts.exigirDono(p, r);
        if (obras.ordem(r) != null) { progresso(p, r); return; }
        Tela t = new Tela(p, r, "Escolha a planta", 3);
        int slot = 11;
        for (Hut.Tipo tipo : Hut.Tipo.values()) {
            if (!ProjetoHut.temPlanta(tipo) || !obras.marcadorCompativel(b, tipo)) {
                slot++;
                continue;
            }
            ProjetoHut projeto = new ProjetoHut(r.id, r.fundadoEm, r.dono, b.getWorld().getUID(),
                b.getX(), b.getY(), b.getZ(), tipo, 0);
            t.botao(slot++, MenuHuts.icone(tipo), MenuHuts.nome(tipo), () -> mostrar(p, r, projeto),
                "Ocupa 7 × 7 • " + projeto.custo("madeira") + " madeira e " + projeto.custo("pedra") + " pedra",
                tipo == Hut.Tipo.LENHADOR ? "Reserva um bosque de 15 × 15."
                    : tipo == Hut.Tipo.RESIDENCIA ? "Falta só a cama, que você coloca." : "Use um terreno plano.",
                "Clique para visualizar sem gastar.");
        }
        t.botao(22, Material.BARRIER, "Sair", p::closeInventory);
        t.abrir();
    }

    private void mostrar(Player p, Dados.Reino r, ProjetoHut projeto) {
        plugin.huts.exigirDono(p, r);
        limpar(p);
        World w = p.getWorld();
        if (!w.getUID().equals(projeto.mundo())) throw new IllegalArgumentException("Volte ao atril.");
        String erro = obras.impedimento(r, projeto, 0);
        p.closeInventory();
        previas.put(p, projeto);
        for (int t = 0; t < 160; t += 10) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (previas.get(p) == projeto) MenuHuts.contorno(p, projeto.area(), projeto.y() + 0.25);
            }, t);
        }
        for (var peca : projeto.pecas()) for (var parte : peca.partes()) {
            var q = parte.local();
            if (!w.isChunkLoaded(q.x() >> 4, q.z() >> 4) || q.y() >= w.getMaxHeight()) continue;
            Block bloco = ObrasHut.bloco(w, q);
            if (bloco.getType().isAir()) p.sendBlockChange(bloco.getLocation(), projeto.dados(peca, parte));
        }
        if (erro != null) p.sendMessage(Component.text(erro, NamedTextColor.RED));
        p.sendMessage(Component.text("Prévia 3D de " + MenuHuts.nome(projeto.tipo()), NamedTextColor.GOLD)
            .append(Component.text(" • Clique no atril para girar ou construir. Agache para cancelar.", NamedTextColor.WHITE)));
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (previas.get(p) == projeto) limpar(p);
        }, 1200L);
    }

    boolean limpar(Player p) {
        ProjetoHut projeto = previas.remove(p);
        if (projeto == null) return false;
        World w = p.getWorld();
        if (p.isOnline() && w.getUID().equals(projeto.mundo())) {
            for (var peca : projeto.pecas()) for (var parte : peca.partes()) {
                var q = parte.local();
                if (!w.isChunkLoaded(q.x() >> 4, q.z() >> 4) || q.y() >= w.getMaxHeight()) continue;
                Block b = ObrasHut.bloco(w, q);
                p.sendBlockChange(b.getLocation(), b.getBlockData());
            }
        }
        return true;
    }

    void fechar() {
        for (Player p : List.copyOf(previas.keySet())) limpar(p);
    }

    private void materiais(Tela t, ProjetoHut projeto, int feitas) {
        List<ProjetoHut.Peca> pecas = projeto.pecas();
        for (String cat : List.of("madeira", "pedra")) {
            long custo = pecas.stream().skip(feitas).filter(b -> b.recurso().equals(cat)).count();
            int estoque = plugin.estoqueBau.totalDisponivel(t.reino, cat);
            boolean madeira = cat.equals("madeira");
            t.botao(madeira ? 11 : 15, madeira ? Material.OAK_LOG : Material.COBBLESTONE, custo + " de " + cat, null,
                "No estoque: " + estoque, custo > estoque ? "Faltam " + (custo - estoque) : "Material suficiente");
        }
    }

    private void opcoes(Player p, Dados.Reino r, ProjetoHut projeto) {
        Tela t = new Tela(p, r, MenuHuts.nome(projeto.tipo()) + " • Planta", 4);
        materiais(t, projeto, 0);
        String erro = obras.impedimento(r, projeto, 0);
        t.botao(13, Material.COMPASS, "Girar 90 graus", () -> mostrar(p, r, projeto.girar()),
            "Fundo para " + List.of("sul", "oeste", "norte", "leste").get(projeto.giro()));
        t.botao(20, Material.SPYGLASS, "Ver novamente", () -> mostrar(p, r, projeto));
        t.botao(22, erro == null ? Material.LIME_CONCRETE : Material.RED_CONCRETE,
            erro == null ? "Escolher construtor" : "Terreno bloqueado", erro == null ? () -> escolher(p, r, projeto) : null,
            erro == null ? "A ordem aguarda o material que faltar." : erro);
        t.botao(24, Material.BARRIER, "Descartar planta", p::closeInventory);
        t.abrir();
    }

    private void escolher(Player p, Dados.Reino r, ProjetoHut projeto) {
        Tela t = new Tela(p, r, "Quem vai construir?", 6);
        int slot = 0;
        for (var entrada : obras.candidatos(r).entrySet()) {
            int indice = entrada.getKey();
            var nome = entrada.getValue().customName();
            String rotulo = nome == null ? "Cidadão " + indice : PlainTextComponentSerializer.plainText().serialize(nome);
            t.botao(slot++, Material.PLAYER_HEAD, rotulo, () -> {
                obras.iniciar(p, r, projeto, indice);
                progresso(p, r);
            }, "Clique para iniciar a obra.", "Um recurso por bloco colocado.");
            if (slot == 45) break;
        }
        if (slot == 0) t.botao(22, Material.PAPER, "Sem construtor disponível", null,
            "Verifique a equipe da oficina", "ou aguarde um cidadão livre.");
        t.botao(49, Material.ARROW, "Voltar", () -> opcoes(p, r, projeto));
        t.abrir();
    }

    void progresso(Player p, Dados.Reino r) {
        OrdemHut ordem = obras.ordem(r);
        if (ordem == null) { p.closeInventory(); p.sendMessage("Não há obra ativa."); return; }
        ProjetoHut projeto = ordem.projeto();
        Tela t = new Tela(p, r, MenuHuts.nome(projeto.tipo()) + " • Obra", 4);
        atualizarPainel(t, ordem);
        if (p.getUniqueId().equals(r.dono)) t.botao(20, Material.RED_DYE, "Cancelar obra", () -> {
            Tela confirmar = new Tela(p, r, "Encerrar esta obra?", 3);
            confirmar.botao(11, Material.RED_CONCRETE, "Encerrar obra", () -> {
                obras.cancelar(p, r, ordem.id());
                p.closeInventory();
                p.sendMessage("Obra encerrada. Os blocos construídos ficaram no terreno.");
            }, "Os blocos já colocados ficam.", "Não há devolução de material usado.");
            confirmar.botao(15, Material.ARROW, "Continuar obra", () -> progresso(p, r));
            confirmar.abrir();
        });
        t.botao(24, Material.BARRIER, "Fechar", p::closeInventory);
        t.abrir();
    }

    private void atualizarPainel(Tela t, OrdemHut ordem) {
        Player p = t.jogador;
        Dados.Reino r = t.reino;
        ProjetoHut projeto = ordem.projeto();
        int total = projeto.pecas().size();
        int porcentagem = ordem.feitas() * 100 / total;
        for (int i = 0; i < 9; i++) {
            boolean feito = (i + 1) * total <= ordem.feitas() * 9;
            t.botao(i, feito ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE,
                porcentagem + "%", null);
        }
        materiais(t, projeto, ordem.feitas());
        t.botao(13, Material.BRICKS, ordem.feitas() + " / " + total + " blocos", null,
            "Cidadão #" + ordem.cidadao(), obras.situacao(r),
            "Atril: " + projeto.x() + ", " + projeto.y() + ", " + projeto.z());
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline() || p.getOpenInventory().getTopInventory().getHolder() != t) return;
            OrdemHut atual = obras.ordem(r);
            if (plugin.huts.reino(p) != r || atual == null || !atual.id().equals(ordem.id())) p.closeInventory();
            else atualizarPainel(t, atual);
        }, 20L);
    }
}
