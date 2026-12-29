package br.reinos.colonia;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.io.IOException;
import java.util.*;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Lectern;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

/** Regras únicas para o menu do atril e os comandos legados. */
public final class HutsJogo {
    private final ReinosPlugin plugin;
    private final RegistroHuts registro;
    private final Map<UUID, Location> primeira = new HashMap<>();

    public HutsJogo(ReinosPlugin plugin) {
        this.plugin = plugin;
        registro = ArquivoHuts.carregar(plugin.getDataFolder().toPath().resolve("huts.yml"));
    }

 public Hut posto(Dados.Reino r, org.bukkit.entity.Mob m, Hut.Tipo tipo){
  int indice=m.getPersistentDataContainer().getOrDefault(plugin.vida.kIndice,org.bukkit.persistence.PersistentDataType.INTEGER,-1);
  return registro.doReino(r.id).stream().filter(h->h.tipo()==tipo&&h.mundo().equals(m.getWorld().getName())&&h.trabalhadores().contains(indice)).findFirst().orElse(null);
 }
 public boolean areaDeOutraHut(Dados.Reino r,Block b){
  return registro.doReino(r.id).stream().anyMatch(h->h.tipo()!=Hut.Tipo.LENHADOR&&h.mundo().equals(b.getWorld().getName())&&h.area().contem(b.getX(),b.getY(),b.getZ()));
 }
 public boolean emAreaDePosto(Dados.Reino reino, Block bloco) {
  return registro.doReino(reino.id).stream().anyMatch(posto ->
   posto.mundo().equals(bloco.getWorld().getName()) && posto.area().contem(bloco.getX(), bloco.getY(), bloco.getZ()));
 }
 public Area areaLenhador(Dados.Reino r, org.bukkit.entity.Mob m){Hut h=posto(r,m,Hut.Tipo.LENHADOR);return h==null?null:h.area();}
 public boolean permiteTrabalho(Dados.Reino r, org.bukkit.entity.Mob m, Block alvo){
  Hut h=posto(r,m,Hut.Tipo.LENHADOR);
  if(h==null)return registro.doReino(r.id).stream().noneMatch(x->x.tipo()==Hut.Tipo.LENHADOR);
  return h.area().contem(alvo.getX(),alvo.getY(),alvo.getZ());
 }
 public List<Hut> armazens(Dados.Reino reino) {
  return registro.doReino(reino.id).stream().filter(hut -> hut.tipo() == Hut.Tipo.ARMAZEM).toList();
 }

    Dados.Reino reino(Player p) {
        return plugin.armazem.reinoDe(p.getUniqueId());
    }

    Hut achar(Block b) {
        return registro.todas().stream().filter(h -> h.mundo().equals(b.getWorld().getName())
            && h.x() == b.getX() && h.y() == b.getY() && h.z() == b.getZ()).findFirst().orElse(null);
    }

    List<Hut> listar(Dados.Reino r) {
        return registro.doReino(r.id);
    }

    void sair(Player p) {
        primeira.remove(p.getUniqueId());
    }

    void exigirDono(Player p, Dados.Reino r) {
        if (r == null || reino(p) != r || !p.getUniqueId().equals(r.dono))
            throw new IllegalArgumentException("Apenas o soberano administra as construções.");
    }

    private Hut salvar(Player p, Dados.Reino r, Hut anterior, Hut novo) {
        exigirDono(p, r);
        return gravar(r, anterior, novo);
    }

    private Hut gravar(Dados.Reino r, Hut anterior, Hut novo) {
        if (!r.id.equals(novo.reinoId()) || !Objects.equals(registro.obter(novo.id()).orElse(null), anterior))
            throw new IllegalStateException("A construção mudou. Abra o atril novamente.");
        RegistroHuts copia = registro.copia();
        copia.registrar(novo);
        gravar(copia);
        registro.registrar(novo);
        return novo;
    }

    private void gravar(RegistroHuts copia) {
        try {
            ArquivoHuts.salvar(plugin.getDataFolder().toPath().resolve("huts.yml"), copia);
        } catch (IOException erro) {
            plugin.getLogger().severe("Falha ao salvar huts.yml: " + erro.getMessage());
            throw new IllegalStateException("Não foi possível salvar a construção.", erro);
        }
    }

