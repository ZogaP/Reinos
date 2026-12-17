package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.Event;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/** Client-only construction previews. Never places blocks, charges or reserves land. */
public final class PreviaBase implements Listener {
    private final ReinosPlugin p;
    private final Map<UUID, Vista> vistas = new HashMap<>();
    private static final int LOTE = 512;
    private static final class Sessao {
        final Location centro;
        final Dados.Reino reino;
        final String nome;
        final Raca raca;
        final int nivel;
        final boolean podeTrocar;
        final Long semente;
        final Long sementeOriginal;
        final AmbienteBase ambiente;
        final AmbienteBase ambienteOriginal;
        final int versao;
        final int versaoOriginal;
        final long criada = System.nanoTime();
        final Set<Long> chunks = new HashSet<>();
        VariacaoBase variacao;
        List<PlantaAldeia.Bloco> projeto=List.of();
        Sessao(Location centro, Dados.Reino reino, String nome, Raca raca, boolean podeTrocar) {
            this.centro=centro;this.reino=reino;this.nome=nome;this.raca=raca;this.podeTrocar=podeTrocar;
            nivel=reino==null?1:reino.nivel;
            versaoOriginal=reino==null?1:reino.versaoProjeto;
            versao=reino==null||podeTrocar?PlantaAldeia.versaoNova(raca):reino.versaoProjeto;
            ambienteOriginal=reino==null?AmbienteBase.PADRAO:reino.ambienteBase;
            ambiente=reino==null||podeTrocar?AmbienteBase.detectar(centro.getBlock().getBiome().getKey().toString()):reino.ambienteBase;
            sementeOriginal=reino==null?null:reino.sementeBase;
            semente=reino==null||podeTrocar&&reino.sementeBase==null?UUID.randomUUID().getMostSignificantBits():reino.sementeBase;
            variacao=reino==null?VariacaoBase.TRADICIONAL:reino.variacaoBase;
        }
    }
    private static final class Vista {
        Sessao sessao;
        final Set<Location> pontos = new HashSet<>();
        // null means restore the LIVE block when sent, never an outdated snapshot.
        final Map<Location,BlockData> fila = new LinkedHashMap<>();
    }
    public PreviaBase(ReinosPlugin p) {
        this.p=p;
        Bukkit.getPluginManager().registerEvents(this,p);
        Bukkit.getScheduler().runTaskTimer(p,this::tique,1L,1L);
    }
    public void fundar(Player pl,String nome) {
        Dados.Jogador j=p.armazem.jogador(pl.getUniqueId(),pl.getName());
        if(!j.escolheuOrigem()) { aviso(pl,"Escolha sua origem antes de escolher a base.");return; }
        Location l=pl.getLocation().getBlock().getLocation().subtract(0,1,0);
        Reinos.R validacao=p.reinos.validarFundacao(pl.getUniqueId(),pl.getName(),nome,l.getWorld().getName(),l.getBlockX(),l.getBlockY(),l.getBlockZ());
        if(!validacao.ok()){aviso(pl,validacao.msg());return;}
        abrir(pl,new Sessao(l,null,nome,j.raca,true));
    }
    public void construir(Player pl,Dados.Reino r) {
        if(r==null||!pl.getUniqueId().equals(r.dono)){aviso(pl,"Só o soberano pode escolher a base.");return;}
        if(r.aldeiaReal||p.construtor.emObra(r)){aviso(pl,"Essa aldeia já existe no mundo ou está em obras.");return;}
        World w=Bukkit.getWorld(r.mundo);
        if(w==null){aviso(pl,"O mundo do reino não está disponível.");return;}
        abrir(pl,new Sessao(new Location(w,r.x,r.y,r.z),r,null,p.vida.racaDo(r),!p.construtor.temProjeto(r)&&r.casasConstruidas<0));
    }
    private boolean perto(Player pl,Location centro) {
        return pl.getWorld().equals(centro.getWorld())&&pl.getLocation().distanceSquared(centro)<=64*64;
    }
    private void abrir(Player pl,Sessao s) {
        if(!perto(pl,s.centro)){aviso(pl,"Aproxime-se do centro do reino para ver a base (até 64 blocos).");return;}
        if(!vistas.containsKey(pl.getUniqueId())&&vistas.size()>=8){aviso(pl,"Há muitas prévias abertas. Tente novamente em instantes.");return;}
        Vista v=vistas.computeIfAbsent(pl.getUniqueId(),id->new Vista());
        if(!desenhar(pl,v,s)){if(v.sessao==null&&v.fila.isEmpty())vistas.remove(pl.getUniqueId());return;}
        v.sessao=s;
        controles(pl,s);
    }
    private Construtor.Projeto projetar(Sessao s) {
        Dados.Reino r=s.reino;
        if(r==null) {
            r=new Dados.Reino("_previa",s.nome);r.mundo=s.centro.getWorld().getName();
            r.x=s.centro.getBlockX();r.y=s.centro.getBlockY();r.z=s.centro.getBlockZ();
        }
        return p.construtor.projetar(r,PlantaAldeia.desenhar(s.raca,s.nivel,s.variacao,s.semente,s.ambiente,s.versao),s.raca,false);
    }
    private boolean desenhar(Player pl,Vista v,Sessao s) {
        Construtor.Projeto resolvido;
        try { resolvido=projetar(s); }
        catch(IllegalArgumentException ex){aviso(pl,ex.getMessage());return false;}
        List<PlantaAldeia.Bloco> planta=resolvido.blocos();
        if(planta.isEmpty()){aviso(pl,"Não há espaço livre para esse projeto neste terreno.");return false;}
        World w=s.centro.getWorld();
        Map<Location,BlockData> novos=new LinkedHashMap<>();
        Map<String,BlockData> estados=new HashMap<>();
        Set<Long> chunks=new HashSet<>();
        for(var b:planta) {
            Location l=s.centro.clone().add(b.x(),b.y(),b.z());
            if(l.getBlockY()<w.getMinHeight()||l.getBlockY()>=w.getMaxHeight()) {
                aviso(pl,"A base ultrapassa os limites de altura do mundo. Escolha outro lugar.");return false;
            }
            if(!w.isChunkLoaded(l.getBlockX()>>4,l.getBlockZ()>>4)) {
                aviso(pl,"O terreno ainda não está carregado. Aproxime-se e tente novamente.");return false;
            }
            chunks.add(((long)(l.getBlockX()>>4)<<32)|((l.getBlockZ()>>4)&0xffffffffL));
            novos.put(l,estados.computeIfAbsent(b.estado(),Bukkit::createBlockData));
        }
        if(s.semente!=null&&s.raca==Raca.TRITAO&&!TerrenoBase.submerso(w,s.centro.getBlockX(),s.centro.getBlockY(),s.centro.getBlockZ(),planta)) {
            aviso(pl,"A base dos Tritões deve ficar totalmente submersa. Escolha um fundo mais profundo.");return false;
        }
        s.projeto=List.copyOf(planta);
        if(!resolvido.preservados().isEmpty())aviso(pl,"Áreas preservadas e omitidas da obra/prévia: "+String.join(", ",new TreeSet<>(resolvido.preservados())));
        s.chunks.clear();s.chunks.addAll(chunks);
        v.fila.clear();
        for(Location l:v.pontos)v.fila.put(l,null);
        v.fila.putAll(novos);
        v.pontos.addAll(novos.keySet());
        return true;
    }
    public void comando(Player pl,String acao) {
        if(acao.equalsIgnoreCase("cancelar")){cancelar(pl,true);return;}
        Vista v=vistas.get(pl.getUniqueId());
        if(v==null||v.sessao==null){aviso(pl,"Use /reino fundar <nome> ou /reino construir para abrir a prévia.");return;}
        Sessao s=v.sessao;
        if(!valida(pl,s)){cancelar(pl,true);return;}
        switch(acao.toLowerCase(Locale.ROOT)) {
            case "proxima", "anterior" -> {
                if(!s.podeTrocar){aviso(pl,"Uma base já construída mantém sua variação nas ampliações.");return;}
                VariacaoBase anterior=s.variacao;
                s.variacao=s.variacao.seguinte(acao.equalsIgnoreCase("anterior")?-1:1);
                if(!desenhar(pl,v,s))s.variacao=anterior;
                controles(pl,s);
            }
            case "confirmar" -> confirmar(pl,v,s);
            default -> controles(pl,s);
        }
    }
    private boolean valida(Player pl,Sessao s) {
        if(System.nanoTime()-s.criada>120_000_000_000L||!perto(pl,s.centro))return false;
        for(long ch:s.chunks)if(!s.centro.getWorld().isChunkLoaded((int)(ch>>32),(int)ch))return false;
        Dados.Jogador j=p.armazem.jogadores.get(pl.getUniqueId());
        if(j==null||!j.escolheuOrigem())return false;
        if(s.reino==null)return j.reino==null&&j.raca==s.raca;
        Dados.Reino r=s.reino;
        return p.armazem.reinoDe(pl.getUniqueId())==r&&pl.getUniqueId().equals(r.dono)
            &&!r.aldeiaReal&&!p.construtor.emObra(r)&&r.nivel==s.nivel&&p.vida.racaDo(r)==s.raca
            &&Objects.equals(r.sementeBase,s.sementeOriginal)&&r.ambienteBase==s.ambienteOriginal&&r.versaoProjeto==s.versaoOriginal
            &&Objects.equals(r.mundo,s.centro.getWorld().getName())&&r.x==s.centro.getBlockX()
            &&r.y==s.centro.getBlockY()&&r.z==s.centro.getBlockZ()
            &&(s.podeTrocar?(!p.construtor.temProjeto(r)&&r.casasConstruidas<0):r.variacaoBase==s.variacao);
    }
    private void confirmar(Player pl,Vista v,Sessao s) {
        if(!v.fila.isEmpty()){aviso(pl,"Aguarde a prévia terminar de aparecer antes de confirmar.");return;}
        if(s.semente!=null&&s.raca==Raca.TRITAO&&!TerrenoBase.submerso(s.centro.getWorld(),s.centro.getBlockX(),s.centro.getBlockY(),s.centro.getBlockZ(),PlantaAldeia.desenhar(s.raca,s.nivel,s.variacao,s.semente,s.ambiente,s.versao))) {
            aviso(pl,"O terreno mudou: a base atlante não está totalmente submersa.");cancelar(pl,false);return;
        }
        try {
            if(!s.projeto.equals(projetar(s).blocos())) {
                aviso(pl,"O terreno mudou. Confira a prévia atualizada e confirme novamente.");
                if(!desenhar(pl,v,s))cancelar(pl,false);
                return;
            }
        }catch(IllegalArgumentException ex){aviso(pl,ex.getMessage());cancelar(pl,false);return;}
        Dados.Reino r=s.reino;
        if(r==null) {
            Location l=s.centro;
            // Rechecks land, membership and name NOW: previews reserve nothing.
            Reinos.R resultado=p.reinos.fundar(pl.getUniqueId(),pl.getName(),s.nome,l.getWorld().getName(),l.getBlockX(),l.getBlockY(),l.getBlockZ());
            if(!resultado.ok()){aviso(pl,resultado.msg());cancelar(pl,false);return;}
            r=p.armazem.reinoDe(pl.getUniqueId());
            aviso(pl,resultado.msg());
        }
        r.variacaoBase=s.variacao;
        r.sementeBase=s.semente;
        r.ambienteBase=s.ambiente;
        r.versaoProjeto=s.versao;
        p.armazem.salvar();
        cancelar(pl,false);
        p.construtor.construir(r,()->aviso(pl,"Obra finalizada. Áreas dos jogadores foram preservadas."));
        aviso(pl,"Base "+(s.semente==null?s.variacao.nome:PlantaRacial.cultura(s.raca,s.ambiente).nome())+" confirmada no local da prévia. Acompanhe com /reino obras.");
    }
    private void controles(Player pl,Sessao s) {
        if(s.semente==null)aviso(pl,"Prévia: "+s.variacao.nome+" — "+s.variacao.descricao);
        else aviso(pl,PlantaRacial.cultura(s.raca,s.ambiente).nome()+" — projeto "+(s.variacao.ordinal()+1)+". Distribuição e detalhes próprios desta aldeia.");
        aviso(pl,"Centro fixo: "+s.centro.getBlockX()+", "+s.centro.getBlockY()+", "+s.centro.getBlockZ()+". Só você vê; expira em 2 minutos.");
        aviso(pl,"A prévia inclui fundações e omite áreas protegidas. Mudanças no terreno exigem nova confirmação.");
        Component linha=Component.empty();
        if(s.podeTrocar)linha=linha.append(botao("[Anterior] ","anterior")).append(botao("[Próxima] ","proxima"));
        pl.sendMessage(linha.append(botao("[Confirmar construção] ","confirmar")).append(botao("[Cancelar]","cancelar")));
    }
    private Component botao(String texto,String acao) {
        return Component.text(texto,NamedTextColor.AQUA).clickEvent(ClickEvent.runCommand("/reino base "+acao));
    }
    private void aviso(Player pl,String texto){if(pl.isOnline())pl.sendMessage(Component.text(texto,NamedTextColor.GOLD));}
    public void cancelar(Player pl,boolean avisar) {
        Vista v=vistas.get(pl.getUniqueId());
        if(v==null||v.sessao==null)return;
        v.sessao=null;v.fila.clear();
        for(Location l:v.pontos)v.fila.put(l,null);
        if(avisar)aviso(pl,"Prévia encerrada. Nenhum bloco foi construído pela prévia.");
    }
    private void tique() {
        for(UUID id:new ArrayList<>(vistas.keySet())) {
            Player pl=Bukkit.getPlayer(id);
            Vista v=vistas.get(id);
            if(pl==null||!pl.isOnline()){vistas.remove(id);continue;}
            if(v.sessao!=null&&!valida(pl,v.sessao))cancelar(pl,true);
            boolean enviando=!v.fila.isEmpty();
            var it=v.fila.entrySet().iterator();
            for(int n=0;n<LOTE&&it.hasNext();n++) {
                var e=it.next();Location l=e.getKey();
                if(pl.getWorld().equals(l.getWorld())&&l.getWorld().isChunkLoaded(l.getBlockX()>>4,l.getBlockZ()>>4))
                    pl.sendBlockChange(l,e.getValue()==null?l.getBlock().getBlockData():e.getValue());
                it.remove();
            }
            if(v.fila.isEmpty()) {
                if(v.sessao==null)vistas.remove(id);
                else if(enviando)pl.sendActionBar(Component.text("Prévia pronta. Escolha outra variação ou confirme pelo chat.",NamedTextColor.GREEN));
            }
        }
    }
    public void fecharTodos() {
        // Plugin shutdown cannot leave restoration work to a future scheduled tick.
        for(var e:vistas.entrySet()) {
            Player pl=Bukkit.getPlayer(e.getKey());if(pl==null)continue;
            for(Location l:e.getValue().pontos)if(pl.getWorld().equals(l.getWorld())&&l.getWorld().isChunkLoaded(l.getBlockX()>>4,l.getBlockZ()>>4))
                pl.sendBlockChange(l,l.getBlock().getBlockData());
        }
        vistas.clear();
    }
    private boolean projetado(Player pl,Location l) {
        Vista v=vistas.get(pl.getUniqueId());return v!=null&&v.sessao!=null&&v.pontos.contains(l);
    }
    @EventHandler(ignoreCancelled=true) public void quebrar(BlockBreakEvent e) {
        if(projetado(e.getPlayer(),e.getBlock().getLocation())){e.setCancelled(true);aviso(e.getPlayer(),"Cancele a prévia antes de editar esse terreno.");}
    }
    @EventHandler(ignoreCancelled=true) public void colocar(BlockPlaceEvent e) {
        if(projetado(e.getPlayer(),e.getBlockPlaced().getLocation())){e.setCancelled(true);aviso(e.getPlayer(),"Cancele a prévia antes de editar esse terreno.");}
    }
    @EventHandler public void interagir(PlayerInteractEvent e) {
        if(e.getClickedBlock()!=null&&projetado(e.getPlayer(),e.getClickedBlock().getLocation())) {
            e.setUseInteractedBlock(Event.Result.DENY);
            e.setUseItemInHand(Event.Result.DENY);
        }
    }
    @EventHandler(ignoreCancelled=true) public void teleportar(PlayerTeleportEvent e){cancelar(e.getPlayer(),false);}
    @EventHandler public void morrer(PlayerDeathEvent e){cancelar(e.getEntity(),false);}
    @EventHandler public void sair(PlayerQuitEvent e){vistas.remove(e.getPlayer().getUniqueId());}
}
