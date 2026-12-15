package br.reinos.servico;
import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
public final class Construtor implements org.bukkit.event.Listener {
    private final ReinosPlugin p;
    private final java.io.File arquivo;
    private final org.bukkit.configuration.file.YamlConfiguration registro;
    private final Set<String> emObra = new HashSet<>();
    private final Set<UUID> operarios = new HashSet<>();
    private final Set<String> alterados = new HashSet<>();
    private final Map<String,Integer> progresso = new HashMap<>();

    public Construtor(ReinosPlugin p) {
        this.p=p; arquivo=new java.io.File(p.getDataFolder(),"obras.yml");
        registro=org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(arquivo);
        alterados.addAll(registro.getStringList("blocos-dos-jogadores"));
        Bukkit.getPluginManager().registerEvents(this,p);
        Bukkit.getScheduler().runTaskTimer(p,this::salvar,1200L,1200L);
    }
    public static int casasPara(int nivel) { return Math.min(8,2+Math.max(1,nivel)); }
    static int[] posCasa(int i) { return PlantaAldeia.casa(i); }
    public static int[] posPedreira() { return new int[]{-20,17}; }
    public static int[] posFazenda() { return new int[]{8,18}; }
    public boolean emObra(Dados.Reino r) { return emObra.contains(r.id); }
    public boolean ocupadoEmObra(UUID id) { return operarios.contains(id); }
    /** Usado pelas obras dos trabalhadores (Evolucao): a rotina e o trabalho deixam o morador em paz enquanto ajuda. */
    public void reservar(UUID id) { operarios.add(id); }
    public void liberar(UUID id) { operarios.remove(id); }
    public String estado(Dados.Reino r) { return emObra(r)?progresso.getOrDefault(r.id,0)+"%":"sem obra"; }
    private String base(Dados.Reino r) { return "reinos."+r.id+"."; }
    private String identidade(Dados.Reino r) { return r.mundo+":"+r.x+","+r.y+","+r.z+":"+r.fundadoEm; }
    public boolean temProjeto(Dados.Reino r) { return registro.contains(base(r)+"nivel") && identidade(r).equals(registro.getString(base(r)+"identidade")); }
    public boolean precisaConstruir(Dados.Reino r) {
        if(r.aldeiaReal||emObra(r))return false;
        int concluido=temProjeto(r)?registro.getInt(base(r)+"nivel",0):0;
        // Existing 0.4.0 settlements are not demolished automatically on installation.
        return concluido>0 ? r.nivel>concluido : r.casasConstruidas<0;
    }
    private String chave(Block b) { return b.getWorld().getUID()+":"+b.getX()+","+b.getY()+","+b.getZ(); }
    @org.bukkit.event.EventHandler(priority=org.bukkit.event.EventPriority.MONITOR,ignoreCancelled=true)
    public void colocado(org.bukkit.event.block.BlockPlaceEvent e) { alterados.add(chave(e.getBlockPlaced())); }
    @org.bukkit.event.EventHandler(priority=org.bukkit.event.EventPriority.MONITOR,ignoreCancelled=true)
    public void quebrado(org.bukkit.event.block.BlockBreakEvent e) { alterados.add(chave(e.getBlock())); }
    public void salvar() {
        registro.set("blocos-dos-jogadores",new ArrayList<>(alterados));
        try { br.reinos.dados.ArquivoAtomico.salvar(registro,arquivo); } catch(java.io.IOException e) { p.getLogger().log(Level.SEVERE,"Falha ao salvar obras",e); }
    }
    public void reconstruir(Dados.Reino r,Runnable fim) { planejar(r,fim,true); }
    public void construir(Dados.Reino r,Runnable fim) { planejar(r,fim,false); }
    private static final String[] FEITO_PELO_HOMEM={"PLANKS","BRICK","GLASS","DOOR","BED","TORCH","LANTERN","FENCE","WOOL","CARPET","SLAB","STAIRS","_WALL","CHEST","BARREL","CRAFTING","FURNACE","SMOKER","SIGN","CONCRETE","RAIL","LADDER","POLISHED","SMOOTH","CHISELED","CUT_","BOOKSHELF","HAY_BLOCK","DIRT_PATH","FARMLAND","COBBLESTONE","STRIPPED","BANNER","BELL","ANVIL","LECTERN","COMPOSTER","CAULDRON","PRESSURE_PLATE","BUTTON","LEVER","TRAPDOOR","CAMPFIRE","SHULKER","HOPPER","SPAWNER","TABLE","LOOM","STONECUTTER","GRINDSTONE","JUKEBOX","NOTE_BLOCK","CANDLE","POT","SCAFFOLDING","IRON_BARS","CHAIN","BEACON","_BLOCK_OF","OBSIDIAN"};
    /** Natural terrain (any vegetation, ores, mud, ice, clay...) may be replaced; anything built by hands is preserved. */
    static boolean natural(Material m) {
        if(m.isAir())return true;
        String n=m.name();
        if(n.endsWith("_LOG")||n.endsWith("_WOOD")&&!n.startsWith("STRIPPED"))return true;
        if(n.equals("MOSSY_COBBLESTONE"))return true;
        if(m==Material.CRYING_OBSIDIAN)return false;
        for(String f:FEITO_PELO_HOMEM)if(n.contains(f))return false;
        if(m==Material.GOLD_BLOCK||m==Material.IRON_BLOCK||m==Material.DIAMOND_BLOCK||m==Material.EMERALD_BLOCK||m==Material.NETHERITE_BLOCK)return false;
        return true;
    }
    private void planejar(Dados.Reino r,Runnable fim,boolean reformaManual) {
        World w=r.mundo==null?null:Bukkit.getWorld(r.mundo);
        if(w==null||r.aldeiaReal||!emObra.add(r.id))return;
        List<CompletableFuture<org.bukkit.Chunk>> carregados=new ArrayList<>();
        for(int x=(r.x-36)>>4;x<=(r.x+36)>>4;x++)for(int z=(r.z-36)>>4;z<=(r.z+36)>>4;z++)carregados.add(w.getChunkAtAsync(x,z,true));
        CompletableFuture.allOf(carregados.toArray(new CompletableFuture[0])).thenRun(()->Bukkit.getScheduler().runTask(p,()->{
            List<org.bukkit.Chunk> tickets=new ArrayList<>();
            try {
                for(var futuro:carregados){var ch=futuro.join();if(!ch.getPluginChunkTickets().contains(p)){ch.addPluginChunkTicket(p);tickets.add(ch);}}
                int nivelAlvo=r.nivel;
                List<PlantaAldeia.Bloco> planta=new ArrayList<>(PlantaAldeia.desenhar(p.vida.racaDo(r),nivelAlvo));
                planta.removeIf(op -> r.y+op.y()<w.getMinHeight() || r.y+op.y()>=w.getMaxHeight());
                Map<String,BlockData> dados=new HashMap<>();
                for(var op:planta) dados.computeIfAbsent(op.estado(),Bukkit::createBlockData);
                String prefixo=base(r);
                if (!identidade(r).equals(registro.getString(prefixo+"identidade"))) registro.set("reinos."+r.id,null);
                registro.set(prefixo+"identidade",identidade(r));
                org.bukkit.configuration.ConfigurationSection antigos=registro.getConfigurationSection(prefixo+"blocos");
                Map<String,String> anteriores=new HashMap<>();
                if(antigos!=null)for(String k:antigos.getKeys(false))anteriores.put(k,antigos.getString(k));
                Set<String> impedidos=new HashSet<>();Map<String,String> motivos=new TreeMap<>();
                Map<String,PlantaAldeia.Bloco> alvos=new java.util.LinkedHashMap<>();
                for(var op:planta) alvos.put(op.pos(),op);
                // Remove only our previous state: edited and occupied blocks are preserved.
                List<PlantaAldeia.Bloco> fila=new ArrayList<>();
                for(var e:anteriores.entrySet())if(!alvos.containsKey(e.getKey())){
                    String[] xyz=e.getKey().split(",");int x=Integer.parseInt(xyz[0]),y=Integer.parseInt(xyz[1]),z=Integer.parseInt(xyz[2]);
                    Block b=w.getBlockAt(r.x+x,r.y+y,r.z+z);
                    if(!alterados.contains(chave(b))&&b.getBlockData().getAsString().equals(e.getValue())&&!(b.getState() instanceof org.bukkit.block.Container))fila.add(new PlantaAldeia.Bloco(x,y,z,"air",registro.getString(prefixo+"grupos."+e.getKey(),"limpeza")));
                }
                for(var op:planta){
                    Block b=w.getBlockAt(r.x+op.x(),r.y+op.y(),r.z+op.z());
                    if(alterados.contains(chave(b))||p.trabalho.colocadoPorJogador(b)){impedidos.add(op.grupo());motivos.putIfAbsent(op.grupo(),"bloco de jogador "+b.getType().name().toLowerCase()+" em "+b.getX()+","+b.getY()+","+b.getZ());}
                    if(b.getState() instanceof org.bukkit.block.Container c&&!c.getInventory().isEmpty()){impedidos.add(op.grupo());motivos.putIfAbsent(op.grupo(),"baú com itens em "+b.getX()+","+b.getY()+","+b.getZ());}
                    String antes=anteriores.get(op.pos());
                    if(antes!=null&&!b.getBlockData().getAsString().equals(antes)&&!b.getBlockData().equals(dados.get(op.estado()))){impedidos.add(op.grupo());motivos.putIfAbsent(op.grupo(),"bloco mudado desde a última obra: "+b.getType().name().toLowerCase()+" em "+b.getX()+","+b.getY()+","+b.getZ());}
                    if(antes==null&&!reformaManual&&!natural(b.getType())&&!b.getBlockData().equals(dados.get(op.estado()))){impedidos.add(op.grupo());motivos.putIfAbsent(op.grupo(),"construção existente: "+b.getType().name().toLowerCase()+" em "+b.getX()+","+b.getY()+","+b.getZ());}
                }
                // Foundations go down to natural ground; reject slopes too steep instead of floating buildings.
                for(var op:planta)if(op.y()==0&&!op.estado().equals("air")){
                    int x=r.x+op.x(),z=r.z+op.z();
                    int y=w.getHighestBlockYAt(x,z,HeightMap.MOTION_BLOCKING_NO_LEAVES);
                    if(y<r.y-12){impedidos.add(op.grupo());motivos.putIfAbsent(op.grupo(),"terreno 12+ blocos abaixo em "+x+","+z);}
                    for(int yy=Math.max(y,r.y-12);yy<r.y;yy++){
                        Block b=w.getBlockAt(x,yy,z);
                        if(alterados.contains(chave(b))||b.getState() instanceof org.bukkit.block.Container){impedidos.add(op.grupo());motivos.putIfAbsent(op.grupo(),"fundação sobre bloco de jogador/baú em "+x+","+yy+","+z);}
                        if(b.getType().isAir()||b.getType()==Material.WATER)fila.add(new PlantaAldeia.Bloco(op.x(),yy-r.y,op.z(),paleta(p.vida.racaDo(r)).base(),op.grupo()));
                    }
                }
                fila.addAll(planta);
                fila.removeIf(op->impedidos.contains(op.grupo()));
                if(!impedidos.isEmpty())p.getLogger().warning("Obra de "+r.nome+": áreas puladas "+motivos);
                aplicar(w,r,nivelAlvo,fila,dados,tickets,impedidos.isEmpty(),fim);
            } catch(Exception ex){for(var ch:tickets)ch.removePluginChunkTicket(p);emObra.remove(r.id);p.getLogger().log(Level.SEVERE,"Plano inválido; nenhuma obra iniciada em "+r.nome,ex);}
        })).exceptionally(ex->{Bukkit.getScheduler().runTask(p,()->emObra.remove(r.id));p.getLogger().log(Level.SEVERE,"Falha ao carregar terreno de "+r.nome,ex);return null;});
    }
    private void aplicar(World w,Dados.Reino r,int nivelAlvo,List<PlantaAldeia.Bloco> fila,Map<String,BlockData> dados,List<org.bukkit.Chunk> tickets,boolean completo,Runnable fim) {
        int[] indice={0};int[] alteracoes={0};
        long periodo=Math.max(1,p.getConfig().getLong("construcoes.intervalo-ticks",4));
        int limite=Math.max(1,Math.min(2000,p.getConfig().getInt("construcoes.blocos-por-etapa",12)));
        String prefixo=base(r);
        List<UUID> equipe=new ArrayList<>();
        if(p.getConfig().getBoolean("construcoes.moradores-constroem",true))for(var e:p.vida.entidades(r,"cidadao"))if(e instanceof org.bukkit.entity.Mob&&equipe.size()<2){equipe.add(e.getUniqueId());operarios.add(e.getUniqueId());}
        for(UUID id:r.membros){var pl=Bukkit.getPlayer(id);if(pl!=null)pl.sendMessage(net.kyori.adventure.text.Component.text("Obras em "+r.nome+": melhorias de "+br.reinos.regras.Regras.nomeNivel(nivelAlvo)+" iniciadas. Os benefícios do nível já estão ativos."));}
        Bukkit.getScheduler().runTaskTimer(p,tarefa->{
            try {
                int visitados=0,mudados=0;
                while(indice[0]<fila.size()&&visitados++<2000&&mudados<limite){
                    var op=fila.get(indice[0]++);Block b=w.getBlockAt(r.x+op.x(),r.y+op.y(),r.z+op.z());
                    if(alterados.contains(chave(b)) || b.getType()==Material.BEDROCK)continue;
                    BlockData bd=dados.computeIfAbsent(op.estado(),Bukkit::createBlockData);
                    if(b.getState() instanceof org.bukkit.block.Container c&&!c.getInventory().isEmpty())continue;
                    if(!b.getBlockData().equals(bd)){b.setBlockData(bd,false);mudados++;alteracoes[0]++;}
                    registro.set(prefixo+"blocos."+op.pos(),bd.getAsString());
                    registro.set(prefixo+"grupos."+op.pos(),op.grupo());
                    if(op.estado().equals("air")){registro.set(prefixo+"blocos."+op.pos(),null);registro.set(prefixo+"grupos."+op.pos(),null);}
                }
                if(mudados>0)desenterrar(w,r);
                progresso.put(r.id,fila.isEmpty()?100:indice[0]*100/fila.size());
                if(indice[0]<fila.size()&&indice[0]>0&&p.getServer().getCurrentTick()%20<periodo){
                    var op=fila.get(indice[0]-1);var alvo=new org.bukkit.Location(w,r.x+op.x()+0.5,r.y+1,r.z+op.z()+0.5);
                    for(UUID id:equipe)if(Bukkit.getEntity(id) instanceof org.bukkit.entity.Mob mob){
                        mob.getPathfinder().moveTo(alvo,0.65);mob.getEquipment().setItemInMainHand(new org.bukkit.inventory.ItemStack(Material.IRON_AXE));
                        if(mob.getLocation().distanceSquared(alvo)<100){mob.swingMainHand();p.corpos.balancar(mob);}
                    }
                }
                if(indice[0]>=fila.size()){
                    tarefa.cancel();emObra.remove(r.id);progresso.remove(r.id);equipe.forEach(operarios::remove);tickets.forEach(ch->ch.removePluginChunkTicket(p));
                    registro.set(prefixo+"nivel",nivelAlvo);registro.set(prefixo+"completo",completo);registro.set(prefixo+"mundo",r.mundo);
                    r.casasConstruidas=casasPara(nivelAlvo);
                    if(nivelAlvo>=3&&r.pedreira==null){r.pedreira=(r.x-22)+","+r.y+","+(r.z+15);r.pedreiraFundo=Math.max(w.getMinHeight()+1,r.y-4);}
                    salvar();p.armazem.salvar();p.getLogger().info("Obra de "+r.nome+" concluída: "+alteracoes[0]+" blocos alterados; nível "+nivelAlvo+(completo?"":"; com áreas preservadas"));
                    if(fim!=null)fim.run();
                }
            }catch(Exception ex){tarefa.cancel();emObra.remove(r.id);equipe.forEach(operarios::remove);tickets.forEach(ch->ch.removePluginChunkTicket(p));salvar();p.getLogger().log(Level.SEVERE,"Obra pausada; será replanejada no reinício: "+r.nome,ex);}
        },1L,periodo);
    }
    /** Ninguém fica preso dentro da obra: quem ficou com pés ou cabeça num bloco sólido sobe para a superfície. */
    private void desenterrar(World w,Dados.Reino r){
        org.bukkit.Location c=new org.bukkit.Location(w,r.x+.5,r.y,r.z+.5);
        for(org.bukkit.entity.Entity e:w.getNearbyEntities(c,48,48,48)){
            if(!(e instanceof org.bukkit.entity.Player)&&p.vida.papel(e)==null)continue;
            if(!(e instanceof org.bukkit.entity.LivingEntity le))continue;
            Block pes=le.getLocation().getBlock(),cabeca=le.getEyeLocation().getBlock();
            if(pes.isPassable()&&cabeca.isPassable())continue;
            int x=pes.getX(),z=pes.getZ();
            int y=w.getHighestBlockYAt(x,z,HeightMap.MOTION_BLOCKING_NO_LEAVES)+1;
            org.bukkit.Location alvo=new org.bukkit.Location(w,x+.5,y,z+.5,le.getLocation().getYaw(),le.getLocation().getPitch());
            le.teleport(alvo);
            if(e instanceof org.bukkit.entity.Player pl)pl.sendActionBar(net.kyori.adventure.text.Component.text("Cuidado: obra em andamento em "+r.nome+"!"));
        }
    }
    record Paleta(String parede,String tronco,String base,String telhado,String laje,String piso,String vidro,String porta,String luz) {}
    static Paleta paleta(Raca r) {
        return switch (r == null ? Raca.HUMANO : r) {
            case Raca.ANAO -> new Paleta("stone_bricks", "spruce_log", "polished_andesite", "deepslate_tile_stairs", "deepslate_tile_slab", "spruce_planks", "glass_pane", "spruce_door", "lantern");
            case Raca.ELFO, Raca.FADA -> new Paleta("birch_planks", "stripped_birch_log", "mossy_cobblestone", "birch_stairs", "birch_slab", "moss_block", "glass_pane", "birch_door", "lantern");
            case Raca.ORC, Raca.MEIO_GIGANTE -> new Paleta("dark_oak_planks", "stripped_dark_oak_log", "blackstone", "dark_oak_stairs", "dark_oak_slab", "coarse_dirt", "iron_bars", "dark_oak_door", "lantern");
            case Raca.DRACONIANO -> new Paleta("red_sandstone", "cut_red_sandstone", "smooth_red_sandstone", "nether_brick_stairs", "nether_brick_slab", "smooth_red_sandstone", "red_stained_glass_pane", "crimson_door", "lantern");
            case Raca.GOBLIN -> new Paleta("mangrove_planks", "mangrove_log", "packed_mud", "mangrove_stairs", "mangrove_slab", "mud_bricks", "glass_pane", "mangrove_door", "lantern");
            case Raca.ELFO_SOMBRIO -> new Paleta("deepslate_bricks", "polished_blackstone", "cobbled_deepslate", "polished_blackstone_brick_stairs", "polished_blackstone_brick_slab", "polished_deepslate", "purple_stained_glass_pane", "warped_door", "soul_lantern");
            case Raca.MORTO_VIVO -> new Paleta("polished_blackstone_bricks", "basalt", "blackstone", "blackstone_stairs", "blackstone_slab", "gray_wool", "glass_pane", "dark_oak_door", "soul_lantern");
            case Raca.TRITAO -> new Paleta("prismarine_bricks", "dark_prismarine", "prismarine", "dark_prismarine_stairs", "dark_prismarine_slab", "prismarine_bricks", "light_blue_stained_glass_pane", "warped_door", "sea_lantern");
            default -> new Paleta("oak_planks", "oak_log", "cobblestone", "dark_oak_stairs", "dark_oak_slab", "spruce_planks", "glass_pane", "oak_door", "lantern");
        };
    }


}
