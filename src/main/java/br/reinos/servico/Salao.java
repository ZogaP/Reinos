package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Raca;
import br.reinos.modelo.PerfilRacial;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.persistence.PersistentDataType;

/** A protected, separate onboarding world; existing survival terrain is never changed. */
public final class Salao implements Listener {
    public static final String MUNDO="reinos_origens";
    private final ReinosPlugin p;
    private final NamespacedKey retorno, figura;
    private final List<UUID> estatuas=new ArrayList<>();
    private World mundo;
    public Salao(ReinosPlugin p) {this.p=p;retorno=new NamespacedKey(p,"retorno_salao");figura=new NamespacedKey(p,"figura_origem");}
    public void iniciar() {
        if(!p.getConfig().getBoolean("origem.salao-fisico",true))return;
        mundo=Bukkit.getWorld(MUNDO);
        if(mundo==null)mundo=new WorldCreator(MUNDO).generateStructures(false).generator(new ChunkGenerator(){
            @Override public boolean shouldGenerateNoise(){return false;}
            @Override public boolean shouldGenerateSurface(){return false;}
            @Override public boolean shouldGenerateCaves(){return false;}
            @Override public boolean shouldGenerateDecorations(){return false;}
            @Override public boolean shouldGenerateMobs(){return false;}
            @Override public boolean shouldGenerateStructures(){return false;}
        }).createWorld();
        if(mundo==null){p.getLogger().warning("Salão das Origens indisponível; usando menus no mundo atual.");return;}
        mundo.setSpawnFlags(false,false);mundo.setTime(6000);mundo.setStorm(false);
        NamespacedKey pronto=new NamespacedKey(p,"salao_versao");
        if(!mundo.getPersistentDataContainer().has(pronto,PersistentDataType.INTEGER)){
            for(int x=-17;x<=17;x++)for(int z=-17;z<=17;z++){
                bloco(x,79,z,"stone_bricks");bloco(x,80,z,Math.abs(x)==17||Math.abs(z)==17?"polished_blackstone_bricks":"polished_andesite");
                for(int y=81;y<=89;y++)if(Math.abs(x)==17||Math.abs(z)==17)bloco(x,y,z,y>=87?"glass":"stone_bricks");
                bloco(x,90,z,"dark_oak_planks");
            }
            for(int x:new int[]{-16,16})for(int z:new int[]{-16,0,16})for(int y=81;y<=90;y++)bloco(x,y,z,"stripped_dark_oak_log");
            for(int z=-15;z<=13;z++)for(int x=-1;x<=1;x++)bloco(x,81,z,"blue_carpet");
            for(int x:new int[]{-8,0,8})for(int z:new int[]{-8,0,8}){bloco(x,89,z,"dark_oak_planks");bloco(x,88,z,"lantern[hanging=true]");}
            for(int i=0;i<Raca.values().length;i++){int[] c=pedestal(i);bloco(c[0],81,c[1],"chiseled_stone_bricks");}
            mundo.getPersistentDataContainer().set(pronto,PersistentDataType.INTEGER,1);
        }
        mundo.setSpawnLocation(0,81,12,180);
        for(Entity e:mundo.getEntities())if(e.getPersistentDataContainer().has(figura,PersistentDataType.STRING))e.remove();
        for(int i=0;i<Raca.values().length;i++){
            Raca r=Raca.values()[i];int[] c=pedestal(i);bloco(c[0],81,c[1],"chiseled_stone_bricks");
            var m=mundo.spawn(new Location(mundo,c[0]+.5,82,c[1]+.5,c[0]<0?-90:c[0]>0?90:0,0),Mannequin.class,mm->{
                mm.setPersistent(false);mm.setInvulnerable(true);mm.setImmovable(true);mm.setGravity(false);mm.setCollidable(false);
                mm.setProfile(Corpos.perfil(Corpos.skinCidadao(r,false,0),false));p.vida.escalar(mm,r.escala);
                mm.customName(Component.text(PerfilRacial.de(r.name()).nome,NamedTextColor.GOLD));mm.setCustomNameVisible(true);mm.setDescription(Component.text(PerfilRacial.de(r.name()).estilo+" · clique para conhecer",NamedTextColor.GRAY));
                mm.getPersistentDataContainer().set(figura,PersistentDataType.STRING,r.name());
                if(r.acessorio!=null)mm.getEquipment().setHelmet(p.racas.itemAcessorio(r.acessorio));
            });estatuas.add(m.getUniqueId());
        }
        p.getLogger().info("Salão das Origens pronto: "+Raca.values().length+" pedestais, mundo separado.");
    }
    private int[] pedestal(int i){return i<6?new int[]{-12,-12+i*4}:i<12?new int[]{12,-12+(i-6)*4}:new int[]{(i-13)*5,-12};}
    private void bloco(int x,int y,int z,String bd){mundo.getBlockAt(x,y,z).setBlockData(Bukkit.createBlockData(bd),false);}
    public boolean dentro(Player pl){return pl.getWorld().getName().equals(MUNDO);}
    public void entrar(Player pl){
        if(mundo==null)return;
        if(!dentro(pl)){
            Location l=pl.getLocation();pl.getPersistentDataContainer().set(retorno,PersistentDataType.STRING,l.getWorld().getUID()+";"+l.getX()+";"+l.getY()+";"+l.getZ()+";"+l.getYaw()+";"+l.getPitch());
        }
        pl.teleport(mundo.getSpawnLocation());pl.sendMessage(Component.text("Salão das Origens · clique numa raça ou use /origem. Para voltar: /origem sair",NamedTextColor.GOLD));
    }
    public void sair(Player pl){
        if(!dentro(pl))return;
        Location destino=null;String valor=pl.getPersistentDataContainer().get(retorno,PersistentDataType.STRING);
        if(valor!=null)try{String[] s=valor.split(";");World w=Bukkit.getWorld(UUID.fromString(s[0]));if(w!=null)destino=new Location(w,Double.parseDouble(s[1]),Double.parseDouble(s[2]),Double.parseDouble(s[3]),Float.parseFloat(s[4]),Float.parseFloat(s[5]));}catch(RuntimeException ignored){}
        if(destino==null)destino=Bukkit.getWorlds().stream().filter(w->!w.getName().equals(MUNDO)).findFirst().map(World::getSpawnLocation).orElse(null);
        if(destino!=null&&pl.teleport(destino))pl.getPersistentDataContainer().remove(retorno);
    }
    public void fechar(){for(UUID id:estatuas){Entity e=Bukkit.getEntity(id);if(e!=null)e.remove();}estatuas.clear();}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)public void quebrar(BlockBreakEvent e){if(dentro(e.getPlayer()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)public void colocar(BlockPlaceEvent e){if(dentro(e.getPlayer()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)public void dano(EntityDamageEvent e){if(e.getEntity().getWorld().getName().equals(MUNDO))e.setCancelled(true);}
    @EventHandler public void andar(PlayerMoveEvent e){if(dentro(e.getPlayer())&&e.getTo()!=null&&e.getTo().getY()<77)e.getPlayer().teleport(mundo.getSpawnLocation());}
    @EventHandler public void clicar(PlayerInteractEntityEvent e){
        String id=e.getRightClicked().getPersistentDataContainer().get(figura,PersistentDataType.STRING);if(id==null)return;e.setCancelled(true);
        Player pl=e.getPlayer();var j=p.armazem.jogador(pl.getUniqueId(),pl.getName());
        if(j.escolheuOrigem()&&!pl.hasPermission("reinos.admin")){pl.sendMessage("Sua raça já foi escolhida. Use /origem classe ou /origem sair.");return;}
        Raca r=Raca.valueOf(id);if(!p.getConfig().getIntegerList("origem.fases-liberadas").contains(r.fase)){pl.sendMessage("Essa raça ainda não está liberada.");return;}
        p.menus.abrirResumoRaca(pl,r);
    }
}