    /** Desfaz só o registro. Blocos, itens e moradores ficam, e a área pode ser registrada de novo. */
    void apagar(Player p, Dados.Reino r, Hut h) {
        exigirDono(p, r);
        if (!r.id.equals(h.reinoId()) || registro.obter(h.id()).isEmpty())
            throw new IllegalStateException("Essa construção não existe mais.");
        RegistroHuts copia = registro.copia();
        copia.apagar(h.id());
        gravar(copia);
        Hut atual = registro.obter(h.id()).orElseThrow();
        registro.apagar(h.id());
        plugin.estoqueBau.liberarVinculos(r, atual);
    }

    Hut registrar(Player p, Dados.Reino r, Block b, Hut.Tipo tipo, Area area) {
        exigirDono(p, r);
        if (plugin.obrasHut != null && plugin.obrasHut.reservada(r, area))
            throw new IllegalArgumentException("A área pertence a uma obra em andamento.");
        if (b == null || !b.getWorld().equals(p.getWorld()) || !(b.getBlockData() instanceof Lectern atril)
            || atril.hasBook() || achar(b) != null)
            throw new IllegalArgumentException("Escolha um atril vazio e livre.");
        if (!area.tamanhoValido(64, 32) || !area.contem(b.getX(), b.getY(), b.getZ()))
            throw new IllegalArgumentException("Inclua o atril na área de até 64 × 32 × 64.");
        String mundo = b.getWorld().getName();
        for (int x : new int[]{area.minX(), area.maxX()})
            for (int z : new int[]{area.minZ(), area.maxZ()})
                if (plugin.reinos.reinoEm(mundo, x, z) != r)
                    throw new IllegalArgumentException("Marque os quatro cantos dentro do reino.");
        if (plugin.reinos.reinoEm(mundo, b.getX(), b.getZ()) != r || plugin.noSpawnProtegido(b.getLocation()))
            throw new IllegalArgumentException("Atril fora do reino ou em área protegida.");
        String id = "hut-" + UUID.randomUUID().toString().substring(0, 8);
        return salvar(p, r, null, new Hut(id, r.id, mundo, tipo, b.getX(), b.getY(), b.getZ(),
            1, area, List.of(), List.of()));
    }

    void concluir(Dados.Reino r, ProjetoHut projeto, String id, int indice) {
        if (registro.obter(id).isPresent()) return;
        boolean vincular = projeto.tipo() == Hut.Tipo.CONSTRUTOR
            && listar(r).stream().noneMatch(h -> h.trabalhadores().contains(indice));
        gravar(r, null, new Hut(id, r.id, r.mundo, projeto.tipo(), projeto.x(), projeto.y(), projeto.z(),
            1, projeto.area(), vincular ? List.of(indice) : List.of(), List.of()));
    }

    Hut trabalhador(Player p, Dados.Reino r, Hut h, int indice, boolean atribuir) {
        List<Integer> equipe = new ArrayList<>(h.trabalhadores());
        if (plugin.obrasHut != null && plugin.obrasHut.emServico(r, indice))
            throw new IllegalArgumentException("Aguarde ou cancele a obra deste cidadão.");
        if (atribuir) {
            if (indice < 0 || indice >= r.cidadaos()) throw new IllegalArgumentException("Cidadão indisponível.");
            if (!equipe.contains(indice)) equipe.add(indice);
        } else equipe.remove(Integer.valueOf(indice));
        return salvar(p, r, h, new Hut(h.id(), h.reinoId(), h.mundo(), h.tipo(), h.x(), h.y(), h.z(),
            h.nivel(), h.area(), equipe, h.inventarios()));
    }

    Hut vincular(Player p, Dados.Reino r, Hut h, Block b, String categoria) {
        exigirDono(p, r);
        var partes = plugin.estoqueBau.validarVinculo(r, h, b, categoria);
        Set<String> chaves = new LinkedHashSet<>(h.inventarios());
        for (Block parte : partes) chaves.add(plugin.estoqueBau.coordenadasHut(parte));
        Hut nova = salvar(p, r, h, new Hut(h.id(), h.reinoId(), h.mundo(), h.tipo(), h.x(), h.y(), h.z(),
            h.nivel(), h.area(), h.trabalhadores(), List.copyOf(chaves)));
        plugin.estoqueBau.marcarVinculo(nova, partes, categoria);
        return nova;
    }

