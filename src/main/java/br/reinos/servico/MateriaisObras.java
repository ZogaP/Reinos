package br.reinos.servico;
import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.Regras;
import java.util.*;

/** Um pedido pago uma única vez; materiais e tempo liberam a execução gradual. */
public final class MateriaisObras {
    private final ReinosPlugin p;
    public MateriaisObras(ReinosPlugin p){this.p=p;}
    public static Map<String,Integer> receita(int alvo){return alvo<=1?Map.of("madeira",32,"pedra",16,"comida",16):Regras.recursosParaNivel(alvo);}
    public static Map<String,Integer> faltam(Dados.Reino r,int alvo){Map<String,Integer> falta=new TreeMap<>();receita(alvo).forEach((k,v)->{int n=v-r.estoque.getOrDefault(k,0);if(n>0)falta.put(k,n);});return falta;}
    public static boolean pagarInicial(Dados.Reino r){
        if(r.obraPagaAte>=r.nivel)return false;
        if(!faltam(r,r.nivel).isEmpty())return false;
        receita(r.nivel).forEach((k,v)->r.estoque.merge(k,-v,Integer::sum));r.obraPagaAte=r.nivel;return true;
    }
    public void solicitar(Dados.Reino r,boolean proximo){
        if(r.npc)return;
        if(r.casasConstruidas>0&&p.construtor.temProjeto(r))r.obraPagaAte=Math.max(r.obraPagaAte,r.nivel);
        r.obraAutomatica=true;r.pedidoObra=proximo?r.nivel+1:r.nivel;p.armazem.salvar();processar(r);
    }
    public String estado(Dados.Reino r){
        if(!automatica(r))return "Os jogadores constroem o reino. /reino requisitos mostra o que falta para o próximo nível.";
        if(p.construtor.emObra(r))return "Construindo: "+p.construtor.estado(r);
        if(!r.obraAutomatica)return "Use /reino construir para iniciar o projeto da aldeia.";
        int alvo=r.pedidoObra>0?r.pedidoObra:r.nivel;
        if(r.obraPagaAte>=alvo)return "Projeto pago. "+p.construtor.estado(r)+". Para ampliar: /reino evoluir.";
        String tempo=alvo>r.nivel?"; espera: "+Regras.duracao(Math.max(0,Regras.esperaNecessaria(alvo,p.armazem.maiorNivel())-(p.armazem.agora()-r.nivelDesde))):"";
        return "Projeto "+Regras.nomeNivel(alvo)+"; exige "+receita(alvo)+"; falta entregar "+faltam(r,alvo)+tempo+". /reino depositar";
    }
    public void tique(){for(Dados.Reino r:new ArrayList<>(p.armazem.reinos.values()))if(!r.npc&&r.obraAutomatica)processar(r);}
    /** Aldeia construída sozinha: só reinos NPC, a não ser que o config ligue também para jogadores. */
    public boolean automatica(Dados.Reino r){return r.npc||p.getConfig().getBoolean("construcoes.aldeia-automatica",false);}
    public void processar(Dados.Reino r){
        if(r.aldeiaReal||p.construtor.emObra(r))return;
        if(!automatica(r)){
            // jogadores constroem: o nível sobe um de cada vez, com construções, missão, materiais e tempo
            if(r.pedidoObra<=r.nivel)return;
            if(p.evolucao!=null&&!p.evolucao.liberado(r))return;
            Reinos.R res=p.reinos.evoluir(r);if(!res.ok())return;
            r.obraPagaAte=r.nivel;r.pedidoObra=r.nivel;p.armazem.salvar();
            for(UUID id:r.membros){var pl=p.getServer().getPlayer(id);if(pl!=null)pl.sendMessage(res.msg()+" Território maior: hora de construir o próximo nível (/reino requisitos).");}
            return;
        }
        if(r.obraPagaAte<r.nivel){if(!pagarInicial(r))return;p.armazem.salvar();}
        if(p.construtor.precisaConstruir(r)||!p.construtor.temProjeto(r)){p.construtor.construir(r,null);return;}
        if(r.pedidoObra<=r.nivel)return;
        // evoluir verifica o tempo real e desconta a mesma receita só uma vez.
        Reinos.R resultado=p.reinos.evoluir(r);if(!resultado.ok())return;
        r.obraPagaAte=r.nivel;r.pedidoObra=r.nivel;p.armazem.salvar();
        for(UUID id:r.membros){var pl=p.getServer().getPlayer(id);if(pl!=null)pl.sendMessage(resultado.msg()+" Materiais entregues: a ampliação começou automaticamente.");}
        p.construtor.construir(r,null);
    }
}
