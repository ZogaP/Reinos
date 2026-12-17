package br.reinos.servico;

import br.reinos.modelo.Raca;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Deterministic vanilla block plans. No world mutation: useful for preview and validation. */
public final class PlantaAldeia {
    public record Bloco(int x, int y, int z, String estado, String grupo) {
        public String pos() { return x + "," + y + "," + z; }
    }
    private final Map<String, Bloco> blocos = new LinkedHashMap<>();
    private final PaletaAldeia p;
    private final int nivel;
    private final VariacaoBase variacao;
    private String grupo = "praca";
    private static final int[][] CASAS = {{-11,-7},{11,-7},{0,-17},{-15,9},{15,9},{0,19},{-16,-19},{16,-19}};

    private PlantaAldeia(Raca r, int nivel, VariacaoBase variacao) { this.p = PaletaAldeia.porRaca(r); this.nivel = Math.max(1,nivel); this.variacao=variacao; }
    public static int casasPara(int nivel) { return Math.min(8,2+Math.max(1,nivel)); }
    public static int[] casa(int i) { return CASAS[Math.floorMod(i,CASAS.length)].clone(); }
    public static List<Bloco> desenhar(Raca r, int nivel) {
        return desenhar(r,nivel,VariacaoBase.TRADICIONAL);
    }
    public static List<Bloco> desenhar(Raca r, int nivel, VariacaoBase variacao) {
        PlantaAldeia a = new PlantaAldeia(r,nivel,variacao==null?VariacaoBase.TRADICIONAL:variacao); a.planejar(); a.blocos.values().removeIf(b -> Math.hypot(b.x(),b.z()) > br.reinos.regras.Regras.raioTerritorio(nivel)); return new ArrayList<>(a.blocos.values());
    }
    public static List<Bloco> desenhar(Raca r,int nivel,VariacaoBase variacao,Long semente) {
        return semente==null?desenhar(r,nivel,variacao):PlantaRacial.desenhar(r,nivel,variacao,semente);
    }
    public static List<Bloco> desenhar(Raca r,int nivel,VariacaoBase variacao,Long semente,AmbienteBase ambiente) {
        return semente==null?desenhar(r,nivel,variacao):PlantaRacial.desenhar(r,nivel,variacao,semente,ambiente);
    }
    public static List<Bloco> desenhar(Raca r,int nivel,VariacaoBase variacao,Long semente,AmbienteBase ambiente,int versao) {
        if(versao>4)throw new IllegalArgumentException("Versão de projeto mais nova que este gerador: "+versao);
        if(semente!=null&&versao==4){if(r!=Raca.HUMANO)throw new IllegalArgumentException("Projeto humano incompatível com a raça");return PlantaHumana.desenhar(nivel,semente,variacao);}
        if(semente!=null&&versao==3)return PlantaComposta.desenhar(r,nivel,variacao,semente,ambiente);
        return semente!=null&&versao==2?PlantaReferencias.desenhar(r,nivel,variacao,semente,ambiente):desenhar(r,nivel,variacao,semente,ambiente);
    }
    public static int versaoNova(Raca r){return r==Raca.HUMANO?4:3;}
    private void b(int x,int y,int z,String s) { Bloco v = new Bloco(x,y,z,s,grupo); blocos.put(v.pos(),v); }
    private void area(int x0,int z0,int lx,int lz,int altura) {
        for(int x=x0;x<x0+lx;x++) for(int z=z0;z<z0+lz;z++) {
            b(x,0,z,p.base());
            for(int y=1;y<=altura;y++) b(x,y,z,"air");
        }
    }
    private void luz(int x,int y,int z,boolean pendente) {
        String s=p.luz(); b(x,y,z,s.endsWith("lantern") && !s.equals("sea_lantern") ? s+"[hanging="+pendente+"]" : s);
    }
    private void teto(int x0,int z0,int lx,int lz,int y0) {
        if(variacao==VariacaoBase.TERRACOS) {
            for(int x=x0-1;x<=x0+lx;x++)for(int z=z0-1;z<=z0+lz;z++) {
                b(x,y0,z,p.laje()+"[type=bottom]");
                if(x==x0-1||x==x0+lx||z==z0-1||z==z0+lz)b(x,y0+1,z,p.base());
            }
            return;
        }
        if(variacao==VariacaoBase.PAVILHOES) {
            for(int dz=-1;dz<=lz;dz++) {
                int y=y0+Math.min(dz+1,lz-dz);
                for(int x=x0-1;x<=x0+lx;x++)
                    b(x,y,z0+dz,dz==lz/2?p.laje()+"[type=bottom]":p.telhado()+"[facing="+(dz<lz/2?"south":"north")+"]");
                if(dz>=0&&dz<lz)for(int yy=y0;yy<y;yy++) {
                    b(x0,yy,z0+dz,p.parede());b(x0+lx-1,yy,z0+dz,p.parede());
                }
            }
            return;
        }
        // A full gable, with solid infill under the slopes and a one-block overhang.
        for(int dx=-1;dx<=lx;dx++) {
            int sobe=Math.min(dx+1,lx-dx);
            int y=y0+sobe;
            for(int z=z0-1;z<=z0+lz;z++) {
                if(dx==lx/2) b(x0+dx,y,z,p.laje()+"[type=bottom]");
                else b(x0+dx,y,z,p.telhado()+"[facing="+(dx<lx/2?"east":"west")+"]");
            }
            if(dx>=0&&dx<lx) for(int yy=y0;yy<y;yy++) {
                b(x0+dx,yy,z0,p.parede()); b(x0+dx,yy,z0+lz-1,p.parede());
            }
        }
    }
    private void porta(int x,int z,String face) {
        b(x,1,z,p.porta()+"[facing="+face+",half=lower]");
        b(x,2,z,p.porta()+"[facing="+face+",half=upper]");
    }
    private void quarto(int cx,int cz,int i) {
        // Local entrance always faces south: the central aisle and bed access remain empty.
        String[] cores={"blue","green","red","cyan","purple","orange","yellow","brown"};
        b(cx+1,1,cz-1,"white_bed[facing=north,part=head]");
        b(cx+1,1,cz,"white_bed[facing=north,part=foot]");
        b(cx-2,1,cz-2,"chest[facing=south]");
        b(cx-1,1,cz-2,"bookshelf");
        b(cx-1,2,cz-2,"potted_fern");
        b(cx+2,1,cz-2,"barrel[facing=up]");
        b(cx-2,1,cz,"spruce_fence"); b(cx-2,2,cz,"white_carpet");
        b(cx-2,1,cz+1,"spruce_stairs[facing=north]");
        b(cx-2,1,cz-1,"spruce_stairs[facing=south]");
        String[] postos={"crafting_table","smoker[facing=west]","fletching_table","loom[facing=west]","stonecutter[facing=west]","cartography_table","lectern[facing=west]","barrel"};
        b(cx+2,1,cz+1,postos[i%postos.length]);
        b(cx,1,cz+1,cores[i%cores.length]+"_carpet");
        b(cx,1,cz+2,cores[i%cores.length]+"_carpet");
    }
    private void casa(int cx,int cz,int i,boolean prefeitura) {
        grupo=prefeitura?"salao":"casa_"+i;
        int lx=prefeitura?(nivel>=5?13:nivel>=3?11:9):7;
        int lz=prefeitura?(nivel>=5?13:9):7;
        int x0=cx-lx/2,z0=cz-lz/2;
        int altura=prefeitura?5:nivel>=4&&i%2==0?8:4;
        area(x0-1,z0-1,lx+2,lz+2,altura+lx/2+3);
        for(int x=x0;x<x0+lx;x++) for(int z=z0;z<z0+lz;z++) b(x,0,z,p.piso());
        for(int y=1;y<=altura;y++) for(int x=x0;x<x0+lx;x++) for(int z=z0;z<z0+lz;z++) {
            if(x!=x0&&x!=x0+lx-1&&z!=z0&&z!=z0+lz-1) continue;
            boolean canto=(x==x0||x==x0+lx-1)&&(z==z0||z==z0+lz-1);
            boolean viga=canto||y==altura;
            boolean janela=(y==2||y==6)&&!canto&&((x-x0)%3==1||(z-z0)%3==1);
            b(x,y,z,viga?p.tronco():janela?p.vidro():y==1&&nivel>=3?p.base():p.parede());
        }
        teto(x0,z0,lx,lz,altura+1);
        porta(cx,z0+lz-1,"south");
        b(cx,altura,cz,p.tronco()); luz(cx,altura-1,cz,true);
        b(cx-2,1,z0+lz,"oak_leaves[persistent=true]");
        b(cx+2,1,z0+lz,"oak_leaves[persistent=true]");
        if(!prefeitura) {
            quarto(cx,cz,i);
            if(altura>=8){
                for(int x=cx-2;x<=cx+2;x++)for(int z=cz-2;z<=cz+2;z++)if(x!=cx-1||z!=cz-2)b(x,4,z,p.piso());
                for(int k=0;k<4;k++)b(cx-1,k+1,cz+1-k,"spruce_stairs[facing=north]");
                b(cx+2,5,cz-2,"bookshelf");b(cx+2,5,cz-1,"barrel[facing=up]");
                luz(cx,3,cz,true);
            }
            if(nivel>=3) {
                // Fireplace: no uncontained fire; smoke is provided by an enclosed smoker.
                b(x0,1,z0,"smoker[facing=east]");
                for(int y=2;y<=altura+3;y++) b(x0,y,z0,"stone_bricks");
                b(x0,altura+4,z0,"stone_brick_wall");
            }
        } else {
            b(0,1,-3,nivel>=4?"gold_block":"spruce_planks");
            b(0,2,-3,"spruce_stairs[facing=south]");
            for(int z=-2;z<=lz/2-1;z++) b(0,1,z,"blue_carpet");
            b(-3,1,-2,"bookshelf"); b(-3,2,-2,"bookshelf");
            b(-3,1,-1,"lectern[facing=east]");
            b(3,1,-2,"chest[facing=west]"); b(3,1,-1,"barrel[facing=up]");
            for(int z=0;z<=2;z++) {
                b(3,1,z,"spruce_fence"); b(3,2,z,"blue_carpet");
                b(2,1,z,"spruce_stairs[facing=east]");
            }
            b(-3,1,2,"bookshelf"); b(-3,2,2,"potted_red_tulip");
            if(nivel>=5) for(int sx:new int[]{-1,1}) torre(sx*8,-3,8);
        }
    }
    private void tenda(int cx,int cz,int i,boolean salao) {
        grupo=salao?"salao":"casa_"+i;
        area(cx-3,cz-3,7,7,7);
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) b(cx+x,0,cz+z,"spruce_planks");
        for(int x=-3;x<=3;x++) for(int z=-3;z<=3;z++) {
            int y=variacao==VariacaoBase.TERRACOS?3:variacao==VariacaoBase.PAVILHOES?5-Math.abs(z):5-Math.abs(x);
            b(cx+x,y,cz+z,variacao==VariacaoBase.TRADICIONAL?"white_wool":variacao==VariacaoBase.PAVILHOES?"cyan_wool":"green_wool");
        }
        for(int z:new int[]{-3,3}) for(int y=1;y<=3;y++) b(cx,y,cz+z,"oak_fence");
        b(cx+1,1,cz-1,"white_bed[facing=north,part=head]");
        b(cx+1,1,cz,"white_bed[facing=north,part=foot]");
        b(cx-1,1,cz-1,"barrel[facing=up]");
        b(cx-2,1,cz+2,"spruce_fence"); luz(cx-2,2,cz+2,false);
        if(salao) { b(cx+1,1,cz-1,"air");b(cx+1,1,cz,"air");b(0,1,-3,"spruce_stairs[facing=south]"); }
    }
    private void caminho(int x,int z) {
        String antes=grupo;grupo="ruas";
        int n=Math.max(Math.abs(x),Math.abs(z));
        for(int i=0;i<=n;i++) {int xx=x*i/Math.max(1,n),zz=z*i/Math.max(1,n);
            for(int dx=0;dx<2;dx++) {
                Bloco atual=blocos.get((xx+dx)+",0,"+zz);
                if(atual==null) b(xx+dx,0,zz,nivel>=3?"cobblestone":"dirt_path");
            }
        }
        grupo=antes;
    }
    private void torre(int cx,int cz,int altura) {
        for(int x=cx-2;x<=cx+2;x++)for(int z=cz-2;z<=cz+2;z++) {
            for(int y=0;y<=altura;y++)b(x,y,z,x==cx-2||x==cx+2||z==cz-2||z==cz+2?p.base():"air");
            if((x+z)%2==0)b(x,altura+1,z,p.base());
        }
    }
    private void muralha() {
        grupo="muralha";int r=nivel>=4?40:29,h=nivel>=4?5:3;
        java.util.Set<String> borda=new java.util.HashSet<>();
        for(int x=-r;x<=r;x++){int z=(int)Math.round(Math.sqrt(r*r-x*x));for(int sinal:new int[]{-1,1})borda.add(x+","+(sinal*z));}
        for(int z=-r;z<=r;z++){int x=(int)Math.round(Math.sqrt(r*r-z*z));for(int sinal:new int[]{-1,1})borda.add((sinal*x)+","+z);}
        for(String ponto:borda){String[] v=ponto.split(",");int x=Integer.parseInt(v[0]),z=Integer.parseInt(v[1]);if(z>r-2&&Math.abs(x)<=2)continue;
            for(int y=0;y<=h;y++)b(x,y,z,p.base());if((x+z)%2==0)b(x,h+1,z,p.base());}
        for(int[] c:new int[][]{{-r,0},{r,0},{0,-r}})torre(c[0],c[1],h+2);
        for(int x:new int[]{-5,5})torre(x,r-1,h+3);
        for(int x=-2;x<=2;x++)b(x,h+2,r-1,p.base());
    }
    private void planejar() {
        if(nivel==1) {
            tenda(0,0,0,true);
            int[][] c={{-9,-7},{9,-7},{0,10}};
            for(int i=0;i<c.length;i++){tenda(c[i][0],c[i][1],i,false);caminho(c[i][0],c[i][1]+4);}
        } else {
            casa(0,0,0,true);
            for(int i=0;i<casasPara(nivel);i++){int[] c=casa(i);casa(c[0],c[1],i,false);caminho(c[0],c[1]+4);}
            grupo="poco";area(-2,8,5,5,6);
            for(int x=-1;x<=1;x++)for(int z=9;z<=11;z++)b(x,1,z,x==0&&z==10?"water":p.base());
            for(int x:new int[]{-2,2}){b(x,1,10,"oak_fence");b(x,2,10,"oak_fence");}
            for(int x=-2;x<=2;x++)for(int z=8;z<=12;z++)b(x,3,z,p.laje());
            grupo="oficina";area(7,4,7,5,7);
            for(int x:new int[]{7,13})for(int z:new int[]{4,8})for(int y=1;y<=3;y++)b(x,y,z,p.tronco());
            teto(7,4,7,5,4);b(9,1,5,"anvil");b(11,1,5,"blast_furnace[facing=south]");b(12,1,5,"smithing_table");
            for(int y=2;y<=7;y++)b(11,y,5,"stone_bricks");b(11,8,5,"stone_brick_wall");
            b(8,1,5,"barrel[facing=up]");b(8,4,7,p.tronco());luz(8,3,7,true);
            if(nivel>=3)muralha();
        }
        // Farms and quarry are scaled and kept inside each stage's territory.
        grupo="fazenda";int fx=nivel==1?7:8,fz=nivel==1?8:18,raio=nivel==1?2:3;
        area(fx-raio-1,fz-raio-1,raio*2+3,raio*2+3,3);
        for(int x=fx-raio;x<=fx+raio;x++)for(int z=fz-raio;z<=fz+raio;z++) {
            b(x,0,z,x==fx&&z==fz?"water":"farmland[moisture=7]");
            if(x!=fx||z!=fz)b(x,1,z,"wheat[age=7]");
        }
        if(nivel>=3) {
            grupo="pedreira";
            for(int x=-22;x<=-18;x++)for(int z=15;z<=19;z++)for(int y=-5;y<=0;y++)b(x,y,z,y==-5?"bedrock":(x+z+y)%9==0?"iron_ore":"stone");
            for(int x=-23;x<=-17;x++)for(int z=14;z<=20;z++)if(x==-23||x==-17||z==14||z==20)b(x,1,z,x==-20&&z==14?"oak_fence_gate[facing=north]":"oak_fence");
        }
    }
}
