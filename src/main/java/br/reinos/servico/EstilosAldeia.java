package br.reinos.servico;
import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.*;

/** Plantas por cultura: dimensões, telhados, pátios, galerias e defesas distintos. */
public final class EstilosAldeia {
    private final Raca r;private final int n;private final Construtor.Paleta p;
    private final Map<String,PlantaAldeia.Bloco> mapa=new LinkedHashMap<>();private String grupo;
    private EstilosAldeia(Raca r,int n){this.r=r;this.n=Math.max(1,n);this.p=paleta(r);}
    public static List<PlantaAldeia.Bloco> desenhar(Raca r,int n){EstilosAldeia e=new EstilosAldeia(r,n);e.planta();e.mapa.values().removeIf(b->Math.hypot(b.x(),b.z())>Regras.raioTerritorio(n));return new ArrayList<>(e.mapa.values());}
    private void b(int x,int y,int z,String bloco){var a=new PlantaAldeia.Bloco(x,y,z,bloco,grupo);mapa.put(a.pos(),a);}
    private boolean agua(){return r==Raca.TRITAO;}
    private boolean aereo(){return r==Raca.ELFO||r==Raca.FADA||r==Raca.GOBLIN;}
    private boolean plano(){return Set.of(Raca.ANAO,Raca.GNOMO,Raca.MEIO_GIGANTE,Raca.MUMIA,Raca.TRITAO,Raca.MORTO_VIVO).contains(r);}
    private void luz(int x,int y,int z){b(x,y,z,p.luz());}
    private void limpar(int x0,int z0,int largura,int fundo,int alto){for(int x=x0;x<x0+largura;x++)for(int z=z0;z<z0+fundo;z++){b(x,0,z,p.piso());for(int y=1;y<=alto;y++)b(x,y,z,agua()?"water":"air");}}
    private void casa(int cx,int cz,int i,boolean real){
        grupo=real?"salao":"casa_"+i;
        int largura=real?(n>=5?15:n>=3?11:9):r==Raca.MEIO_GIGANTE?9:r==Raca.FADA?5:7;
        int fundo=real?(n>=5?13:9):r==Raca.ORC?5:7;
        int h=real?(n>=5?8:5):r==Raca.MEIO_GIGANTE?6:r==Raca.FADA?3:r==Raca.ANAO||r==Raca.GNOMO?3:4;
        int x0=cx-largura/2,z0=cz-fundo/2;
        limpar(x0-1,z0-1,largura+2,fundo+2,h+largura/2+3);
        for(int y=1;y<=h;y++)for(int x=x0;x<x0+largura;x++)for(int z=z0;z<z0+fundo;z++){
            if(x!=x0&&x!=x0+largura-1&&z!=z0&&z!=z0+fundo-1)continue;
            boolean canto=(x==x0||x==x0+largura-1)&&(z==z0||z==z0+fundo-1);
            boolean janela=y==2&&!canto&&(x%3==0||z%3==0);
            b(x,y,z,canto?p.tronco():janela?p.vidro():p.parede());
        }
        if(plano()){
            for(int x=x0-1;x<=x0+largura;x++)for(int z=z0-1;z<=z0+fundo;z++)b(x,h+1,z,r==Raca.GNOMO?"grass_block":p.base());
            if(r==Raca.TRITAO||r==Raca.MUMIA)for(int k=0;k<(real?n+1:2);k++)for(int x=x0+k;x<x0+largura-k;x++)for(int z=z0+k;z<z0+fundo-k;z++)b(x,h+2+k,z,k%2==0?p.base():p.parede());
            if(r==Raca.ANAO){for(int x:new int[]{x0,x0+largura-1})for(int y=1;y<=h+1;y++)b(x,y,z0+fundo-1,"polished_andesite");}
        }else{
            for(int dx=-1;dx<=largura;dx++)for(int z=z0-1;z<=z0+fundo;z++){
                int sobe=Math.min(dx+1,largura-dx);boolean centro=dx==largura/2;
                b(x0+dx,h+1+sobe,z,centro?p.laje():p.telhado()+"[facing="+(dx<largura/2?"east":"west")+"]");
                if(dx>=0&&dx<largura)for(int y=h+1;y<h+1+sobe;y++){b(x0+dx,y,z0,p.parede());b(x0+dx,y,z0+fundo-1,p.parede());}
            }
        }
        int portas=r==Raca.MEIO_GIGANTE?1:0;
        for(int dx=-portas;dx<=portas;dx++)for(int y=1;y<=(r==Raca.MEIO_GIGANTE?4:2);y++)b(cx+dx,y,z0+fundo-1,agua()?"water":"air");
        if(r==Raca.GOBLIN){for(int x:new int[]{x0,x0+largura-1})for(int z:new int[]{z0,z0+fundo-1})for(int y=-5;y<0;y++)b(x,y,z,p.tronco());for(int x=x0-1;x<=x0+largura;x++)b(x,3,z0+fundo,"orange_wool");}
        if(r==Raca.ELFO||r==Raca.FADA){for(int x:new int[]{x0,x0+largura-1})for(int z:new int[]{z0,z0+fundo-1}){for(int y=-4;y<0;y++)b(x,y,z,p.tronco());b(x,h+2,z,"flowering_azalea_leaves[persistent=true]");}}
        if(r==Raca.DRACONIANO&&n>=2)for(int k=0;k<3;k++)b(x0+k,h+largura/2+2+k,z0+fundo/2,"cut_copper");
        if(!real){
            b(cx+1,1,cz-1,"white_bed[facing=north,part=head]");b(cx+1,1,cz,"white_bed[facing=north,part=foot]");
            b(cx-1,1,cz-2,"chest[facing=south]");b(cx+1,1,cz-2,"bookshelf");b(cx-1,1,cz,"crafting_table");
            b(cx-1,1,cz+1,p.laje()+"[type=top]");b(cx-1,2,cz+1,"flower_pot");
            if(!agua())b(cx,1,cz,"red_carpet");
        }else{
            b(cx,1,cz-2,n>=4?"gold_block":p.tronco());b(cx,2,cz-2,p.telhado()+"[facing=south]");b(cx-2,1,cz-2,"lectern[facing=east]");b(cx+2,1,cz-2,"chest[facing=west]");
            if(n>=5&&(r==Raca.MUMIA||r==Raca.TRITAO))for(int dx:new int[]{-4,-2,2,4})for(int y=1;y<=h+1;y++)b(cx+dx,y,z0+fundo-1,p.tronco());
            if(n>=4&&(r==Raca.VAMPIRO||r==Raca.DRACONIANO||r==Raca.ELFO_SOMBRIO))for(int dx:new int[]{-largura/2,largura/2})torre(cx+dx,cz-fundo/2,h+4,true);
        }
        luz(cx,h-1,cz);
    }
    private void caminho(int x,int z){
        grupo="ruas";int passos=Math.max(Math.abs(x),Math.abs(z));for(int i=0;i<=passos;i++){
            int xx=x*i/Math.max(1,passos),zz=z*i/Math.max(1,passos);for(int dx=-1;dx<=1;dx++){
                b(xx+dx,0,zz,p.piso());for(int y=1;y<=4;y++){String key=(xx+dx)+","+y+","+zz;if(!mapa.containsKey(key))b(xx+dx,y,zz,agua()?"water":"air");}
                if(r==Raca.VAMPIRO||r==Raca.MORTO_VIVO)b(xx+dx,5,zz,p.piso());
            }
        }
    }
    private void torre(int cx,int cz,int h,boolean fina){int d=fina?1:2;for(int x=cx-d;x<=cx+d;x++)for(int z=cz-d;z<=cz+d;z++)for(int y=0;y<=h;y++)b(x,y,z,x==cx-d||x==cx+d||z==cz-d||z==cz+d?p.base():agua()?"water":"air");
        if(r==Raca.VAMPIRO||r==Raca.ELFO_SOMBRIO||r==Raca.ELFO)for(int k=0;k<=d;k++)for(int x=cx-d+k;x<=cx+d-k;x++)for(int z=cz-d+k;z<=cz+d-k;z++)b(x,h+1+k,z,p.base());else for(int x=cx-d;x<=cx+d;x++)if(x%2==0)b(x,h+1,cz+d,p.base());
        luz(cx,h,cz);
    }
    private void defesa(){
        grupo="muralha";int raio=n>=4?40:29,h=n>=4?5:3;
        for(int k=0;k<360;k++){double a=k*Math.PI/180;int x=(int)Math.round(Math.cos(a)*raio),z=(int)Math.round(Math.sin(a)*raio);if(z>=raio-1&&Math.abs(x)<3)continue;
            for(int y=0;y<=h;y++)b(x,y,z,r==Raca.ORC||r==Raca.GOBLIN||r==Raca.LICANTROPO?p.tronco():r==Raca.FADA||r==Raca.ELFO?"azalea_leaves[persistent=true]":p.base());
        }
        for(int x:new int[]{-5,5})torre(x,raio-1,h+3,r==Raca.FADA||r==Raca.ELFO_SOMBRIO);
    }
    private void planta(){
        grupo="praca";for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)b(x,0,z,p.piso());luz(0,1,0);
        if(n==1){b(0,1,-3,p.telhado()+"[facing=south]");int[][] pos={{-9,-7},{9,-7},{0,10}};for(int i=0;i<3;i++){casa(pos[i][0],pos[i][1],i,false);caminho(pos[i][0],pos[i][1]+3);}}
        else{casa(0,0,0,true);for(int i=0;i<Construtor.casasPara(n);i++){int[] c=PlantaAldeia.casa(i);casa(c[0],c[1],i,false);caminho(c[0],c[1]+3);}if(n>=3)defesa();}
        grupo="fazenda";int fx=n==1?7:8,fz=n==1?8:18,raio=n==1?2:3;
        for(int x=fx-raio;x<=fx+raio;x++)for(int z=fz-raio;z<=fz+raio;z++){
            b(x,0,z,agua()?"sand":x==fx&&z==fz?"water":"farmland[moisture=7]");
            if(agua())b(x,1,z,(x+z)%2==0?"seagrass":"brain_coral");else if(x!=fx||z!=fz)b(x,1,z,"wheat[age=7]");
        }
        if(n>=2){grupo="oficina";for(int x=7;x<=13;x++)for(int z=4;z<=8;z++)b(x,0,z,p.piso());b(9,1,5,"anvil");b(11,1,5,agua()?"barrel":"blast_furnace[facing=south]");b(12,1,5,"smithing_table");luz(8,2,7);}
        if(n>=3&&!agua()){grupo="pedreira";for(int x=-22;x<=-18;x++)for(int z=15;z<=19;z++)for(int y=-5;y<=0;y++)b(x,y,z,y==-5?"bedrock":(x+z+y)%9==0?"iron_ore":"stone");}
    }
    public static Construtor.Paleta paleta(Raca r){return switch(r){
        case ANAO->new Construtor.Paleta("deepslate_bricks","polished_andesite","polished_tuff","deepslate_brick_stairs","deepslate_brick_slab","polished_andesite","iron_bars","spruce_door","lantern");
        case GNOMO->new Construtor.Paleta("birch_planks","stripped_birch_log","bricks","brick_stairs","brick_slab","moss_block","glass_pane","birch_door","lantern");
        case ELFO->new Construtor.Paleta("birch_planks","dark_oak_log","mossy_cobblestone","birch_stairs","birch_slab","dark_oak_planks","white_stained_glass_pane","birch_door","lantern");
        case FADA->new Construtor.Paleta("cherry_planks","cherry_log","moss_block","cherry_stairs","cherry_slab","cherry_planks","pink_stained_glass_pane","cherry_door","lantern");
        case ORC->new Construtor.Paleta("red_terracotta","acacia_log","basalt","red_sandstone_stairs","red_sandstone_slab","coarse_dirt","iron_bars","acacia_door","lantern");
        case MEIO_GIGANTE->new Construtor.Paleta("granite","spruce_log","polished_granite","granite_stairs","granite_slab","stone","iron_bars","spruce_door","lantern");
        case DRACONIANO->new Construtor.Paleta("polished_blackstone_bricks","basalt","blackstone","blackstone_stairs","blackstone_slab","polished_tuff","orange_stained_glass_pane","crimson_door","lantern");
        case MUMIA->new Construtor.Paleta("sandstone","chiseled_sandstone","cut_sandstone","sandstone_stairs","sandstone_slab","smooth_sandstone","blue_stained_glass_pane","birch_door","lantern");
        case VAMPIRO->new Construtor.Paleta("deepslate_bricks","dark_oak_log","deepslate_tiles","deepslate_tile_stairs","deepslate_tile_slab","dark_oak_planks","red_stained_glass_pane","dark_oak_door","lantern");
        default->Construtor.paleta(r);
    };}
}
