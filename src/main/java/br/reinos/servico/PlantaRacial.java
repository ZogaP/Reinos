package br.reinos.servico;

import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.*;

/** Version 1 procedural architecture. Seed and option are fixed for the settlement's lifetime. */
public final class PlantaRacial {
    public enum Forma { ENXAIMEL, BASTIAO, COGUMELO, BOSQUE, AGULHA, SUCATA, FORTIM, SALAO, PIRAMIDE, CRIPTA, ATLANTE, CABANA, FLOR }
    public record Cultura(String nome, Forma forma, String parede, String suporte, String piso, String cobertura, String detalhe, String luz) { }
    public static Cultura cultura(Raca r) {
        return switch(r) {
            case HUMANO -> new Cultura("Vilas de enxaimel",Forma.ENXAIMEL,"white_terracotta","oak_log","oak_planks","dark_oak_planks","blue_wool","lantern");
            case ANAO -> new Cultura("Bastiões das forjas",Forma.BASTIAO,"stone_bricks","polished_andesite","polished_deepslate","deepslate_tiles","copper_block","lantern");
            case GNOMO -> new Cultura("Casas de colina e cobre",Forma.COGUMELO,"bricks","oak_log","birch_planks","oxidized_cut_copper","flowering_azalea_leaves[persistent=true]","lantern");
            case ELFO -> new Cultura("Pavilhões do bosque",Forma.BOSQUE,"birch_planks","stripped_birch_log","moss_block","moss_block","oak_leaves[persistent=true]","lantern");
            case ELFO_SOMBRIO -> new Cultura("Agulhas de obsidiana",Forma.AGULHA,"deepslate_bricks","polished_blackstone","polished_deepslate","obsidian","amethyst_block","soul_lantern");
            case GOBLIN -> new Cultura("Vilas de oficinas",Forma.SUCATA,"mud_bricks","mangrove_log","mangrove_planks","cut_copper","red_wool","lantern");
            case ORC -> new Cultura("Fortins de clã",Forma.FORTIM,"dark_oak_planks","stripped_dark_oak_log","coarse_dirt","blackstone","red_terracotta","lantern");
            case MEIO_GIGANTE -> new Cultura("Grandes salões de pedra",Forma.SALAO,"tuff_bricks","stripped_spruce_log","stone_bricks","spruce_planks","polished_tuff","lantern");
            case DRACONIANO -> new Cultura("Templos em patamares",Forma.PIRAMIDE,"red_sandstone","cut_red_sandstone","smooth_red_sandstone","nether_bricks","gold_block","lantern");
            case MORTO_VIVO -> new Cultura("Necrópoles abobadadas",Forma.CRIPTA,"polished_blackstone_bricks","basalt","deepslate_tiles","polished_blackstone","chiseled_deepslate","soul_lantern");
            case TRITAO -> new Cultura("Cúpulas atlantes submersas",Forma.ATLANTE,"prismarine_bricks","dark_prismarine","prismarine","prismarine_bricks","sea_lantern","sea_lantern");
            case LICANTROPO -> new Cultura("Cabanas dos caçadores",Forma.CABANA,"spruce_planks","spruce_log","dark_oak_planks","dark_oak_planks","mossy_cobblestone","lantern");
            case FADA -> new Cultura("Moradas de pétalas",Forma.FLOR,"mushroom_stem","birch_log","moss_block","pink_wool","flowering_azalea_leaves[persistent=true]","shroomlight");
            case MUMIA -> new Cultura("Templos das dunas",Forma.PIRAMIDE,"sandstone","chiseled_sandstone","smooth_sandstone","cut_sandstone","blue_terracotta","lantern");
            case VAMPIRO -> new Cultura("Cidadelas sombrias",Forma.CRIPTA,"deepslate_bricks","dark_oak_log","dark_oak_planks","deepslate_tiles","red_wool","soul_lantern");
            case SACI -> new Cultura("Claras da mata",Forma.CABANA,"jungle_planks","jungle_log","mud_bricks","red_terracotta","red_wool","lantern");
            case ANANSI -> new Cultura("Tocas tecidas",Forma.AGULHA,"deepslate_bricks","dark_oak_log","cobblestone","black_wool","cobweb","soul_lantern");
            case KITSUNE -> new Cultura("Santuários das raposas",Forma.BOSQUE,"cherry_planks","stripped_crimson_stem","birch_planks","red_terracotta","white_wool","lantern");
            case VALHALLA -> new Cultura("Salões de hidromel",Forma.SALAO,"spruce_planks","stripped_spruce_log","stone_bricks","deepslate_tiles","gold_block","lantern");
            case ARBOREO -> new Cultura("Bosques ancestrais",Forma.FLOR,"oak_log","moss_block","moss_block","oak_leaves[persistent=true]","flowering_azalea_leaves[persistent=true]","shroomlight");
        };
    }
    public static Cultura cultura(Raca r,AmbienteBase ambiente) {
        Cultura c=cultura(r);
        if((r==Raca.ELFO||r==Raca.FADA)&&ambiente==AmbienteBase.CEREJEIRA)
            return new Cultura(c.nome()+" das cerejeiras",c.forma(),"cherry_planks","stripped_cherry_log","cherry_planks","cherry_leaves[persistent=true]","pink_wool",c.luz());
        if(r==Raca.ELFO&&ambiente==AmbienteBase.TAIGA)
            return new Cultura(c.nome()+" da taiga",c.forma(),"spruce_planks","spruce_log","spruce_planks","spruce_leaves[persistent=true]","mossy_cobblestone",c.luz());
        if(r==Raca.ANAO&&ambiente==AmbienteBase.CAVERNA_EXUBERANTE)
            return new Cultura(c.nome()+" das cavernas verdes",c.forma(),"tuff_bricks","polished_tuff","polished_andesite","moss_block","glowstone",c.luz());
        if(r==Raca.ANAO&&ambiente==AmbienteBase.PROFUNDEZAS)
            return new Cultura(c.nome()+" das profundezas",c.forma(),"deepslate_bricks","basalt","deepslate_tiles","polished_blackstone","cut_copper",c.luz());
        return c;
    }
    private final Raca raca;
    private final Cultura c;
    private final long seed;
    private final int nivel;
    private final Map<String,PlantaAldeia.Bloco> blocos = new LinkedHashMap<>();
    private String grupo;
    private PlantaRacial(Raca raca,int nivel,VariacaoBase opcao,long seed,AmbienteBase ambiente) {
        this.raca=raca==null?Raca.HUMANO:raca;this.c=cultura(this.raca,ambiente);this.nivel=Math.max(1,nivel);
        this.seed=misturar(seed ^ (0x632be59bd9b4e019L*(opcao.ordinal()+1)));
    }
    private static long misturar(long n) {
        n=(n^(n>>>30))*0xbf58476d1ce4e5b9L;n=(n^(n>>>27))*0x94d049bb133111ebL;return n^(n>>>31);
    }
    private Random acaso(int canal) {return new Random(misturar(seed+0x9e3779b97f4a7c15L*canal));}
    private int[][] sitios() {
        List<int[]> sitios=new ArrayList<>(List.of(new int[]{0,-11},new int[]{-11,0},new int[]{11,0},new int[]{0,11}));
        Collections.shuffle(sitios,acaso(0));return sitios.toArray(int[][]::new);
    }
    private int[] casa(int i) {
        if(i<3){int[] s=sitios()[i].clone();int desvio=acaso(i+1).nextInt(3)-1;if(s[0]==0)s[0]+=desvio;else s[1]+=desvio;return s;}
        return new int[][]{{-12,12},{14,15},{-22,-13},{22,-13},{0,25}}[i-3].clone();
    }
    public static List<PlantaAldeia.Bloco> desenhar(Raca r,int n,VariacaoBase v,long seed) {
        return desenhar(r,n,v,seed,AmbienteBase.PADRAO);
    }
    public static List<PlantaAldeia.Bloco> desenhar(Raca r,int n,VariacaoBase v,long seed,AmbienteBase ambiente) {
        PlantaRacial a=new PlantaRacial(r,n,v,seed,ambiente);a.planejar();
        int raio=Regras.raioTerritorio(n);
        // Buildings are placed wholly inside their stage; only paths/defences may reach the perimeter.
        return a.blocos.values().stream().filter(b->Math.hypot(b.x(),b.z())<=raio).toList();
    }
    private void b(int x,int y,int z,String estado) {
        var b=new PlantaAldeia.Bloco(x,y,z,estado,grupo);blocos.put(b.pos(),b);
    }
    private void limpar(int cx,int cz,int raio,int altura) {
        for(int x=cx-raio;x<=cx+raio;x++)for(int z=cz-raio;z<=cz+raio;z++) {
            b(x,0,z,c.piso());for(int y=1;y<=altura;y++)b(x,y,z,raca==Raca.TRITAO?"water":"air");
        }
    }
    private boolean circular() {return switch(c.forma()){case COGUMELO,BOSQUE,FLOR,ATLANTE -> true;default -> false;};}
    private boolean dentro(int x,int z,int rx,int rz) {return !circular()||x*x/(double)(rx*rx)+z*z/(double)(rz*rz)<=1.05;}
    private void casa(int cx,int cz,int i,boolean salao) {
        grupo=salao?"salao":"casa_"+i;
        Random rng=acaso(100+i+(salao?30:0));
        int rx=salao||circular()?3:2+rng.nextInt(2),rz=salao?3+rng.nextInt(2):circular()?3:2+rng.nextInt(2);
        // Long halls and crypts retain recognisable proportions; dimensions stay fixed on expansion.
        if(!salao&&(c.forma()==Forma.SALAO||c.forma()==Forma.CRIPTA))rx=2;
        int altura=switch(c.forma()) {
            case SALAO -> 7;case AGULHA -> 6;case BASTIAO,CRIPTA,COGUMELO,FLOR -> 3;default -> 4;
        }+rng.nextInt(2)+(salao?1:0);
        limpar(cx,cz,Math.max(rx,rz)+1,altura+7);
        for(int x=-rx;x<=rx;x++)for(int z=-rz;z<=rz;z++) {
            if(!dentro(x,z,rx,rz)){b(cx+x,0,cz+z,c.piso());continue;}
            boolean borda=!dentro(x-1,z,rx,rz)||!dentro(x+1,z,rx,rz)||!dentro(x,z-1,rx,rz)||!dentro(x,z+1,rx,rz)||Math.abs(x)==rx||Math.abs(z)==rz;
            if(!borda)for(int y=1;y<=altura;y++)b(cx+x,y,cz+z,"air");
            for(int y=1;y<=altura;y++)if(borda) {
                boolean janela=y==2&&Math.abs(x+z)%3==1;
                String estado=janela?(raca==Raca.ELFO_SOMBRIO?"purple_stained_glass":"glass"):y==altura||Math.abs(x)==rx&&Math.abs(z)==rz?c.suporte():c.parede();
                b(cx+x,y,cz+z,estado);
            }
        }
        cobertura(cx,cz,rx,rz,altura,rng);
        // Doors and beds remain accessible and use consistent semantic groups for construction protection.
        int entrada=raca==Raca.MEIO_GIGANTE?1:0;
        for(int x=-entrada;x<=entrada;x++)for(int y=1;y<=(entrada>0?4:2);y++)b(cx+x,y,cz+rz,"air");
        if(entrada==0){
            String porta=PaletaAldeia.porRaca(raca).porta();
            b(cx,1,cz+rz,porta+"[facing=south,half=lower]");b(cx,2,cz+rz,porta+"[facing=south,half=upper]");
        }
        b(cx,altura,cz,c.suporte());
        String luz=c.luz();b(cx,altura-1,cz,luz.endsWith("lantern")&&!luz.equals("sea_lantern")?luz+"[hanging=true]":luz);
        if(!salao){
            String cor=new String[]{"blue","cyan","green","brown","purple","red","orange","yellow"}[rng.nextInt(8)];
            b(cx+1,1,cz-1,cor+"_bed[facing=north,part=head]");b(cx+1,1,cz,cor+"_bed[facing=north,part=foot]");
            b(cx-1,1,cz-1,"barrel[facing=up]");
            b(cx-1,1,cz+1,new String[]{"crafting_table","smoker[facing=west]","fletching_table","loom[facing=west]","stonecutter[facing=west]","cartography_table","lectern[facing=west]","barrel"}[i%8]);
        }else{b(cx,1,cz-2,c.detalhe());b(cx,2,cz-2,c.suporte());b(cx-2,1,cz-1,"lectern[facing=east]");}
        // Seeded facade details are local to each house, never a global tint over a copied village.
        for(int lado:new int[]{-1,1}) {
            int h=2+rng.nextInt(2);
            for(int y=1;y<h;y++)b(cx+lado*(rx+1),y,cz,c.suporte());
            b(cx+lado*(rx+1),h,cz,c.detalhe());
        }
    }
    private void cobertura(int cx,int cz,int rx,int rz,int h,Random rng) {
        int direcao=rng.nextInt(2);
        for(int x=-rx-1;x<=rx+1;x++)for(int z=-rz-1;z<=rz+1;z++) {
            double distancia=Math.sqrt(x*x+z*z);
            int d=Math.max(Math.abs(x),Math.abs(z));
            int y=h+1;
            String estado=c.cobertura();
            switch(c.forma()) {
                case ENXAIMEL,CABANA,SALAO -> y+=Math.max(0,(direcao==0?rx:rz)+1-(direcao==0?Math.abs(x):Math.abs(z)));
                case BASTIAO -> {y+=d<2?1:0;estado=d==Math.max(rx,rz)+1?c.suporte():estado;}
                case FORTIM -> {y+=d%2==0&&d>=rx?1:0;}
                case SUCATA -> {y+=(x+rx+1)/2;estado=(x+z)%3==0?c.detalhe():estado;}
                case PIRAMIDE -> y+=Math.max(0,Math.min(rx,rz)+1-d);
                case AGULHA -> y+=2*Math.max(0,Math.min(rx,rz)+1-d);
                case CRIPTA -> y+=Math.max(0,rx+1-Math.abs(x))/2;
                case COGUMELO,ATLANTE,FLOR,BOSQUE -> {
                    int raio=Math.max(rx,rz)+1;
                    if(distancia>raio)continue;
                    y+=(int)Math.round(Math.sqrt(Math.max(0,raio*raio-distancia*distancia))*(c.forma()==Forma.BOSQUE?1.4:0.7));
                    if(c.forma()==Forma.ATLANTE&&d<rx)estado="light_blue_stained_glass";
                    if(c.forma()==Forma.FLOR&&(x+z)%2==0)estado="white_wool";
                }
            }
            // Fill under roof edges so a change in roof silhouette never leaves open gables/domes.
            for(int yy=h+1;yy<y;yy++)b(cx+x,yy,cz+z,c.parede());
            b(cx+x,y,cz+z,estado);
        }
    }
    private void caminho(int x,int z) {
        grupo="ruas";int n=Math.max(Math.abs(x),Math.abs(z));
        for(int i=0;i<=n;i++) {
            int xx=x*i/Math.max(1,n),zz=z*i/Math.max(1,n);
            String pos=xx+",0,"+zz;
            if(!blocos.containsKey(pos))b(xx,0,zz,raca==Raca.TRITAO?"prismarine":c.piso());
        }
    }
    private void taverna() {
        grupo="taverna";int cx=0,cz=-23;
        limpar(cx,cz,4,8);
        for(int x=-3;x<=3;x++)for(int z=-2;z<=2;z++)for(int y=1;y<=4;y++)
            if(Math.abs(x)==3||Math.abs(z)==2)b(cx+x,y,cz+z,y==2&&Math.abs(x)==3?"glass":c.parede());
        cobertura(cx,cz,3,2,4,acaso(600));
        b(cx,1,cz+2,"air");b(cx,2,cz+2,"air");
        b(cx-2,1,cz-1,"barrel[facing=up]");b(cx-1,1,cz-1,"smoker[facing=south]");
        b(cx+2,1,cz-1,"barrel[facing=up]");
        for(int x:new int[]{-1,1}) {
            b(cx+x,1,cz,"oak_fence");b(cx+x,2,cz,"white_carpet");
            b(cx+x,1,cz+1,"spruce_stairs[facing=north]");
        }
        b(cx+3,1,cz+3,"lectern[facing=south]");
        b(cx-3,1,cz+3,c.suporte());b(cx-3,2,cz+3,c.luz());
        caminho(cx,cz+3);
    }
    private void vigia() {
        grupo="vigia";int cx=27,cz=8,h=9+acaso(700).nextInt(3);
        limpar(cx,cz,3,h+3);
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++) {
            for(int y=1;y<=h;y++)if(Math.abs(x)==2||Math.abs(z)==2)
                b(cx+x,y,cz+z,(y%3==0&&Math.abs(x+z)==1)?"glass":c.suporte());
            b(cx+x,h,cz+z,c.piso());
        }
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)
            if((Math.abs(x)==3||Math.abs(z)==3)&&(x+z)%2==0)b(cx+x,h+1,cz+z,c.parede());
        b(cx,1,cz+2,"air");b(cx,2,cz+2,"air");
        for(int y=1;y<=h;y++)b(cx-1,y,cz-1,"ladder[facing=south]");
        // Opening through the lookout deck for the ladder.
        b(cx-1,h,cz-1,"ladder[facing=south]");
        b(cx,h+1,cz,c.luz());
        caminho(cx,cz+3);
    }
    private void santuario() {
        grupo="santuario";int cx=-30,cz=-27;
        limpar(cx,cz,5,12);
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++) {
            if(Math.abs(x)+Math.abs(z)<=5)b(cx+x,1,cz+z,c.piso());
            if(Math.abs(x)==3&&Math.abs(z)==3)for(int y=2;y<=6;y++)b(cx+x,y,cz+z,c.suporte());
        }
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)if(Math.abs(x)==4||Math.abs(z)==4)b(cx+x,7,cz+z,c.cobertura());
        b(cx,2,cz,c.suporte());b(cx,3,cz,c.detalhe());b(cx,4,cz,c.luz());
        b(cx,2,cz+2,"lectern[facing=south]");
        caminho(cx,cz+5);
    }
    private void planejar() {
        casa(0,0,0,true);
        for(int i=0;i<PlantaAldeia.casasPara(nivel);i++){int[] s=casa(i);casa(s[0],s[1],i,false);caminho(s[0],s[1]+4);}
        grupo="fazenda";int[] f=sitios()[3];
        limpar(f[0],f[1],3,4);
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++) {
            if(raca==Raca.TRITAO){b(f[0]+x,0,f[1]+z,"sand");b(f[0]+x,1,f[1]+z,"water");b(f[0]+x,2,f[1]+z,"water");b(f[0]+x,3,f[1]+z,"water");}
            else {b(f[0]+x,0,f[1]+z,x==0&&z==0?"water":"farmland[moisture=7]");if(x!=0||z!=0)b(f[0]+x,1,f[1]+z,"wheat[age=7]");}
        }
        if(raca==Raca.TRITAO)b(f[0],1,f[1],"kelp[age=0]");
        if(nivel>=2){
            grupo="oficina";limpar(12,-12,3,6);
            for(int x:new int[]{9,15})for(int z:new int[]{-15,-9})for(int y=1;y<=4;y++)b(x,y,z,c.suporte());
            cobertura(12,-12,2,2,4,acaso(400));
            b(11,1,-12,"anvil");b(13,1,-12,"blast_furnace[facing=south]");
            b(12,1,-13,"smithing_table");
        }
        if(nivel>=3){
            grupo="pedreira";
            for(int x=-22;x<=-18;x++)for(int z=15;z<=19;z++)for(int y=-5;y<=0;y++)b(x,y,z,y==-5?"bedrock":(x+z+y)%9==0?"iron_ore":"stone");
            for(int x=-23;x<=-17;x++)for(int z=14;z<=20;z++)if(x==-23||x==-17||z==14||z==20)b(x,1,z,x==-20&&z==14?"oak_fence_gate[facing=north]":"oak_fence");
        }
        if(nivel>=3)taverna();
        if(nivel>=4)vigia();
        if(nivel>=5)santuario();
        if(nivel>=4){
            grupo="marco";int h=5+acaso(500).nextInt(5);
            for(int y=0;y<=h;y++)b(-12,y,-24,y==h?c.detalhe():c.suporte());
            for(int lado:new int[]{-1,1})b(-12+lado,h-1,-24,c.detalhe());
        }
    }
}
