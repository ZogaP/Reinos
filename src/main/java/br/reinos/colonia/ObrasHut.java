package br.reinos.colonia;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.servico.Evolucao;
import java.io.File;
import java.io.IOException;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Lectern;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;

/** Uma frente por reino. A ordem só avança com o cidadão presente e o próximo insumo disponível. */
final class ObrasHut {
    private final ReinosPlugin plugin;
    private final List<NamespacedKey> cargas;
    private final NamespacedKey marcador;
    private final File arquivo;
    private Map<String, OrdemHut> ordens;
    private final Map<String, UUID> operarios = new HashMap<>();
    private final Map<String, String> situacoes = new HashMap<>();
    private boolean bloqueada;

    ObrasHut(ReinosPlugin plugin) {
        this.plugin = plugin;
        cargas = List.of("carga_madeira", "carga_colheita", "carga_minerio").stream()
            .map(nome -> new NamespacedKey(plugin, nome)).toList();
        marcador = new NamespacedKey(plugin, "marcador_hut");
        arquivo = new File(plugin.getDataFolder(), "obras-huts.yml");
        try {
            ordens = OrdemHut.carregar(arquivo);
        } catch (Exception erro) {
            ordens = Map.of();
            bloquear(erro);
        }
        Bukkit.getScheduler().runTaskTimer(plugin, this::tique, 40L, 10L);
    }

    private void bloquear(Exception erro) {
        bloqueada = true;
        fechar();
        plugin.getLogger().log(java.util.logging.Level.SEVERE, "Obras de huts suspensas. Confira obras-huts.yml.", erro);
    }

    private void atualizar(String reino, OrdemHut ordem) {
        if (bloqueada) throw new IllegalStateException("Obras suspensas por erro de gravação.");
        var copia = new LinkedHashMap<>(ordens);
        if (ordem == null) copia.remove(reino);
        else copia.put(reino, ordem);
        try {
            OrdemHut.salvar(arquivo, copia);
            ordens = copia;
        } catch (IOException erro) {
            bloquear(erro);
            throw new IllegalStateException("Falha ao salvar a ordem de obra.", erro);
        }
    }

    OrdemHut ordem(Dados.Reino r) {
        OrdemHut o = ordens.get(r.id);
        return o != null && o.projeto().fundacao() == r.fundadoEm ? o : null;
    }

    boolean emServico(Dados.Reino r, int indice) {
        OrdemHut o = ordem(r);
        return o != null && o.cidadao() == indice;
    }

    boolean reservada(Dados.Reino r, Area area) {
        OrdemHut o = ordem(r);
        return o != null && o.projeto().area().sobrepoe(area);
    }

    String situacao(Dados.Reino r) {
        return situacoes.getOrDefault(r.id, "Aguardando o construtor");
    }

    static Block bloco(World w, ProjetoHut.Ponto ponto) {
        return w.getBlockAt(ponto.x(), ponto.y(), ponto.z());
    }

    static boolean mesmoAtril(ProjetoHut p, Block b) {
        return p.mundo().equals(b.getWorld().getUID()) && b.getX() == p.x() && b.getY() == p.y() && b.getZ() == p.z();
    }

    boolean marcadorCompativel(Block b, Hut.Tipo tipo) {
        if (!(b.getState(false) instanceof org.bukkit.block.Lectern atril)) return false;
        String id = atril.getPersistentDataContainer().get(marcador, PersistentDataType.STRING);
        return id == null || id.equalsIgnoreCase(tipo.name());
    }

    private boolean terreno(Dados.Reino r, World w, int x, int y, int z) {
        return plugin.reinos.reinoEm(w.getName(), x, z) == r && !Evolucao.dentroDeCasaPrivada(r, x, z)
            && !plugin.noSpawnProtegido(new Location(w, x, y, z));
    }

    String impedimento(Dados.Reino r, ProjetoHut p, int feitas) {
        return impedimento(r, p, feitas, true);
    }

