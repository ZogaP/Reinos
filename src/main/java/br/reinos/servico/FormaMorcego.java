package br.reinos.servico;
import br.reinos.ReinosPlugin;
import br.reinos.modelo.Raca;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.persistence.PersistentDataType;

/** Passiva de exploração: voo noturno fora de combate com corpo visual de morcego. */
public final class FormaMorcego implements Listener {
    private record Estado(boolean voo,boolean voando,float velocidade,boolean invisivel,Bat corpo){}
    private final ReinosPlugin p;private final NamespacedKey chave;private final Map<UUID,Estado> ativos=new HashMap<>();
    public FormaMorcego(ReinosPlugin p){this.p=p;chave=new NamespacedKey(p,"morcego_estado");}
    public boolean ativa(Player pl){return ativos.containsKey(pl.getUniqueId());}
    public void encerrarSeAtivo(Player pl){if(ativa(pl))encerrar(pl);}
    private boolean permitido(Player pl){var j=p.armazem.jogadores.get(pl.getUniqueId());return j!=null&&j.raca==Raca.VAMPIRO&&p.aventura.jogando(pl)&&Racas.noite(pl)&&!p.aventura.emCombate(pl)&&!pl.isDead()&&!pl.isInsideVehicle();}
    public void alternar(Player pl){
        if(ativa(pl)){encerrar(pl);return;}if(!permitido(pl)){pl.sendMessage("Morcego: disponível à noite, fora de combate e do Salão, sem montaria.");return;}
        pl.getPersistentDataContainer().set(chave,PersistentDataType.STRING,pl.getAllowFlight()+";"+pl.isFlying()+";"+pl.getFlySpeed()+";"+pl.isInvisible());
        Bat bat=pl.getWorld().spawn(pl.getLocation().add(0,.8,0),Bat.class,b->{b.setAI(false);b.setGravity(false);b.setInvulnerable(true);b.setPersistent(false);b.setSilent(true);b.setAwake(true);b.getPersistentDataContainer().set(chave,PersistentDataType.STRING,"corpo");});
        ativos.put(pl.getUniqueId(),new Estado(pl.getAllowFlight(),pl.isFlying(),pl.getFlySpeed(),pl.isInvisible(),bat));
        pl.setInvisible(true);pl.setAllowFlight(true);pl.setFlySpeed(.035f);pl.setFlying(true);for(Player o:Bukkit.getOnlinePlayers())if(o!=pl)o.hidePlayer(p,pl);
        pl.sendMessage("Forma de morcego. Atacar, sofrer dano, amanhecer ou usar habilidade encerra a forma. /poder morcego para voltar.");
    }
    public void encerrar(Player pl){
        Estado e=ativos.remove(pl.getUniqueId());
        if(e!=null){e.corpo().remove();restaurar(pl,e.voo(),e.voando(),e.velocidade(),e.invisivel());}
        else {String texto=pl.getPersistentDataContainer().get(chave,PersistentDataType.STRING);if(texto!=null){String[] a=texto.split(";");if(a.length==4)try{restaurar(pl,Boolean.parseBoolean(a[0]),Boolean.parseBoolean(a[1]),Float.parseFloat(a[2]),Boolean.parseBoolean(a[3]));}catch(NumberFormatException ex){p.getLogger().warning("Estado antigo de voo inválido para "+pl.getName());}}}
        pl.getPersistentDataContainer().remove(chave);for(Player o:Bukkit.getOnlinePlayers())o.showPlayer(p,pl);
    }
    private void restaurar(Player pl,boolean voo,boolean voando,float velocidade,boolean invisivel){pl.setInvisible(invisivel);pl.setFlySpeed(Math.max(-1,Math.min(1,velocidade)));if(pl.getGameMode()!=GameMode.CREATIVE&&pl.getGameMode()!=GameMode.SPECTATOR){pl.setFlying(voando&&voo);pl.setAllowFlight(voo);}if(!pl.isOnGround())pl.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING,100,0));}
    public void tique(){for(var entry:new ArrayList<>(ativos.entrySet())){Player pl=Bukkit.getPlayer(entry.getKey());if(pl==null){entry.getValue().corpo().remove();ativos.remove(entry.getKey());continue;}if(!permitido(pl)||!entry.getValue().corpo().isValid()){encerrar(pl);continue;}entry.getValue().corpo().teleport(pl.getLocation().add(0,.8,0));}}
    public void limpar(){for(Player pl:Bukkit.getOnlinePlayers())encerrar(pl);for(Estado e:ativos.values())e.corpo().remove();ativos.clear();}
    @EventHandler(priority=EventPriority.LOWEST)public void entrou(PlayerJoinEvent e){encerrar(e.getPlayer());for(UUID id:ativos.keySet()){Player pl=Bukkit.getPlayer(id);if(pl!=null)e.getPlayer().hidePlayer(p,pl);}for(Entity en:e.getPlayer().getWorld().getEntities())if(en instanceof Bat&&en.getPersistentDataContainer().has(chave)&&!ativos.values().stream().anyMatch(s->s.corpo().getUniqueId().equals(en.getUniqueId())))en.remove();}
    @EventHandler public void saiu(PlayerQuitEvent e){encerrar(e.getPlayer());}
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)public void ataque(EntityDamageByEntityEvent e){if(e.getDamager() instanceof Player pl&&ativa(pl)){encerrar(pl);e.setCancelled(true);}}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)public void ferido(EntityDamageEvent e){if(e.getEntity() instanceof Player pl&&ativa(pl))encerrar(pl);}
    @EventHandler(ignoreCancelled=true)public void quebrar(BlockBreakEvent e){if(ativa(e.getPlayer()))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true)public void colocar(BlockPlaceEvent e){if(ativa(e.getPlayer()))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true)public void disparar(EntityShootBowEvent e){if(e.getEntity() instanceof Player pl&&ativa(pl)){e.setCancelled(true);encerrar(pl);}}
}