    Hut melhorar(Player p, Dados.Reino r, Hut h) {
        exigirDono(p, r);
        if (h.nivel() >= 5 || r.nivel <= h.nivel()) throw new IllegalArgumentException("Nível do reino insuficiente ou nível máximo.");
        int custo = 16 * h.nivel();
        if (plugin.estoqueBau.totalDisponivel(r, "madeira") < custo)
            throw new IllegalArgumentException("Faltam " + custo + " madeiras no estoque");
        // Como no PR #35, confirme o nível em disco antes de cobrar da mesma lista de depósitos.
        Hut nova = salvar(p, r, h, h.evoluir());
        plugin.estoqueBau.retirar(r, "madeira", custo);
        plugin.armazem.salvar();
        return nova;
    }

    public void comando(Player p, String[] a) {
        Dados.Reino r = reino(p);
        if (r == null) { p.sendMessage("Entre em um reino primeiro."); return; }
        if (a.length < 2) {
            p.sendMessage("Clique com a mão vazia em um atril sem livro para criar uma construção.");
            p.sendMessage("/reino hut marcar | registrar <tipo> | listar | atribuir/remover <id> <índice> | bau <id> [categoria] | melhorar <id> | apagar <id> | cronicas");
            return;
        }
        String op = a[1].toLowerCase(Locale.ROOT);
        if (op.equals("cronicas")) { cronicas(p); return; }
        if (op.equals("listar")) {
            for (Hut h : listar(r)) p.sendMessage(h.id() + " " + h.tipo() + " nível " + h.nivel() + " trabalhadores " + h.trabalhadores());
            return;
        }
        try {
            exigirDono(p, r);
            if (op.equals("marcar")) {
                primeira.put(p.getUniqueId(), p.getLocation().toBlockLocation());
                p.sendMessage("Vá ao canto oposto e use /reino hut registrar <tipo> olhando para o atril.");
                return;
            }
            if (a.length < 3) throw new IllegalArgumentException("Informe o tipo ou ID da construção.");
            if (op.equals("registrar")) {
                Location inicio = primeira.get(p.getUniqueId()), fim = p.getLocation();
                if (inicio == null || !fim.getWorld().equals(inicio.getWorld()))
                    throw new IllegalArgumentException("Marque um canto neste mundo.");
                Area area = Area.entre(inicio.getBlockX(), inicio.getBlockY(), inicio.getBlockZ(),
                    fim.getBlockX(), fim.getBlockY(), fim.getBlockZ());
                Hut h = registrar(p, r, p.getTargetBlockExact(6), Hut.Tipo.valueOf(a[2].toUpperCase(Locale.ROOT)), area);
                sair(p);
                p.sendMessage("Hut " + h.id() + " registrada. Clique no atril.");
                return;
            }
            Hut h = registro.obter(a[2]).filter(x -> x.reinoId().equals(r.id))
                .orElseThrow(() -> new IllegalArgumentException("Hut não encontrada."));
            switch (op) {
                case "atribuir", "remover" -> {
                    if (a.length < 4) throw new IllegalArgumentException("Informe o índice do cidadão.");
                    trabalhador(p, r, h, Integer.parseInt(a[3]), op.equals("atribuir"));
                }
                case "bau" -> vincular(p, r, h, p.getTargetBlockExact(6), a.length >= 4 ? a[3].toLowerCase(Locale.ROOT) : "");
                case "melhorar" -> melhorar(p, r, h);
                case "apagar" -> {
                    apagar(p, r, h);
                    p.sendMessage("Construção apagada. Os blocos e itens continuam no lugar.");
                    return;
                }
                default -> throw new IllegalArgumentException("Operação desconhecida.");
            }
            p.sendMessage("Hut atualizada.");
        } catch (IllegalArgumentException | IllegalStateException erro) {
            p.sendMessage("Operação recusada. " + erro.getMessage());
        }
    }

    void cronicas(Player p) {
        ItemStack livro = new ItemStack(Material.WRITTEN_BOOK);
        livro.editMeta(BookMeta.class, meta -> {
            meta.title(Component.text("Crônicas do Reino"));
            meta.author(Component.text("REINOS"));
            meta.addPages(Component.text("Renaissance R0.3\n\nClique com a mão vazia em um atril sem livro. Escolha a construção, confira o terreno e confirme.\n\nO atril passa a ser seu painel."),
                Component.text("Lenhador\n\nInclua árvores naturais na área. Abra a equipe no atril e escolha um cidadão.\n\nArmazém\n\nEscolha a categoria e clique no baú. Inclua as duas metades na área."));
        });
        p.openBook(livro);
    }
}