    private String impedimento(Dados.Reino r, ProjetoHut p, int feitas, boolean planejamento) {
        if (bloqueada) return "Obras suspensas. Confira o arquivo de obras.";
        World w = Bukkit.getWorld(p.mundo());
        if (w == null || !w.getName().equals(r.mundo) || !r.id.equals(p.reino()) || p.fundacao() != r.fundadoEm
            || !p.dono().equals(r.dono)) return "Reino, mundo ou soberano mudou.";
        Area a = p.area();
        if (a.minY() <= w.getMinHeight() || a.maxY() >= w.getMaxHeight()) return "Fora da altura do mundo.";
        if (plugin.construtor.emObra(r) || plugin.evolucao.emObra(r)) return "Aguarde a obra do reino.";
        for (Hut h : plugin.huts.listar(r))
            if (h.mundo().equals(r.mundo) && h.area().sobrepoe(a)) return "Área sobreposta a " + h.id();
        for (int x : new int[]{a.minX(), a.maxX()})
            for (int z : new int[]{a.minZ(), a.maxZ()})
                if (!terreno(r, w, x, p.y(), z)) return "A área precisa caber no território livre.";
        for (int lateral = -2; lateral <= 2; lateral++) {
            for (int fundo = 0; fundo <= 5; fundo++) {
                var q = p.ponto(lateral, 0, fundo);
                if (!w.isChunkLoaded(q.x() >> 4, q.z() >> 4)) return "Aproxime-se para carregar o terreno.";
                if (!terreno(r, w, q.x(), q.y(), q.z())) return "Área privada ou protegida.";
                Block solo = w.getBlockAt(q.x(), q.y() - 1, q.z());
                if (!solo.getType().isSolid() || solo.getState(false) instanceof org.bukkit.block.Container)
                    return "Falta piso firme em " + q.x() + ", " + q.z();
                if (lateral == 0 && fundo == 3 && (!solo.getRelative(0, 1, 0).isPassable()
                    || !solo.getRelative(0, 2, 0).isPassable())) return "Libere o centro para o construtor.";
            }
        }
        Block atril = w.getBlockAt(p.x(), p.y(), p.z());
        if (!(atril.getBlockData() instanceof Lectern l) || l.hasBook()) return "Reponha o atril vazio no ponto inicial.";
        if (!marcadorCompativel(atril, p.tipo())) return "O marcador pertence a outra profissão.";
        List<ProjetoHut.Peca> pecas = p.pecas();
        for (int i = 0; i < pecas.size(); i++) {
            var peca = pecas.get(i);
            for (var parte : peca.partes()) {
                Block b = bloco(w, parte.local());
                // No orçamento verifique a planta inteira. Durante a obra revalide o registro
                // da vila só para a peça atual, mantendo a detecção de obstáculos na planta toda.
                boolean ocupado = !b.getType().isAir()
                    || (planejamento || i == feitas) && plugin.construtor.protegidoDaColeta(b);
                if (i < feitas ? b.getType() != peca.material() : ocupado)
                    return (i < feitas ? "Reponha " + peca.material() : "Espaço ocupado") + " em "
                        + b.getX() + ", " + b.getY() + ", " + b.getZ();
            }
        }
        return null;
    }

    Map<Integer, Mob> candidatos(Dados.Reino r) {
        Map<Integer, Mob> resultado = new TreeMap<>();
        Set<Integer> construtores = new HashSet<>(), ocupados = new HashSet<>();
        for (Hut h : plugin.huts.listar(r)) {
            if (h.tipo() == Hut.Tipo.CONSTRUTOR) construtores.addAll(h.trabalhadores());
            else ocupados.addAll(h.trabalhadores());
        }
        for (var e : plugin.vida.entidades(r, "cidadao")) {
            if (!(e instanceof Mob m) || !m.isValid() || m.isDead()) continue;
            var dados = m.getPersistentDataContainer();
            if (cargas.stream().anyMatch(k -> dados.getOrDefault(k, PersistentDataType.INTEGER, 0) > 0)) continue;
            int i = m.getPersistentDataContainer().getOrDefault(plugin.vida.kIndice, PersistentDataType.INTEGER, -1);
            if (i < 0 || i >= r.cidadaos() || ocupados.contains(i) || !construtores.isEmpty() && !construtores.contains(i)) continue;
            if (!plugin.construtor.ocupadoEmObra(m.getUniqueId()) || m.getUniqueId().equals(operarios.get(r.id)))
                resultado.put(i, m);
        }
        return resultado;
    }

    void iniciar(Player jogador, Dados.Reino r, ProjetoHut projeto, int indice) {
        plugin.huts.exigirDono(jogador, r);
        if (ordem(r) != null) throw new IllegalStateException("Já existe uma obra no reino.");
        if (!jogador.getWorld().getUID().equals(projeto.mundo())) throw new IllegalArgumentException("Volte ao mundo da obra.");
        String erro = impedimento(r, projeto, 0);
        if (erro != null) throw new IllegalArgumentException(erro);
        if (!candidatos(r).containsKey(indice)) throw new IllegalArgumentException("Construtor indisponível.");
        atualizar(r.id, new OrdemHut("hut-" + UUID.randomUUID(), projeto, indice, 0));
        situacoes.remove(r.id);
    }

    void cancelar(Player jogador, Dados.Reino r, String id) {
        plugin.huts.exigirDono(jogador, r);
        OrdemHut atual = ordem(r);
        if (atual == null || !atual.id().equals(id)) throw new IllegalStateException("Esta obra já terminou.");
        atualizar(r.id, null);
        liberar(r.id);
        situacoes.remove(r.id);
    }

    private void liberar(String reino) {
        UUID id = operarios.remove(reino);
        if (id == null) return;
        plugin.construtor.liberar(id);
        if (Bukkit.getEntity(id) instanceof Mob m) {
            m.getPathfinder().stopPathfinding();
            m.getEquipment().setItemInMainHand(null);
        }
    }

