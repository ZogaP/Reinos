import br.reinos.modelo.Raca;
import br.reinos.servico.*;
/** Dumps real generated block states; no Paper runtime or plugin packaging. */
class ExportarPlantas {
    public static void main(String[] a) {
        for(var b:PlantaAldeia.desenhar(Raca.valueOf(a[0]),Integer.parseInt(a[1]),VariacaoBase.values()[Integer.parseInt(a[3])],Long.valueOf(a[2]),AmbienteBase.PADRAO,Integer.parseInt(a[4])))
            System.out.println(b.x()+"\t"+b.y()+"\t"+b.z()+"\t"+b.estado()+"\t"+b.grupo());
    }
}
