package br.reinos.colonia;
import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.*;
import net.kyori.adventure.text.Component;

/** Entrada jogável para registrar e administrar edifícios existentes. */
public final class HutsJogo implements Listener {
 private final ReinosPlugin plugin;
 private final RegistroHuts registro;
 private final Map<UUID,Location> primeira=new HashMap<>();
 public HutsJogo(ReinosPlugin plugin){this.plugin=plugin;this.registro=ArquivoHuts.carregar(plugin.getDataFolder().toPath().resolve("huts.yml"));}
 public Hut posto(Dados.Reino r, org.bukkit.entity.Mob m, Hut.Tipo tipo){
  int indice=m.getPersistentDataContainer().getOrDefault(plugin.vida.kIndice,org.bukkit.persistence.PersistentDataType.INTEGER,-1);
  return registro.doReino(r.id).stream().filter(h->h.tipo()==tipo&&h.mundo().equals(m.getWorld().getName())&&h.trabalhadores().contains(indice)).findFirst().orElse(null);
 }
 public boolean areaDeOutraHut(Dados.Reino r,Block b){
  return registro.doReino(r.id).stream().anyMatch(h->h.tipo()!=Hut.Tipo.LENHADOR&&h.mundo().equals(b.getWorld().getName())&&h.area().contem(b.getX(),b.getY(),b.getZ()));
 }
 public Area areaLenhador(Dados.Reino r, org.bukkit.entity.Mob m){Hut h=posto(r,m,Hut.Tipo.LENHADOR);return h==null?null:h.area();}
 public boolean permiteTrabalho(Dados.Reino r, org.bukkit.entity.Mob m, Block alvo){
  Hut h=posto(r,m,Hut.Tipo.LENHADOR);
  if(h==null)return registro.doReino(r.id).stream().noneMatch(x->x.tipo()==Hut.Tipo.LENHADOR);
  return h.area().contem(alvo.getX(),alvo.getY(),alvo.getZ());
 }
 public Block destinoArmazem(Dados.Reino r){
  for(Hut h:registro.doReino(r.id))if(h.tipo()==Hut.Tipo.ARMAZEM){
   World w=Bukkit.getWorld(h.mundo());if(w==null)continue;
   for(String chave:h.inventarios()){
    String[] v=chave.split(":");if(v.length!=3)continue;
    try{int x=Integer.parseInt(v[0]),y=Integer.parseInt(v[1]),z=Integer.parseInt(v[2]);
     if(w.isChunkLoaded(x>>4,z>>4)){Block b=w.getBlockAt(x,y,z);if(b.getState() instanceof org.bukkit.block.Container)return b;}
    }catch(NumberFormatException ignored){}
   }
  }return plugin.estoqueBau.blocoBau(r);
 }
 public int depositarArmazens(Dados.Reino r, Material material, int quantidade){
  int falta=quantidade;Set<Inventory> vistos=Collections.newSetFromMap(new IdentityHashMap<>());
  for(Hut h:registro.doReino(r.id)){
   if(h.tipo()!=Hut.Tipo.ARMAZEM)continue;
   World mundo=Bukkit.getWorld(h.mundo());if(mundo==null)continue;
   for(String chave:h.inventarios()){
    String[] partes=chave.split(":");if(partes.length!=3)continue;
    try{
     int x=Integer.parseInt(partes[0]),y=Integer.parseInt(partes[1]),z=Integer.parseInt(partes[2]);
     if(!mundo.isChunkLoaded(x>>4,z>>4))continue;
     Block b=mundo.getBlockAt(x,y,z);
     if(!(b.getState() instanceof org.bukkit.block.Container container))continue;
     Inventory inventario=container.getInventory();if(!vistos.add(inventario))continue;
     falta=br.reinos.servico.EstoqueBau.adicionarAoInventario(inventario,material,falta);
     if(falta==0)return 0;
    }catch(NumberFormatException ignored){}
   }
  }return falta;
 }
 private void salvar(){try{ArquivoHuts.salvar(plugin.getDataFolder().toPath().resolve("huts.yml"),registro);}catch(Exception e){plugin.getLogger().severe("Falha ao salvar huts: "+e);}}
 private Dados.Reino reino(Player p){Dados.Jogador j=plugin.armazem.jogadores.get(p.getUniqueId());return j==null?null:plugin.armazem.reinos.get(j.reino);}
 private Hut achar(Block b){return registro.todas().stream().filter(h->h.mundo().equals(b.getWorld().getName())&&h.x()==b.getX()&&h.y()==b.getY()&&h.z()==b.getZ()).findFirst().orElse(null);}
 public void comando(Player p,String[] a){
  Dados.Reino r=reino(p);if(r==null){p.sendMessage("Entre em um reino primeiro.");return;}
  if(a.length<2){p.sendMessage("/reino hut marcar | registrar <tipo> | listar | atribuir <id> <indice> | remover <id> <indice> | bau <id> | melhorar <id>");return;}
  String op=a[1].toLowerCase(Locale.ROOT);
  if(op.equals("cronicas")){cronicas(p);return;}
  if(op.equals("listar")){for(Hut h:registro.doReino(r.id))p.sendMessage(h.id()+" "+h.tipo()+" nível "+h.nivel()+" trabalhadores "+h.trabalhadores());return;}
  if(!p.getUniqueId().equals(r.dono)){p.sendMessage("Apenas o soberano administra huts.");return;}
  if(op.equals("marcar")){primeira.put(p.getUniqueId(),p.getLocation().toBlockLocation());p.sendMessage("Primeiro canto marcado. Vá ao canto oposto e use /reino hut registrar <tipo> olhando para o bloco identificador.");return;}
  if(op.equals("registrar")&&a.length>=3){try{
   Location inicio=primeira.get(p.getUniqueId());Block bloco=p.getTargetBlockExact(6);if(inicio==null||bloco==null||bloco.getType()!=Material.LECTERN||!inicio.getWorld().equals(bloco.getWorld()))throw new IllegalArgumentException("Marque um canto e olhe para o identificador.");
   Hut.Tipo tipo=Hut.Tipo.valueOf(a[2].toUpperCase(Locale.ROOT));Location fim=p.getLocation().toBlockLocation();Area area=Area.entre(inicio.getBlockX(),inicio.getBlockY(),inicio.getBlockZ(),fim.getBlockX(),fim.getBlockY(),fim.getBlockZ());
   if(!area.tamanhoValido(64,32)||!area.contem(bloco.getX(),bloco.getY(),bloco.getZ())||plugin.reinos.reinoEm(bloco.getWorld().getName(),bloco.getX(),bloco.getZ())!=r)throw new IllegalArgumentException("Área fora do reino, acima de 64x32x64 ou identificador fora da área.");
   String id="hut-"+UUID.randomUUID().toString().substring(0,8);registro.registrar(new Hut(id,r.id,bloco.getWorld().getName(),tipo,bloco.getX(),bloco.getY(),bloco.getZ(),1,area,List.of(),List.of()));salvar();primeira.remove(p.getUniqueId());p.sendMessage("Hut "+id+" registrada. Clique no bloco identificador.");
  }catch(Exception e){p.sendMessage("Registro recusado: "+e.getMessage());}return;}
  if(a.length<3){p.sendMessage("Informe o ID da hut.");return;}Hut h=registro.obter(a[2]).orElse(null);if(h==null||!h.reinoId().equals(r.id)){p.sendMessage("Hut não encontrada.");return;}
  try{
   List<Integer> trabalhadores=new ArrayList<>(h.trabalhadores());List<String> inventarios=new ArrayList<>(h.inventarios());int nivel=h.nivel();
   if(op.equals("atribuir")||op.equals("remover")){int indice=Integer.parseInt(a[3]);if(indice<0||indice>=r.cidadaos())throw new IllegalArgumentException("Cidadão indisponível");if(op.equals("atribuir")&&!trabalhadores.contains(indice))trabalhadores.add(indice);if(op.equals("remover"))trabalhadores.remove(Integer.valueOf(indice));}
   else if(op.equals("bau")){Block b=p.getTargetBlockExact(6);if(b==null||!(b.getState() instanceof org.bukkit.block.Container)||!h.mundo().equals(b.getWorld().getName()))throw new IllegalArgumentException("Olhe para um baú no mesmo mundo");String chave=b.getX()+":"+b.getY()+":"+b.getZ();if(!inventarios.contains(chave))inventarios.add(chave);}
   else if(op.equals("melhorar")){if(nivel==5||r.nivel<nivel+1)throw new IllegalArgumentException("Nível do reino insuficiente");int custo=16*nivel;if(r.estoque.getOrDefault("madeira",0)<custo)throw new IllegalArgumentException("Faltam "+custo+" madeiras no estoque");r.estoque.merge("madeira",-custo,Integer::sum);nivel++;plugin.armazem.salvar();}
   else {p.sendMessage("Operação desconhecida.");return;}
   registro.registrar(new Hut(h.id(),h.reinoId(),h.mundo(),h.tipo(),h.x(),h.y(),h.z(),nivel,h.area(),trabalhadores,inventarios));salvar();p.sendMessage("Hut atualizada.");
  }catch(Exception e){p.sendMessage("Operação recusada: "+e.getMessage());}
 }
 @EventHandler public void interagir(PlayerInteractEvent e){if(e.getAction()!=Action.RIGHT_CLICK_BLOCK||e.getClickedBlock()==null)return;Hut h=achar(e.getClickedBlock());if(h==null)return;Dados.Reino r=reino(e.getPlayer());if(r==null||!r.id.equals(h.reinoId()))return;e.setCancelled(true);Inventory inv=Bukkit.createInventory(null,27,Component.text("Hut "+h.id()));inv.setItem(10,item(Material.NAME_TAG,"Nível "+h.nivel()+" / 5"));inv.setItem(12,item(Material.VILLAGER_SPAWN_EGG,"Trabalhadores: "+h.trabalhadores()));inv.setItem(14,item(Material.CHEST,"Inventários: "+h.inventarios().size()));inv.setItem(16,item(Material.OAK_LOG,"Produção: consulte /reino estoque"));e.getPlayer().openInventory(inv);}
  @EventHandler public void bloquearClique(InventoryClickEvent e){if(e.getView().title().toString().contains("Hut hut-"))e.setCancelled(true);}
 @EventHandler public void bloquearArrasto(InventoryDragEvent e){if(e.getView().title().toString().contains("Hut hut-"))e.setCancelled(true);}
 private void cronicas(Player p){
  ItemStack livro=new ItemStack(Material.WRITTEN_BOOK);
  livro.editMeta(org.bukkit.inventory.meta.BookMeta.class,meta->{
   meta.title(Component.text("Cr?nicas do Reino"));meta.author(Component.text("REINOS"));
   meta.addPages(Component.text("Renaissance R0.3\n\nAs huts registram constru??es reais e trabalhadores. O lenhador segue at? ?rvores seguras, replanta e entrega madeira ao armaz?m. Consulte /reino hut listar."));
  });
  p.openBook(livro);
 }
 private ItemStack item(Material m,String nome){ItemStack item=new ItemStack(m);item.editMeta(meta->meta.displayName(Component.text(nome)));return item;}
}