    public void fechar() {
        for (String reino : List.copyOf(operarios.keySet())) liberar(reino);
    }

    private void tique() {
        if (bloqueada) return;
        for (OrdemHut o : List.copyOf(ordens.values())) {
            String id = o.projeto().reino();
            Dados.Reino r = plugin.armazem.reinos.get(id);
            if (r == null || r.fundadoEm != o.projeto().fundacao()) {
                liberar(id);
                continue;
            }
            try {
                String estado = trabalhar(r, o);
                if (estado != null) situacoes.put(id, estado);
            } catch (IllegalStateException erro) {
                liberar(id);
                situacoes.put(id, erro.getMessage());
                if (bloqueada) return;
            }
        }
    }

    private String pausa(Dados.Reino r, String motivo) {
        liberar(r.id);
        return motivo;
    }

    private String trabalhar(Dados.Reino r, OrdemHut o) {
        ProjetoHut p = o.projeto();
        List<ProjetoHut.Peca> pecas = p.pecas();
        boolean registrada = plugin.huts.listar(r).stream().anyMatch(h -> h.id().equals(o.id()));
        if (!registrada) {
            String erro = impedimento(r, p, o.feitas(), false);
            if (erro != null) return pausa(r, erro);
        }
        if (registrada || o.feitas() == pecas.size()) {
            plugin.huts.concluir(r, p, o.id(), o.cidadao());
            atualizar(r.id, null);
            liberar(r.id);
            situacoes.remove(r.id);
            Player dono = Bukkit.getPlayer(p.dono());
            if (dono != null) dono.sendMessage(p.tipo() == Hut.Tipo.RESIDENCIA
                ? "Residência pronta! Ponha uma cama encostada na parede para ela valer como moradia."
                : "Construção pronta! Abra o atril para administrar.");
            return null;
        }

        var peca = pecas.get(o.feitas());
        if (plugin.estoqueBau.totalDisponivel(r, peca.recurso()) == 0)
            return pausa(r, "Falta " + peca.recurso() + " no estoque do reino.");
        Mob mob = candidatos(r).get(o.cidadao());
        if (mob == null || !mob.getWorld().getUID().equals(p.mundo())) return pausa(r, "Aguardando o cidadão escolhido.");
        if (!plugin.rotina.podeTrabalhar(mob)) return pausa(r, "Fora do horário de trabalho.");
        UUID uuid = mob.getUniqueId();
        if (!uuid.equals(operarios.get(r.id))) {
            liberar(r.id);
            plugin.trabalho.esquecer(uuid);
            plugin.construtor.reservar(uuid);
            operarios.put(r.id, uuid);
        }

        Block b = bloco(mob.getWorld(), peca.local());
        Location centro = b.getLocation().add(0.5, 0.5, 0.5);
        Location posto = bloco(mob.getWorld(), p.posto()).getLocation().add(0.5, 0, 0.5);
        // Na borda do posto o próprio corpo pode bloquear a próxima parede.
        double alcance = ProjetoHut.ALCANCE + 1.0;
        if (mob.getLocation().distanceSquared(posto) > 1.0 || mob.getEyeLocation().distanceSquared(centro) > alcance * alcance) {
            if (!mob.getPathfinder().hasPath() || Bukkit.getCurrentTick() % 40 < 10)
                plugin.rotina.moverEmObra(r, mob, posto);
            return "A caminho. Mantenha livre o centro da obra.";
        }
        mob.getPathfinder().stopPathfinding();
        for (var parte : peca.partes()) {
            Block alvo = bloco(mob.getWorld(), parte.local());
            if (!alvo.getWorld().getNearbyEntities(BoundingBox.of(alvo), e -> e instanceof LivingEntity).isEmpty())
                return "Alguém ocupa o próximo bloco.";
            if (!alvo.getType().isAir()) return pausa(r, "Bloco ocupado.");
        }
        int pendente = r.estoque.getOrDefault(peca.recurso(), 0);
        if (plugin.estoqueBau.retirar(r, peca.recurso(), 1) != 1)
            return pausa(r, "Aguardando " + peca.recurso());
        mob.lookAt(centro);
        mob.getEquipment().setItemInMainHand(new ItemStack(peca.material()));
        mob.swingMainHand();
        plugin.corpos.balancar(mob);
        for (var parte : peca.partes()) {
            Block alvo = bloco(mob.getWorld(), parte.local());
            alvo.setBlockData(p.dados(peca, parte), false);
            plugin.construtor.preservarBlocoDaHut(alvo);
            plugin.trabalho.marcarColocado(alvo);
        }
        b.getWorld().playSound(centro, b.getBlockSoundGroup().getPlaceSound(), 0.55f, 1f);
        if (r.estoque.getOrDefault(peca.recurso(), 0) != pendente) plugin.armazem.salvar();
        atualizar(r.id, o.avancar());
        return "Construindo";
    }
}
