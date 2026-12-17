package br.reinos.servico;

import br.reinos.regras.Regras;
import java.util.*;

/** Human v4: an open village foreground and a separate castle skyline. Older plans stay frozen. */
public final class PlantaHumana {
    private record Entrada(int x,int z) { }
    private record Lote(int x,int z,int giro,int largura,boolean sobrado) { }
    private final Map<String,PlantaAldeia.Bloco> blocos=new LinkedHashMap<>();
    private final Set<String> lotes=new HashSet<>();
    private final List<Entrada> entradas=new ArrayList<>();
    private final int nivel;
    private final long seed;
    private String grupo="praca";
    private int cx,cz,giro;
    private PlantaHumana(int n,long s,VariacaoBase v){nivel=Math.max(1,n);seed=s^((v.ordinal()+1)*0x632be59bd9b4e019L);}
    public static List<PlantaAldeia.Bloco> desenhar(int n,long s,VariacaoBase v) {
        var p=new PlantaHumana(n,s,v==null?VariacaoBase.TRADICIONAL:v);p.planejar();p.conectarCercas();return List.copyOf(p.blocos.values());
    }
    private Random rng(int canal){return new Random(Long.rotateLeft(seed*0x9e3779b97f4a7c15L,canal%63)^canal*0xbf58476d1ce4e5b9L);}
    private int[] ponto(int x,int z){return switch(giro){case 1->new int[]{cx-z,cz+x};case 2->new int[]{cx-x,cz-z};case 3->new int[]{cx+z,cz-x};default->new int[]{cx+x,cz+z};};}
    private String estado(String s){String[] faces={"north","east","south","west"};for(int i=0;i<4;i++)if(s.contains("facing="+faces[i]))return s.replace("facing="+faces[i],"facing="+faces[(i+giro)%4]);if(giro%2==1&&s.contains("axis="))return s.contains("axis=x")?s.replace("axis=x","axis=z"):s.replace("axis=z","axis=x");return s;}
    private void b(int x,int y,int z,String s){int[] a=ponto(x,z);if(Math.hypot(a[0],a[1])>Regras.raioTerritorio(nivel))return;var v=new PlantaAldeia.Bloco(a[0],y,a[1],estado(s),grupo);blocos.put(v.pos(),v);}
    private void leve(int x,int y,int z,String s){int[] a=ponto(x,z);if(!blocos.containsKey(a[0]+","+y+","+a[1]))b(x,y,z,s);}
    private void local(String g,int x,int z,int rot){grupo=g;cx=x;cz=z;giro=rot;}
    private void reservar(int x0,int z0,int x1,int z1){for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++){int[] a=ponto(x,z);lotes.add(a[0]+","+a[1]);}}
    private void entrada(int x,int z){int[] a=ponto(x,z);entradas.add(new Entrada(a[0],a[1]));}
    private Lote lote(int i){
        // Three authored street patterns. Each plot stays in place through all five stages.
        int[][][] desenhos={
            {{-9,-6,0},{9,-5,0},{-2,10,2},{-15,9,3},{17,9,1},{-23,-7,3},{24,-2,1},{-16,22,2}},
            {{-10,-4,3},{8,-7,0},{1,10,2},{-15,10,3},{17,7,1},{-23,-8,3},{24,-2,1},{-16,22,2}},
            {{-8,-8,0},{10,-3,1},{-2,10,2},{-16,7,3},{16,12,1},{-23,-9,3},{24,-2,1},{-16,22,2}}
        };
        int[] a=desenhos[rng(90).nextInt(3)][i];
        return new Lote(a[0],a[1],a[2],i<3?3:3+rng(i+31).nextInt(2),i%3==1||i>=3&&rng(i+82).nextBoolean());
    }
    private void piso(int x0,int z0,int x1,int z1,int y,String s){for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)b(x,y,z,s);}
    private void porta(int x,int z,int y){b(x,y+1,z,"oak_door[facing=south,half=lower]");b(x,y+2,z,"oak_door[facing=south,half=upper]");}
    private void janela(int x,int y,int z){b(x,y,z,"glass_pane");b(x,y+1,z,"glass_pane");b(x,y-1,z,"dark_oak_stairs[facing=north,half=top]");}
    private void telhado(int mx,int mz,int rx,int rz,int h){
        // Broad blue surfaces with dark stone ridges and eaves; not a coloured box lid.
        for(int x=-rx-1;x<=rx+1;x++)for(int z=-rz-1;z<=rz+1;z++){
            int y=h+rx+1-Math.abs(x);
            b(mx+x,y,mz+z,x==0?"deepslate_tile_slab[type=bottom]":Math.abs(z)==rz+1||Math.abs(x)==rx+1?"deepslate_tile_stairs[facing="+(x<0?"east":"west")+"]":"blue_wool");
            if(Math.abs(z)==rz&&Math.abs(x)<=rx)for(int yy=h;yy<y;yy++)b(mx+x,yy,mz+z,Math.abs(x)%3==0?"dark_oak_log[axis=y]":"white_terracotta");
        }
    }
    private void volume(int mx,int mz,int rx,int rz,int h,boolean alto){
        piso(mx-rx,mz-rz,mx+rx,mz+rz,0,"stone_bricks");
        for(int x=-rx;x<=rx;x++)for(int z=-rz;z<=rz;z++)for(int y=1;y<=h;y++){
            boolean borda=Math.abs(x)==rx||Math.abs(z)==rz;
            String s=!borda?"air":y==1?"cobblestone":y==4||y==h||Math.abs(x)%3==0&&Math.abs(z)==rz||Math.abs(x)==rx&&Math.abs(z)==rz?"dark_oak_log[axis=y]":"white_terracotta";
            b(mx+x,y,mz+z,s);
        }
        if(alto){
            piso(mx-rx,mz-rz,mx+rx,mz+rz,4,"oak_planks");
            // Jetty and bracketed upper facade give the silhouette depth.
            for(int x=-rx;x<=rx;x++){
                b(mx+x,4,mz+rz+1,"dark_oak_stairs[facing=north,half=top]");
                for(int y=5;y<=h;y++)b(mx+x,y,mz+rz+1,x%3==0||y==h?"dark_oak_log[axis=y]":"white_terracotta");
            }
            piso(mx-rx+1,mz-rz,mx-rx+1,mz,4,"air");
            for(int y=1;y<=4;y++){int z=mz-rz+y-1;b(mx-rx+1,y,z,"oak_stairs[facing=south]");b(mx-rx+1,y+1,z,"air");b(mx-rx+1,y+2,z,"air");}
        }
        for(int x:new int[]{-2,2})if(Math.abs(x)<rx){janela(mx+x,2,mz+rz);if(alto)janela(mx+x,5,mz+rz+1);}
        telhado(mx,mz,rx,rz,h+1);
    }
    private void cama(int i){
        String cor=new String[]{"red","blue","green","cyan","brown","purple","yellow"}[i%7];
        b(1,1,-1,cor+"_bed[facing=north,part=head]");b(1,1,0,cor+"_bed[facing=north,part=foot]");
        b(-1,1,-1,"barrel[facing=up]");b(-1,2,-1,"lantern[hanging=false]");b(-1,1,1,i%2==0?"crafting_table":"loom[facing=south]");
    }
    private void casa(int i){
        Lote l=lote(i);local("casa_"+i,l.x,l.z,l.giro);int rx=l.largura,rz=3;
        reservar(-rx-1,-rz-1,rx+1,rz+1);
        if(nivel==1){
            piso(-2,-3,2,3,0,"spruce_planks");
            for(int x=-2;x<=2;x++)for(int z=-3;z<=3;z++){
                for(int y=1;y<=5;y++)b(x,y,z,"air");
                b(x,5-Math.abs(x),z,"white_wool");
            }
            for(int z:new int[]{-3,3})for(int y=1;y<=4;y++)b(0,y,z,"spruce_fence");
            for(int y=1;y<=3;y++)b(0,y,3,"air");
            b(-2,1,3,"barrel[facing=up]");
        }else{
            int h=l.sobrado?7:4;
            volume(0,0,rx,rz,h,l.sobrado);porta(0,3,0);
            // A projecting entry porch; the balcony sits above the doorway, not in the street.
            piso(-1,4,1,5,0,"stone_bricks");
            if(l.sobrado){porta(0,4,4);for(int x=-2;x<=2;x++){b(x,4,5,"oak_planks");b(x,4,6,"oak_planks");b(x,5,6,"oak_fence");}for(int x:new int[]{-2,2}){b(x,5,5,"oak_fence");b(x,0,5,"stone_bricks");for(int y=1;y<=3;y++)b(x,y,5,"oak_fence");}}
            else{for(int x=-1;x<=1;x++)for(int z=3;z<=4;z++)b(x,4,z,"deepslate_tile_slab[type=bottom]");}
            for(int y=2;y<=h+4;y++)b(-rx,y,-2,"bricks");b(-rx,h+5,-2,"campfire[lit=true]");
            b(2,0,4,"cobblestone");b(2,1,4,"oak_fence");b(2,2,4,"oak_fence");b(2,3,4,"lantern[hanging=false]");
            b(-2,0,4,"cobblestone");b(-2,1,4,"barrel[facing=up]");b(-2,2,4,"potted_red_tulip");
            if(i>=3){ // Lower service wing makes late houses L-shaped, not enlarged copies.
                reservar(-rx-4,-4,-rx,3);
                volume(-rx-2,-1,1,2,3,false);porta(-rx-2,1,0);
                piso(-rx-3,2,-rx-1,3,0,"cobblestone");entrada(-rx-2,4);
            }
        }
        cama(i);entrada(0,5);
    }
    private void praca(){
        local("praca",0,0,0);
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)if(x*x+z*z<=18)b(x,0,z,(x*7+z*3)%5==0?"cobblestone":"dirt_path");
        if(nivel==1){b(0,1,0,"campfire[lit=true]");for(int x:new int[]{-2,2})b(x,1,1,"spruce_stairs[facing="+(x<0?"east":"west")+"]");}
        else{
            local("poco",-2,2,0);reservar(-1,-1,1,1);
            piso(-1,-1,1,1,0,"cobblestone");b(0,0,0,"water");
            for(int x:new int[]{-1,1})for(int y=1;y<=3;y++)b(x,y,0,"oak_fence");
            telhado(0,0,1,1,4);b(0,4,0,"oak_fence");b(0,5,0,"oak_fence");b(0,3,0,"lantern[hanging=true]");
        }
    }
    private void cultivo(){
        local("fazenda",7,8,0);reservar(-2,-3,2,3);
        for(int x=-2;x<=2;x++)for(int z=-3;z<=3;z++){
            b(x,0,z,x==0?"water":"farmland[moisture=7]");if(x!=0)b(x,1,z,"wheat[age=7]");
        }
        for(int x=-3;x<=3;x++)for(int z:new int[]{-4,4})b(x,1,z,x==0?"oak_fence_gate[facing=north]":"oak_fence");
        entrada(0,-5);
    }
    private void oficina(){
        local("oficina",0,-17,0);reservar(-5,-3,5,4);piso(-4,-3,4,3,0,"stone_bricks");
        // Open working yard under a long, low roof, with a solid furnace end.
        for(int x:new int[]{-4,4})for(int z:new int[]{-3,3})for(int y=1;y<=4;y++)b(x,y,z,"stripped_oak_log[axis=y]");
        for(int x=-4;x<=4;x++)for(int y=1;y<=4;y++)b(x,y,-3,y==4?"dark_oak_log[axis=x]":"stone_bricks");
        telhado(0,0,4,3,5);b(-2,1,-2,"blast_furnace[facing=south]");b(0,1,0,"anvil");b(3,1,-2,"smithing_table");
        for(int y=1;y<=10;y++)b(-3,y,-2,"bricks");b(-3,11,-2,"campfire[lit=true]");
        b(3,4,3,"oak_fence");b(3,3,3,"lantern[hanging=true]");piso(-2,4,2,5,0,"cobblestone");entrada(0,5);
    }
    private void taverna(){
        local("taverna",18,-16,0);reservar(-6,-4,5,5);
        volume(0,0,4,3,7,true);volume(-5,-1,1,2,4,false);porta(0,3,0);
        for(int x=-2;x<=2;x++)b(x,1,-2,"barrel[facing=up]");b(-2,2,-2,"lantern[hanging=false]");
        for(int x:new int[]{-2,2}){b(x,1,0,"oak_fence");b(x,2,0,"white_carpet");b(x,1,1,"oak_stairs[facing=north]");}
        // A long awning and corner sign distinguish the public entrance.
        for(int x=-3;x<=3;x++)for(int z=4;z<=5;z++)b(x,4,z,x%2==0?"white_wool":"blue_wool");
        for(int x:new int[]{-3,3})for(int y=1;y<4;y++)b(x,y,5,"oak_fence");
        b(4,4,4,"blue_wall_banner[facing=south]");piso(-3,4,3,6,0,"cobblestone");entrada(0,6);
    }
    private void moinho(){
        local("moinho",-20,-14,0);reservar(-4,-3,4,4);
        volume(0,0,3,3,7,true);porta(0,3,0);
        // Static windmill sails are actual blocks, with a tall asymmetric civic silhouette.
        b(0,9,4,"stripped_oak_log[axis=z]");
        for(int k=-5;k<=5;k++){
            b(k,9+k,5,"oak_fence");b(k,9-k,5,"oak_fence");
            if(Math.abs(k)>=2){b(k,9+k,6,"white_wool");b(k,9-k,6,"white_wool");}
        }
        piso(-1,4,1,5,0,"cobblestone");entrada(0,5);
    }
    private void mercado(){
        for(int k=0;k<2;k++){
            local("mercado_"+k,k==0?-8:6,k==0?3:1,0);reservar(-2,-1,2,1);
            piso(-2,-1,2,1,0,"cobblestone");
            for(int x=-2;x<=2;x++){b(x,1,0,"barrel[facing=up]");for(int z=-1;z<=1;z++)b(x,4,z,x%2==0?"white_wool":"blue_wool");}
            for(int x:new int[]{-2,2})for(int y=1;y<=3;y++)b(x,y,0,"oak_fence");entrada(0,3);
        }
    }
    private void torre(int x,int z,int h,boolean telhada){
        local("castelo",x,z,0);reservar(-3,-3,3,3);
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)if(dx*dx+dz*dz<=11){
            for(int y=0;y<=h;y++)b(dx,y,dz,dx*dx+dz*dz>=5||y==0||y==h?y%5==0?"chiseled_stone_bricks":"stone_bricks":"air");
            if(dx*dx+dz*dz>=7&&(dx+dz)%2==0)b(dx,h+1,dz,"stone_bricks");
        }
        for(int y=1;y<h;y++)b(0,y,-2,"ladder[facing=south]");b(0,h,-2,"air");
        for(int y:new int[]{4,9})if(y<h)for(int dx:new int[]{-3,3})b(dx,y,0,"glass_pane");
        porta(0,3,0);
        if(telhada){
            for(int y=0;y<=6;y++){int r=Math.max(0,4-(y+1)/2);for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++)if(dx*dx+dz*dz<=r*r+1)b(dx,h+2+y,dz,"blue_wool");}
            for(int y=h+8;y<=h+11;y++)b(0,y,0,"oak_fence");b(1,h+10,0,"blue_wool");b(2,h+10,0,"yellow_wool");
        }
    }
    private void castelo(){
        local("castelo",0,-33,0);reservar(-14,-11,14,12);
        // Three-tier raised keep; stage 5 adds side wings, towers and chapel without moving it.
        piso(-8,-7,8,7,0,"stone_bricks");
        for(int y=1;y<=3;y++)piso(-8,-7,8,7,y,"stone_bricks");
        for(int x=-7;x<=7;x++)for(int z=-6;z<=6;z++)for(int y=4;y<=15;y++)b(x,y,z,Math.abs(x)==7||Math.abs(z)==6?y%5==0?"stone_bricks":Math.abs(x)%4==0?"stone_bricks":"smooth_stone":"air");
        piso(-7,-6,7,6,9,"oak_planks");
        for(int x:new int[]{-4,4})for(int y=6;y<=8;y++)b(x,y,6,"blue_stained_glass_pane");
        for(int y=4;y<=8;y++)for(int x=-1;x<=1;x++)b(x,y,6,"air");
        // Hipped stone-edged roof instead of the same half-timbered gable used by houses.
        for(int andar=0;andar<=6;andar++){
            int rx=8-andar,rz=7-andar;
            for(int x=-rx;x<=rx;x++)for(int z=-rz;z<=rz;z++)
                if(Math.abs(x)==rx||Math.abs(z)==rz||andar==6)b(x,16+andar,z,andar==0?"deepslate_tile_slab[type=bottom]":"blue_wool");
        }
        for(int x:new int[]{-2,2})b(x,7,7,"stone_brick_stairs[facing="+(x<0?"east":"west")+",half=top]");
        for(int z=-3;z<=5;z++)b(0,4,z,"red_carpet");
        b(0,4,-4,"stone_bricks");b(0,5,-4,"oak_stairs[facing=south]");b(2,4,-4,"lectern[facing=south]");
        for(int i=0;i<6;i++){b(-5,4+i,-5+i,"stone_brick_stairs[facing=south]");b(-5,5+i,-5+i,"air");b(-5,6+i,-5+i,"air");}
        // A broad staircase with retaining cheeks leads to the entrance terrace.
        for(int i=0;i<4;i++)for(int x=-3;x<=3;x++){
            for(int y=0;y<=3-i;y++)b(x,y,7+i,"stone_bricks");b(x,4-i,7+i,"stone_brick_stairs[facing=north]");
        }
        for(int x:new int[]{-5,5}){b(x,5,7,"blue_wall_banner[facing=south]");b(x,4,8,"lantern[hanging=false]");}
        piso(-2,11,2,13,0,"stone_bricks");entrada(0,13);
        torre(-10,-38,14,nivel>=5);torre(10,-38,14,nivel>=5);
        torre(-10,-27,11,nivel>=5);torre(10,-27,11,nivel>=5);
        if(nivel>=5){
            local("santuario",19,-34,0);reservar(-4,-6,4,6);
            volume(0,0,3,5,10,false);porta(0,5,0);
            for(int y=3;y<=8;y++)for(int x=-1;x<=1;x++)b(x,y,5,"blue_stained_glass_pane");
            porta(0,5,0);b(0,1,-3,"lectern[facing=south]");b(0,2,-4,"sea_lantern");piso(-1,6,1,7,0,"stone_bricks");entrada(0,7);
        }
    }
    private void defesas(){
        local("defesas",0,0,0);
        int[][] v={{-27,-29},{-17,-44},{17,-44},{28,-29},{28,19},{16,28},{-17,28},{-28,15}};
        for(int j=0;j<v.length;j++){
            int[] a=v[j],c=v[(j+1)%v.length];int passos=Math.max(Math.abs(c[0]-a[0]),Math.abs(c[1]-a[1]));
            for(int i=0;i<=passos;i++){
                int x=(int)Math.round(a[0]+(c[0]-a[0])*(double)i/passos),z=(int)Math.round(a[1]+(c[1]-a[1])*(double)i/passos);
                if(z>=27&&Math.abs(x)<=3)continue;
                for(int y=0;y<=4;y++)b(x,y,z,y==0?"mossy_stone_bricks":"stone_bricks");
                if(i%2==0)b(x,5,z,"stone_brick_wall");
            }
        }
        for(int x:new int[]{-5,5}){torre(x,27,8,false);local("defesas",0,0,0);}
        for(int x=-3;x<=3;x++)b(x,6,28,"stone_bricks");
        entrada(0,29);
    }
    private void caminhos(){
        local("ruas",0,0,0);
        for(var alvo:entradas){
            String inicio="0,4",fim=alvo.x+","+alvo.z;var fila=new ArrayDeque<String>();var antes=new HashMap<String,String>();fila.add(inicio);antes.put(inicio,null);
            int[][] direcoes=rng(450).nextBoolean()?new int[][]{{0,1},{1,0},{0,-1},{-1,0}}:new int[][]{{1,0},{0,1},{-1,0},{0,-1}};
            while(!fila.isEmpty()&&!antes.containsKey(fim)){
                String a=fila.removeFirst();String[] v=a.split(",");int x=Integer.parseInt(v[0]),z=Integer.parseInt(v[1]);
                for(int[] d:direcoes){int xx=x+d[0],zz=z+d[1];String k=xx+","+zz;if(Math.hypot(xx,zz)>Regras.raioTerritorio(nivel)||antes.containsKey(k)||lotes.contains(k)&&!k.equals(fim))continue;antes.put(k,a);fila.add(k);}
            }
            if(!antes.containsKey(fim))continue;
            for(String a=fim;a!=null;a=antes.get(a)){
                String[] v=a.split(",");int x=Integer.parseInt(v[0]),z=Integer.parseInt(v[1]);
                for(int[] d:new int[][]{{0,0},{1,0},{-1,0},{0,1},{0,-1}})if(!lotes.contains((x+d[0])+","+(z+d[1])))leve(x+d[0],0,z+d[1],(x+z)%7==0?"cobblestone":"dirt_path");
            }
        }
    }
    private void conectarCercas(){
        for(var b:new ArrayList<>(blocos.values()))if(b.estado().endsWith("_fence")){
            StringBuilder s=new StringBuilder(b.estado()).append('[');
            String[] faces={"east","west","south","north"};int[][] d={{1,0},{-1,0},{0,1},{0,-1}};
            for(int i=0;i<4;i++){
                var vizinho=blocos.get((b.x()+d[i][0])+","+b.y()+","+(b.z()+d[i][1]));
                String n=vizinho==null?"air":vizinho.estado();
                boolean liga=n.contains("_fence")||n.contains("_log")||n.contains("_planks")||n.contains("terracotta")||n.equals("stone_bricks");
                if(i>0)s.append(',');s.append(faces[i]).append('=').append(liga);
            }
            blocos.put(b.pos(),new PlantaAldeia.Bloco(b.x(),b.y(),b.z(),s.append(']').toString(),b.grupo()));
        }
    }
    private void planejar(){
        for(int i=0;i<PlantaAldeia.casasPara(nivel);i++)casa(i);
        praca();cultivo();
        if(nivel>=2)oficina();
        if(nivel>=3){taverna();moinho();mercado();}
        if(nivel>=4){castelo();defesas();}
        caminhos();
    }
}
