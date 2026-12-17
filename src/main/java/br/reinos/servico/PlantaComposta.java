package br.reinos.servico;

import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.*;

/** Architecture v3. Frozen separately from v2 so saved settlements keep their geometry. */
public final class PlantaComposta {
    private record Estilo(String parede,String viga,String base,String escada,String laje,String telha,String janela,String porta,String folha,String bandeira) { }
    private record Entrada(int x,int y,int z) { }
    private final Raca raca;
    private final int nivel;
    private final long seed;
    private final Estilo e;
    private final Map<String,PlantaAldeia.Bloco> blocos=new LinkedHashMap<>();
    private final Set<String> lotes=new HashSet<>();
    private final List<Entrada> entradas=new ArrayList<>();
    private String grupo="praca";
    private int giro, centroX, centroZ;
    private List<int[]> direcoes;
    private int[] girar(int x,int z) {
        int dx=x-centroX,dz=z-centroZ;
        return switch(giro) { case 1 -> new int[]{centroX-dz,centroZ+dx};
            case 2 -> new int[]{centroX-dx,centroZ-dz}; case 3 -> new int[]{centroX+dz,centroZ-dx};
            default -> new int[]{x,z}; };
    }
    private String orientar(String s) {
        String[] faces={"north","east","south","west"};
        for(int i=0;i<4;i++)if(s.contains("facing="+faces[i]))
            return s.replace("facing="+faces[i],"facing="+faces[(i+giro)%4]);
        if(giro%2==1&&s.contains("axis="))return s.contains("axis=x")?s.replace("axis=x","axis=z"):s.replace("axis=z","axis=x");
        return s;
    }
    private void entrada(int x,int y,int z) { int[] a=girar(x,z);entradas.add(new Entrada(a[0],y,a[1])); }
    private void orientarCasa(int x,int z) {
        centroX=x;centroZ=z;
        giro=Math.abs(x)>Math.abs(z)?(x>0?1:3):(z>0?2:0);
    }
    private PlantaComposta(Raca r,int n,VariacaoBase opcao,long s,AmbienteBase ambiente) {
        raca=r==null?Raca.HUMANO:r;nivel=Math.max(1,n);seed=misturar(s^((opcao.ordinal()+1)*0x632be59bd9b4e019L));e=estilo(raca,ambiente);
    }
    private static Estilo estilo(Raca r,AmbienteBase a) {
        var c=PlantaRacial.cultura(r,a);var p=PaletaAldeia.porRaca(r);
        String parede=c.parede(),viga=c.suporte(),base=p.base(),escada=p.telhado(),laje=p.laje(),telha=c.cobertura(),cor="blue";
        switch(r) {
            case HUMANO -> {parede="white_terracotta";viga="oak_log";base="stone_bricks";escada="deepslate_tile_stairs";laje="deepslate_tile_slab";telha="blue_wool";}
            case ANAO -> {parede="stone_bricks";viga="polished_andesite";base="polished_deepslate";escada="stone_brick_stairs";laje="stone_brick_slab";telha="stone_bricks";cor="orange";if(a!=AmbienteBase.PADRAO){parede=c.parede();viga=c.suporte();base=c.piso();telha=c.cobertura();}}
            case GNOMO -> {parede="white_terracotta";viga="oak_log";base="mossy_cobblestone";escada="brick_stairs";laje="brick_slab";telha="cut_copper";cor="yellow";}
            case ELFO -> {parede=a==AmbienteBase.TAIGA?"spruce_planks":a==AmbienteBase.CEREJEIRA?"cherry_planks":"birch_planks";viga=c.suporte();escada=a==AmbienteBase.CEREJEIRA?"cherry_stairs":"birch_stairs";laje=a==AmbienteBase.CEREJEIRA?"cherry_slab":"birch_slab";telha=a==AmbienteBase.CEREJEIRA?"cherry_leaves[persistent=true]":"moss_block";cor="green";}
            case ELFO_SOMBRIO -> {parede="white_terracotta";viga="deepslate_bricks";escada="deepslate_tile_stairs";laje="deepslate_tile_slab";telha="deepslate_tiles";cor="purple";}
            case GOBLIN -> {parede="mud_bricks";viga="mangrove_log";escada="mangrove_stairs";laje="mangrove_slab";telha="orange_terracotta";cor="orange";}
            case ORC -> {parede="dark_oak_planks";viga="stripped_dark_oak_log";escada="acacia_stairs";laje="acacia_slab";telha="red_terracotta";cor="red";}
            case MEIO_GIGANTE -> {parede="stone_bricks";viga="stripped_spruce_log";base="polished_andesite";escada="stone_brick_stairs";laje="stone_brick_slab";telha="stone_bricks";cor="gray";}
            case DRACONIANO -> {parede="polished_blackstone_bricks";viga="basalt";base="polished_blackstone";escada="polished_blackstone_brick_stairs";laje="cut_copper_slab";telha="cut_copper";cor="orange";}
            case MORTO_VIVO -> {parede="stone_bricks";viga="polished_blackstone";base="mossy_cobblestone";escada="deepslate_tile_stairs";laje="deepslate_tile_slab";telha="mossy_stone_bricks";cor="purple";}
            case TRITAO -> {parede="prismarine_bricks";viga="quartz_pillar";base="prismarine";escada="dark_prismarine_stairs";laje="quartz_slab";telha="dark_prismarine";cor="cyan";}
            case LICANTROPO -> {parede="spruce_planks";viga="spruce_log";base="mossy_cobblestone";escada="dark_oak_stairs";laje="dark_oak_slab";telha="dark_oak_planks";cor="purple";}
            case FADA -> {parede="cherry_planks";viga="stripped_cherry_log";base="mossy_cobblestone";escada="cherry_stairs";laje="cherry_slab";telha="pink_wool";cor="pink";}
        }
        return new Estilo(parede,viga,base,escada,laje,telha,r==Raca.ELFO_SOMBRIO?"purple_stained_glass_pane":"glass_pane",p.porta(),r==Raca.FADA||a==AmbienteBase.CEREJEIRA?"cherry_leaves[persistent=true]":"oak_leaves[persistent=true]",cor+"_wall_banner[facing=south]");
    }
    public static List<PlantaAldeia.Bloco> desenhar(Raca r,int n,VariacaoBase v,long seed,AmbienteBase ambiente) {
        var a=new PlantaComposta(r,n,v,seed,ambiente);a.planejar();return new ArrayList<>(a.blocos.values());
    }
    private static long misturar(long n){n=(n^(n>>>30))*0xbf58476d1ce4e5b9L;n=(n^(n>>>27))*0x94d049bb133111ebL;return n^(n>>>31);}
    private Random rng(int canal){return new Random(misturar(seed+0x9e3779b97f4a7c15L*canal));}
    private void b(int x,int y,int z,String estado) {
        int[] a=girar(x,z);x=a[0];z=a[1];estado=orientar(estado);
        if(Math.hypot(x,z)>Regras.raioTerritorio(nivel))return;
        var b=new PlantaAldeia.Bloco(x,y,z,estado,grupo);blocos.put(b.pos(),b);
    }
    private void leve(int x,int y,int z,String estado) {
        int[] a=girar(x,z);if(!blocos.containsKey(a[0]+","+y+","+a[1]))b(x,y,z,estado);
    }
    private String vazio(){return raca==Raca.TRITAO?"water":"air";}
    private void reservar(int cx,int cz,int rx,int rz) {
        for(int x=cx-rx;x<=cx+rx;x++)for(int z=cz-rz;z<=cz+rz;z++){int[] a=girar(x,z);lotes.add(a[0]+","+a[1]);}
    }
    private int[] sitio(int i) {
        var sitios=new ArrayList<>(List.of(new int[]{0,-10},new int[]{-10,0},new int[]{10,0},new int[]{0,10}));
        Collections.shuffle(sitios,rng(0));
        if(i<4){var s=sitios.get(i).clone();int desloca=rng(i+1).nextInt(3)-1;int recuo=1;if(s[0]==0){s[0]+=desloca;s[1]+=Integer.signum(s[1])*recuo;}else{s[1]+=desloca;s[0]+=Integer.signum(s[0])*recuo;}return s;}
        return new int[][]{{-12,12},{13,13},{-23,-10},{23,-10},{0,26}}[i-4].clone();
    }
    private int alturaChao(int i) {
        return switch(raca){case ANAO,ELFO_SOMBRIO -> 3*Math.floorMod(i,3);case ELFO,FADA -> 2+2*Math.floorMod(i,3);case GOBLIN -> 2+Math.floorMod(i,2);default -> 0;};
    }
    private void piso(int cx,int sy,int cz,int rx,int rz) {
        for(int x=cx-rx;x<=cx+rx;x++)for(int z=cz-rz;z<=cz+rz;z++) {
            if(sy>0)for(int y=0;y<sy;y++) {
                boolean pilar=Math.abs(x-cx)==rx&&Math.abs(z-cz)==rz;
                boolean aterro=grupo.equals("palacio")&&raca!=Raca.GOBLIN&&raca!=Raca.ELFO&&raca!=Raca.FADA||raca==Raca.ANAO||raca==Raca.ELFO_SOMBRIO;
                b(x,y,z,pilar?e.viga():aterro?e.base():vazio());
            }
            b(x,sy,z,Math.abs(x-cx)==rx||Math.abs(z-cz)==rz?e.base():raca==Raca.TRITAO?"prismarine_bricks":raca==Raca.ANAO||raca==Raca.MEIO_GIGANTE?e.base():"spruce_planks");
        }
    }
    private void lampada(int x,int y,int z,boolean suspensa) {
        String s=raca==Raca.TRITAO?"sea_lantern":raca==Raca.MORTO_VIVO||raca==Raca.ELFO_SOMBRIO?"soul_lantern":"lantern";
        b(x,y,z,s.endsWith("lantern")&&!s.equals("sea_lantern")?s+"[hanging="+suspensa+"]":s);
    }
    private void porta(int x,int sy,int z) {
        if(raca==Raca.MEIO_GIGANTE){for(int dx=-1;dx<=1;dx++)for(int y=1;y<=4;y++)b(x+dx,sy+y,z,vazio());return;}
        b(x,sy+1,z,e.porta()+"[half=lower,facing=south]");b(x,sy+2,z,e.porta()+"[half=upper,facing=south]");
    }
    private void mobilia(int cx,int sy,int cz,int i,boolean salao) {
        if(salao){b(cx,sy+1,cz-2,e.viga());b(cx,sy+2,cz-2,"spruce_stairs[facing=south]");b(cx-2,sy+1,cz-1,"lectern[facing=east]");return;}
        String cor=new String[]{"blue","green","cyan","red","purple","yellow","brown","pink"}[rng(i+200).nextInt(8)];
        b(cx+1,sy+1,cz-1,cor+"_bed[facing=north,part=head]");b(cx+1,sy+1,cz,cor+"_bed[facing=north,part=foot]");
        b(cx-1,sy+1,cz-1,"barrel[facing=up]");
        String[] postos={"crafting_table","smoker[facing=west]","fletching_table","loom[facing=west]","stonecutter[facing=west]","cartography_table","lectern[facing=west]","barrel"};
        b(cx-1,sy+1,cz+1,postos[i%8]);
        b(cx+2,sy+1,cz-1,"bookshelf");b(cx+2,sy+2,cz-1,"bookshelf");
    }
    private void tenda(int cx,int sy,int cz,int i,boolean salao) {
        grupo=salao?"salao":"casa_"+i;reservar(cx,cz,4,4);piso(cx,sy,cz,3,3);
        String lona=raca==Raca.ANAO?"spruce_planks":raca==Raca.ORC?"red_wool":raca==Raca.LICANTROPO?"brown_wool":raca==Raca.GOBLIN?"orange_wool":"white_wool";
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++) {
            for(int y=1;y<=5;y++)b(cx+x,sy+y,cz+z,vazio());
            int h=5-Math.abs(x);b(cx+x,sy+h,cz+z,lona);
        }
        for(int z:new int[]{-3,3})for(int y=1;y<=4;y++)b(cx,sy+y,cz+z,e.viga());
        // Entrance stays open at the south end, with a supported hanging light.
        for(int y=1;y<=3;y++)b(cx,sy+y,cz+3,vazio());
        lampada(cx,sy+3,cz+2,true);b(cx,sy+4,cz+2,e.viga());
        mobilia(cx,sy,cz,i,salao);entrada(cx,sy,cz+4);
    }
    private void telhado(int cx,int sy,int cz,int rx,int rz,int altura,boolean cruzado) {
        boolean pedra=raca==Raca.ANAO||raca==Raca.MEIO_GIGANTE;
        boolean templo=raca==Raca.TRITAO;
        if(pedra||templo){
            for(int x=-rx-1;x<=rx+1;x++)for(int z=-rz-1;z<=rz+1;z++) {
                int d=Math.max(Math.abs(x),Math.abs(z));
                int y=sy+altura+1+(templo?Math.max(0,Math.min(rx,rz)-d):d<=Math.min(rx,rz)-1?1:0);
                for(int yy=sy+altura+1;yy<y;yy++)b(cx+x,yy,cz+z,e.telha());
                b(cx+x,y,cz+z,d>=Math.max(rx,rz)?e.laje()+"[type=bottom]":e.telha());
            }
            return;
        }
        for(int x=-rx-1;x<=rx+1;x++) {
            int sobe=rx+1-Math.abs(x);
            if(raca==Raca.GOBLIN)sobe=(x+rx+1)/2;
            else if(raca==Raca.ORC)sobe/=2;
            else if(raca==Raca.GNOMO||raca==Raca.FADA)sobe=(int)Math.round(Math.sqrt(Math.max(0,(rx+1)*(rx+1)-x*x))*.7);
            else if(raca==Raca.LICANTROPO)sobe+=Math.max(0,rx-Math.abs(x))/2;
            else if(raca==Raca.ELFO&&x==0)sobe++;
            for(int z=-rz-1;z<=rz+1;z++) {
                int y=sy+altura+1+sobe;
                b(cx+x,y,cz+z,x==0&&raca!=Raca.GOBLIN?e.laje()+"[type=bottom]":e.escada()+"[facing="+(raca==Raca.GOBLIN||x<0?"east":"west")+"]");
                if(Math.abs(z)==rz&&Math.abs(x)<=rx)for(int yy=sy+altura+1;yy<y;yy++)b(cx+x,yy,cz+z,Math.abs(x)==1?e.viga():e.parede());
                if(z>-rz&&z<rz&&Math.abs(x)<=rx){b(cx+x,y-1,cz+z,e.telha());if(raca==Raca.HUMANO)b(cx+x,y,cz+z,"blue_wool");}
            }
        }
        if(raca==Raca.ORC||raca==Raca.DRACONIANO)for(int z:new int[]{-rz-1,rz+1}) {
            int topo=sy+altura+1+(raca==Raca.ORC?(rx+1)/2:rx+1);
            b(cx,topo,cz+z,raca==Raca.ORC?"bone_block":"cut_copper");
            b(cx,topo+1,cz+z+(z<0?-1:1),raca==Raca.ORC?"quartz_stairs[facing="+(z<0?"north":"south")+"]":"polished_blackstone_brick_stairs[facing="+(z<0?"north":"south")+"]");
        }
        // A smaller projecting gable gives the facade depth and a recognisable porch.
        if(cruzado){
            for(int x=-2;x<=2;x++)for(int z=rz;z<=rz+2;z++)b(cx+x,sy+altura+2+2-Math.abs(x),cz+z,x==0?e.laje()+"[type=bottom]":e.escada()+"[facing="+(x<0?"east":"west")+"]");
        }
    }
    private void casa(int cx,int sy,int cz,int i,boolean salao) {
        grupo=salao?"salao":"casa_"+i;int rx=salao&&nivel>1?4:nivel>1?3+rng(i+310).nextInt(2):3,rz=3;
        int altura=raca==Raca.MEIO_GIGANTE?7:nivel==1?3:salao?5:4+rng(i+30).nextInt(2);
        reservar(cx,cz,rx+1,rz+1);piso(cx,sy,cz,rx,rz);
        for(int x=-1;x<=1;x++)b(cx+x,sy,cz+rz+1,e.base());
        for(int x=-rx;x<=rx;x++)for(int z=-rz;z<=rz;z++)for(int y=1;y<=altura+rx+3;y++)b(cx+x,sy+y,cz+z,vazio());
        for(int x=-rx;x<=rx;x++)for(int z=-rz;z<=rz;z++) {
            if(Math.abs(x)!=rx&&Math.abs(z)!=rz)continue;
            for(int y=1;y<=altura;y++) {
                boolean viga=Math.abs(x)==rx&&Math.abs(z)==rz||y==altura||raca==Raca.HUMANO&&(x%3==0||y==3);
                boolean janela=y==2&&Math.abs(x+z)%3==1;
                b(cx+x,sy+y,cz+z,viga?e.viga():janela?e.janela():y==1?e.base():e.parede());
            }
        }
        // Side buttresses, plinths and a framed front door replace plain flat walls.
        for(int x:new int[]{-rx,rx})for(int y=1;y<=altura;y++)b(cx+x,sy+y,cz+rz+1,e.viga());
        for(int x:new int[]{-1,1})for(int y=1;y<=3;y++)b(cx+x,sy+y,cz+rz,e.viga());
        b(cx,sy+3,cz+rz,e.escada()+"[facing=north,half=top]");porta(cx,sy,cz+rz);
        telhado(cx,sy,cz,rx,rz,altura,nivel>1&&(salao||rng(i+40).nextBoolean()));
        for(int x:new int[]{-2,2}) {
            b(cx+x,sy+1,cz+rz+1,e.viga());
            if(raca!=Raca.TRITAO)b(cx+x,sy+2,cz+rz+1,"potted_red_tulip");
        }
        b(cx-2,sy+3,cz+rz+1,e.bandeira());
        for(int y=1;y<=3;y++)b(cx+rx+1,sy+y,cz+1,e.viga());lampada(cx+rx+1,sy+4,cz+1,false);
        detalhesCasa(cx,sy,cz,rx,rz,altura,i);
        if(raca==Raca.GNOMO)colina(cx,sy,cz,rx,rz,altura);
        if(raca==Raca.ANAO||raca==Raca.ELFO_SOMBRIO)arco(cx,sy,cz+rz+1,rx+1,altura+2);
        if(raca==Raca.LICANTROPO||raca==Raca.HUMANO||raca==Raca.GNOMO) {
            for(int y=2;y<=altura+3;y++)b(cx-rx,sy+y,cz-rz,"bricks");b(cx-rx,sy+altura+4,cz-rz,"campfire[lit=true]");
        }
        mobilia(cx,sy,cz,i,salao);entrada(cx,sy,cz+rz+(nivel==1?1:2));
    }
    private void colina(int cx,int sy,int cz,int rx,int rz,int h) {
        for(int x=-rx-1;x<=rx+1;x++)for(int z=-rz-2;z<=-rz;z++) {
            int topo=Math.max(1,h-Math.abs(x)/2-(Math.abs(z)-rz));
            for(int y=0;y<=topo;y++)leve(cx+x,sy+y,cz+z,y==topo?"grass_block":"dirt");
        }
        for(int x:new int[]{-rx-1,rx+1})for(int z=-rz;z<=0;z++) {
            for(int y=0;y<=2;y++)leve(cx+x,sy+y,cz+z,y==2?"grass_block":"dirt");
            leve(cx+x,sy+3,cz+z,"poppy");
        }
    }
    private void arco(int cx,int sy,int cz,int raio,int h) {
        for(int dx=-raio;dx<=raio;dx++) {
            int topo=h-Math.abs(dx)/2;
            if(Math.abs(dx)==raio)for(int y=0;y<=topo;y++)b(cx+dx,sy+y,cz,e.base());
            b(cx+dx,sy+topo,cz,e.escada()+"[facing="+(dx<0?"east":"west")+",half=top]");
        }
    }

    private void detalhesCasa(int cx,int sy,int cz,int rx,int rz,int h,int i) {
        if(raca==Raca.GNOMO) {
            // A planted barrel vault over the actual room, rather than a hill behind a box.
            for(int x=-rx-1;x<=rx+1;x++)for(int z=-rz;z<=rz;z++) {
                int y=sy+h+2+(int)Math.round(Math.sqrt(Math.max(0,(rx+1)*(rx+1)-x*x))*.6);
                b(cx+x,y,cz+z,"grass_block");
                if((x+z)%4==0)b(cx+x,y+1,cz+z,"dandelion");
            }
        }
        if(raca==Raca.TRITAO) {
            // Open colonnade and stepped entablature: keep the pavilion flooded.
            for(int x:new int[]{-rx,rx})for(int z:new int[]{-rz,rz}) {
                for(int y=1;y<=h;y++)b(cx+x,sy+y,cz+z,"quartz_pillar[axis=y]");
                b(cx+x,sy+h+1,cz+z,"chiseled_quartz_block");
            }
            for(int x=-rx+1;x<rx;x++)for(int y=1;y<=3;y++)b(cx+x,sy+y,cz+rz,"water");
            for(int x=-rx;x<=rx;x++)b(cx+x,sy+h+1,cz+rz+1,"quartz_slab[type=bottom]");
        }
        if(raca==Raca.ANAO||raca==Raca.ELFO_SOMBRIO) {
            // Repeated transverse ribs form an interior hall, with piers and vaulting.
            for(int z=-rz+1;z<=rz-1;z+=2)arco(cx,sy,cz+z,rx,h+1);
            for(int x:new int[]{-rx-1,rx+1})for(int z=-rz;z<=rz;z+=2)
                for(int y=0;y<=h;y++)b(cx+x,sy+y,cz+z,e.base());
        }
        if(raca==Raca.ELFO||raca==Raca.FADA||raca==Raca.GOBLIN) {
            // Wraparound veranda with posts, balustrade and stairs supplied by paths.
            String madeira=raca==Raca.FADA?"cherry":raca==Raca.GOBLIN?"mangrove":"birch";
            for(int x=-rx-1;x<=rx+1;x++) {
                b(cx+x,sy,cz+rz+1,madeira+"_planks");
                if(Math.abs(x)>1)b(cx+x,sy+1,cz+rz+1,madeira+"_fence");
            }
            for(int x:new int[]{-rx-1,rx+1})for(int y=0;y<sy;y++)b(cx+x,y,cz+rz+1,e.viga());
        }
        if(raca==Raca.HUMANO||raca==Raca.LICANTROPO) {
            // Seeded side canopy or dormer, preserving the room and bed coordinates.
            int lado=rng(i+340).nextBoolean()?-1:1;
            for(int z=-1;z<=1;z++) {
                b(cx+lado*(rx+1),sy+3,cz+z,e.laje()+"[type=top]");
                b(cx+lado*(rx+1),sy+1,cz+z,z==0?"barrel[facing=up]":"oak_fence");
            }
            b(cx,sy+h+2,cz+rz,"glass_pane");
        }
    }
    private void mercado() {
        grupo="mercado";
        // A small civic foreground, outside residential lots, with alternating canvas.
        for(int cx:new int[]{-7,7}) {
            int cz=22;entrada(cx,0,cz+3);
            reservar(cx,cz,2,2);
            for(int x=-2;x<=2;x++)for(int z=-1;z<=1;z++) {
                b(cx+x,0,cz+z,e.base());
                b(cx+x,4,cz+z,raca==Raca.TRITAO?"prismarine_brick_slab[type=bottom]":x%2==0?"white_wool":raca==Raca.HUMANO?"blue_wool":"orange_wool");
            }
            for(int x:new int[]{-2,2})for(int y=1;y<=3;y++)b(cx+x,y,cz,"oak_fence");
            for(int x=-1;x<=1;x++)b(cx+x,1,cz,"barrel[facing=up]");
        }
    }
    private void poco() {
        grupo="poco";int cx=4,cz=5;
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)b(cx+x,0,cz+z,e.base());
        b(cx,0,cz,"water");
        for(int x:new int[]{-1,1})for(int y=1;y<=3;y++)b(cx+x,y,cz,e.viga());
        for(int x=-2;x<=2;x++)for(int z=-1;z<=1;z++)b(cx+x,4,cz+z,e.laje()+"[type=bottom]");
        lampada(cx,3,cz,true);
    }
    private void oficina() {
        grupo="oficina";int cx=12,cz=-13;reservar(cx,cz,4,4);piso(cx,0,cz,3,3);
        for(int x:new int[]{-3,3})for(int z:new int[]{-3,3})for(int y=1;y<=4;y++)b(cx+x,y,cz+z,e.viga());
        telhado(cx,0,cz,3,3,4,false);
        for(int x=-2;x<=2;x++)for(int y=1;y<=3;y++)b(cx+x,y,cz-2,"stone_bricks");
        b(cx,1,cz-1,"blast_furnace[facing=south]");b(cx-2,1,cz,"anvil");b(cx+2,1,cz,"smithing_table");
        for(int y=4;y<=9;y++)b(cx,y,cz-2,"bricks");b(cx,10,cz-2,"campfire[lit=true]");
        if(raca==Raca.TRITAO)b(cx,10,cz-2,"sea_lantern");
        entrada(cx,0,cz+5);
    }
    private void taverna() {
        grupo="taverna";int cx=-16,cz=-20;reservar(cx,cz,5,4);piso(cx,0,cz,4,3);
        for(int x=-4;x<=4;x++)for(int z=-3;z<=3;z++)for(int y=1;y<=5;y++)
            b(cx+x,y,cz+z,Math.abs(x)==4||Math.abs(z)==3?(y==1?e.base():y==5||Math.abs(x)==4&&Math.abs(z)==3?e.viga():y==2?e.janela():e.parede()):vazio());
        telhado(cx,0,cz,4,3,5,true);porta(cx,0,cz+3);
        for(int x=-2;x<=2;x++)b(cx+x,1,cz-2,"barrel[facing=up]");
        for(int x:new int[]{-2,2}){b(cx+x,1,cz,"oak_fence");b(cx+x,2,cz,"white_carpet");b(cx+x,1,cz+1,"spruce_stairs[facing=north]");}
        b(cx+4,3,cz+4,e.bandeira());entrada(cx,0,cz+5);
    }
    private void torre(int cx,int cz,int h) {
        grupo="defesas";reservar(cx,cz,3,3);piso(cx,0,cz,2,2);
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)for(int y=1;y<=h;y++)
            b(cx+x,y,cz+z,Math.abs(x)==2||Math.abs(z)==2?(y%4==2&&Math.abs(x+z)==1?e.janela():e.base()):vazio());
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++) {
            b(cx+x,h,cz+z,e.base());
            if((Math.abs(x)==3||Math.abs(z)==3)&&(x+z)%2==0)b(cx+x,h+1,cz+z,e.base());
        }
        porta(cx,0,cz+2);for(int y=1;y<=h;y++)b(cx-1,y,cz-1,"ladder[facing=south]");
        b(cx,h+1,cz+3,e.bandeira());lampada(cx,h+1,cz,false);entrada(cx,0,cz+4);
    }
    private void muralha() {
        grupo="defesas";int r=32;
        boolean viva=raca==Raca.ELFO||raca==Raca.FADA;
        boolean pali=raca==Raca.ORC||raca==Raca.GOBLIN||raca==Raca.LICANTROPO;
        String material=viva?e.folha():pali?e.viga():e.base();
        int h=viva?2:4;
        for(int x=-r;x<=r;x++)for(int z:new int[]{-r,r}) {
            if(z==r&&Math.abs(x)<=3)continue;
            for(int y=0;y<=h;y++)b(x,y,z,y==0?e.base():material);if(x%2==0)b(x,h+1,z,pali?"dark_oak_fence":material);
        }
        for(int z=-r;z<=r;z++)for(int x:new int[]{-r,r}) {
            for(int y=0;y<=h;y++)b(x,y,z,y==0?e.base():material);if(z%2==0)b(x,h+1,z,pali?"dark_oak_fence":material);
        }
        for(int x:new int[]{-7,7})torre(x,r-1,9);
        grupo="defesas";arco(0,0,r,4,7);
    }
    private void palacio() {
        grupo="palacio";int cx=0,cz=-25,sy=2,rx=nivel>=5?7:5,rz=5;
        reservar(cx,cz,rx+2,rz+2);piso(cx,sy,cz,rx,rz);
        for(int x=-rx;x<=rx;x++)for(int z=-rz;z<=rz;z++)for(int y=1;y<=9;y++)
            b(cx+x,sy+y,cz+z,Math.abs(x)==rx||Math.abs(z)==rz?(y>=3&&y<=6&&Math.abs(x)%3==1?e.janela():y==1||y==9?e.base():Math.abs(x)==rx?e.viga():e.parede()):vazio());
        telhado(cx,sy,cz,rx,rz,9,true);porta(cx,sy,cz+rz);
        for(int dx=-2;dx<=2;dx++)for(int y=0;y<sy;y++)b(cx+dx,y+1,cz+rz+sy-y,e.escada()+"[facing=north]");
        b(cx,sy+1,cz-2,e.base());b(cx,sy+2,cz-2,"spruce_stairs[facing=south]");
        for(int z=-1;z<=rz-1;z++)b(cx,sy+1,cz+z,"red_carpet");
        for(int x:new int[]{-rx,rx})for(int y=1;y<=10;y++)b(cx+x,sy+y,cz+rz+1,e.viga());
        b(cx-3,sy+5,cz+rz+1,e.bandeira());b(cx+3,sy+5,cz+rz+1,e.bandeira());
        if(raca==Raca.ANAO||raca==Raca.ELFO_SOMBRIO)arco(cx,sy,cz+rz+1,rx+1,12);
        if(raca==Raca.GNOMO)colina(cx,sy,cz,rx,rz,9);
        if(raca==Raca.TRITAO){
            for(int x:new int[]{-rx,-rx+3,rx-3,rx})for(int y=1;y<=10;y++)b(cx+x,sy+y,cz+rz+1,"quartz_pillar");
            for(int x=-rx;x<=rx;x++)b(cx+x,sy+11,cz+rz+1,"quartz_slab[type=bottom]");
        }
        if(raca==Raca.MEIO_GIGANTE)for(int x=-2;x<=2;x++)for(int y=1;y<=7;y++)b(cx+x,sy+y,cz+rz,vazio());
        grupo="santuario";
        b(cx+rx-2,sy+1,cz-2,e.base());b(cx+rx-2,sy+2,cz-2,"lectern[facing=south]");
        lampada(cx+rx-2,sy+3,cz-3,false);
        entrada(cx,0,cz+rz+sy+1);
    }
    private void arvore() {
        if(raca!=Raca.ELFO&&raca!=Raca.FADA)return;
        grupo="jardins";int cx=-5,cz=-5,h=14;
        String tronco=raca==Raca.FADA?"cherry_log":"dark_oak_log";
        for(int x=0;x<2;x++)for(int z=0;z<2;z++)for(int y=0;y<h;y++)leve(cx+x,y,cz+z,tronco);
        for(int lado:new int[]{-1,1})for(int y=0;y<=2;y++) {leve(cx+lado,y,cz,tronco);leve(cx,y,cz+lado,tronco);}
        int copa=nivel>=3?5:3;
        for(int x=-copa;x<=copa;x++)for(int z=-copa;z<=copa;z++)for(int y=h-3;y<=h+1;y++)
            if(x*x+z*z+(y-h+1)*(y-h+1)<=copa*copa+3)leve(cx+x,y,cz+z,e.folha());
        for(int x:new int[]{-2,2}){leve(cx+x,h-4,cz,e.viga());leve(cx+x,h-5,cz,"lantern[hanging=true]");}
    }
    private void cultivo() {
        grupo="fazenda";int[] f=sitio(3);reservar(f[0],f[1],3,3);
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++) {
            b(f[0]+x,0,f[1]+z,raca==Raca.TRITAO?"sand":x==0&&z==0?"water":"farmland[moisture=7]");
            if(raca==Raca.TRITAO)b(f[0]+x,1,f[1]+z,"water");
            else if(x!=0||z!=0)b(f[0]+x,1,f[1]+z,"wheat[age=7]");
        }
        if(raca==Raca.TRITAO)b(f[0],1,f[1],"kelp[age=0]");
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)if(Math.abs(x)==3||Math.abs(z)==3)
            b(f[0]+x,1,f[1]+z,x==0&&z==3?"oak_fence_gate[facing=north]":"oak_fence");
        entrada(f[0],0,f[1]+4);
    }
    private void pedreira() {
        grupo="pedreira";
        for(int x=-24;x<=-20;x++)for(int z=14;z<=18;z++)for(int y=-5;y<=0;y++)b(x,y,z,y==-5?"bedrock":(x+y+z)%9==0?"iron_ore":"stone");
        for(int x=-25;x<=-19;x++)for(int z=13;z<=19;z++)if(x==-25||x==-19||z==13||z==19)b(x,1,z,"oak_fence");
    }
    private List<int[]> direcoesCaminho() {
        if(direcoes!=null)return direcoes;
        var d=new ArrayList<>(List.of(new int[]{1,0},new int[]{-1,0},new int[]{0,1},new int[]{0,-1}));
        Collections.shuffle(d,rng(501));direcoes=List.copyOf(d);return direcoes;
    }
    private void caminhos() {
        grupo="ruas";int raio=Regras.raioTerritorio(nivel);
        for(var alvo:entradas) {
            var origem=new Entrada(0,0,6);String inicio=origem.x()+","+origem.z(),fim=alvo.x()+","+alvo.z();
            var fila=new ArrayDeque<String>();var antes=new HashMap<String,String>();fila.add(inicio);antes.put(inicio,null);
            while(!fila.isEmpty()&&!antes.containsKey(fim)) {
                String atual=fila.removeFirst();String[] v=atual.split(",");int x=Integer.parseInt(v[0]),z=Integer.parseInt(v[1]);
                for(int[] d:direcoesCaminho()) {
                    int xx=x+d[0],zz=z+d[1];String proximo=xx+","+zz;
                    if(Math.hypot(xx,zz)>raio||antes.containsKey(proximo)||lotes.contains(proximo)&&!proximo.equals(fim))continue;
                    antes.put(proximo,atual);fila.addLast(proximo);
                }
            }
            if(!antes.containsKey(fim))continue;
            List<int[]> caminho=new ArrayList<>();for(String s=fim;s!=null;s=antes.get(s)){String[] v=s.split(",");caminho.add(new int[]{Integer.parseInt(v[0]),Integer.parseInt(v[1])});}
            Collections.reverse(caminho);
            for(int i=0;i<caminho.size();i++) {
                int[] c=caminho.get(i);int y=Math.max(0,alvo.y()-(caminho.size()-1-i));
                String mat=raca==Raca.TRITAO?"prismarine_bricks":raca==Raca.ELFO||raca==Raca.FADA||raca==Raca.GOBLIN?"oak_planks":"dirt_path";
                if(y>0){for(int yy=0;yy<y;yy++)leve(c[0],yy,c[1],e.base());
                    int[] proximo=caminho.get(Math.min(i+1,caminho.size()-1));String face=proximo[0]>c[0]?"east":proximo[0]<c[0]?"west":proximo[1]>c[1]?"south":"north";
                    mat=e.escada()+"[facing="+face+"]";
                }
                leve(c[0],y,c[1],mat);
                // Wider public lanes, narrowed automatically near occupied lots.
                if(y==0)for(int[] d:direcoesCaminho())if(!lotes.contains((c[0]+d[0])+","+(c[1]+d[1])))
                    leve(c[0]+d[0],0,c[1]+d[1],mat);
            }
        }
    }
    private void planejar() {
        boolean abrigo=nivel==1&&raca!=Raca.TRITAO&&raca!=Raca.MEIO_GIGANTE;
        if(abrigo)tenda(0,0,0,0,true);else casa(0,0,0,0,true);
        for(int i=0;i<PlantaAldeia.casasPara(nivel);i++) {
            int[] s=sitio(i<3?i:i+1);int y=alturaChao(i);
            orientarCasa(s[0],s[1]);
            if(abrigo)tenda(s[0],y,s[1],i,false);else casa(s[0],y,s[1],i,false);
            giro=0;
        }
        cultivo();poco();
        if(nivel==1&&raca!=Raca.TRITAO){
            grupo="praca";for(int x=-5;x<=-3;x++)for(int z=5;z<=7;z++)b(x,0,z,"stone_bricks");
            b(-4,1,6,"campfire[lit=true]");
        }
        if(nivel>=2)oficina();
        if(nivel>=3){taverna();pedreira();}
        if(nivel>=4){palacio();torre(27,6,11);}
        if(nivel>=4)muralha();
        arvore();
        if(nivel>=3)mercado();
        caminhos();
    }
}
