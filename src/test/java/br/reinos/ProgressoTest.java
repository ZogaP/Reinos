package br.reinos;
import br.reinos.modelo.*;
import br.reinos.dados.ProgressoYaml;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProgressoTest {
    @Test void nivelPessoalTemVinteDegrausSemConfundirComXpVanilla(){Progresso a=new Progresso();assertEquals(1,a.nivel());for(int n=2;n<=20;n++){assertTrue(Progresso.limiar(n)>Progresso.limiar(n-1));a.xp=Progresso.limiar(n);assertEquals(n,a.nivel());}assertEquals(4560,a.xp);}
    @Test void descansoTemTetoELoginRepetidoNaoDuplica(){Progresso a=new Progresso();long agora=100*Progresso.HORA;a.saiuEm=agora-100*Progresso.HORA+1;a.entrar(agora);assertEquals(240,a.descanso);a.entrar(agora);assertEquals(240,a.descanso);}
    @Test void descansoBonificaExperienciaDeAcaoSemCriarXpAoEntrar(){Progresso a=new Progresso();a.saiuEm=Progresso.HORA;a.entrar(11*Progresso.HORA);assertEquals(0,a.xp);assertEquals(50,a.descanso);assertEquals(40,a.conceder(20,1));assertEquals(30,a.descanso);}
    @Test void recuperacaoAjudaQuemFicouTresNiveisAtras(){Progresso a=new Progresso();assertEquals(30,a.conceder(20,4));}
    @Test void repeticaoDiminuiEAJanelaNaoViraNaMeiaNoite(){Progresso a=new Progresso();long t=10*Progresso.JANELA;assertEquals(20,a.atividade("mercado",20,1,t));assertEquals(10,a.atividade("mercado",20,1,t+1));assertEquals(5,a.atividade("mercado",20,1,t+2));assertEquals(0,a.atividade("mercado",20,1,t+3));assertEquals(0,a.atividade("mercado",20,1,t+Progresso.JANELA-1));assertEquals(20,a.atividade("mercado",20,1,t+Progresso.JANELA));}
    @Test void atividadeTemTetoMesmoAlternandoFontes(){Progresso a=new Progresso();for(int i=0;i<20;i++)a.atividade("fonte"+i,20,1,100);assertEquals(120,a.xpAtividades);assertEquals(120,a.xp);}
    @Test void missaoNaoPodeSerConcluidaDuasVezes(){Progresso a=new Progresso();assertTrue(a.concluir("origem"));assertFalse(a.concluir("origem"));}
    @Test void talentosRespeitamOrcamentoETrocaDeClassePreservaArvore(){Progresso a=new Progresso();assertFalse(a.treinar(Classe.MAGO,0));a.xp=Progresso.limiar(4);assertTrue(a.treinar(Classe.MAGO,0));assertTrue(a.treinar(Classe.MAGO,1));assertFalse(a.treinar(Classe.MAGO,2));assertEquals(2,a.pontos(Classe.CLERIGO));assertArrayEquals(new int[]{1,1,0},a.arvore(Classe.MAGO));}
    @Test void especializacaoExigeProvaNivelEPonto(){Progresso a=new Progresso();a.xp=Progresso.limiar(10);assertFalse(a.especializar(Classe.MAGO,"disciplina"));a.concluir("prova_MAGO");assertTrue(a.especializar(Classe.MAGO,"disciplina"));assertFalse(a.especializar(Classe.MAGO,"versatilidade"));assertEquals(4,a.pontos(Classe.MAGO));assertEquals(.95,a.recarga(Classe.MAGO),.00001);}
    @Test void tetoDeNivelNaoConsomeDescanso(){Progresso a=new Progresso();a.xp=Progresso.limiar(20);a.descanso=200;assertEquals(0,a.conceder(500,20));assertEquals(200,a.descanso);assertEquals(20,a.nivel());}
    @Test void yamlMantemMissoesTalentosDescansoERecargas() throws Exception {Progresso a=new Progresso();a.xp=Progresso.limiar(10);a.descanso=80;a.recargaRacial=123456;a.saiuEm=123;a.janelaEm=100;a.xpAtividades=50;a.concluir("origem");a.concluir("prova_MAGO");a.locais.add("npc_brennar");a.treinar(Classe.MAGO,0);a.especializar(Classe.MAGO,"disciplina");a.recargasClasse.put("MAGO_1",555L);YamlConfiguration y=new YamlConfiguration();ProgressoYaml.salvar(y.createSection("aventura"),a);YamlConfiguration novo=new YamlConfiguration();novo.loadFromString(y.saveToString());Progresso b=new Progresso();ProgressoYaml.carregar(novo.getConfigurationSection("aventura"),b);assertEquals(a.xp,b.xp);assertEquals(a.descanso,b.descanso);assertEquals(a.concluidas,b.concluidas);assertEquals(a.locais,b.locais);assertEquals(a.recargasClasse,b.recargasClasse);assertArrayEquals(a.arvore(Classe.MAGO),b.arvore(Classe.MAGO));assertEquals("disciplina",b.especializacoes.get("MAGO"));assertEquals(123456,b.recargaRacial);}
}
