package br.reinos;

import br.reinos.modelo.Classe;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.Ampliacao;
import br.reinos.regras.Intriga;
import br.reinos.regras.Mundo;
import br.reinos.regras.Regras;
import br.reinos.servico.Diplomacia;
import br.reinos.servico.Intrigas;
import br.reinos.servico.Reinos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.command.CommandSender;

public final class AutoTeste {
   private final ReinosPlugin p;
   private int ok;
   private int falhas;
   private CommandSender s;

   public AutoTeste(ReinosPlugin p) {
      this.p = p;
   }

   private void checar(String nome, boolean cond) {
      if (cond) {
         this.ok++;
         this.s.sendMessage("  [OK] " + nome);
      } else {
         this.falhas++;
         this.s.sendMessage("  [FALHOU] " + nome);
      }
   }

   private boolean simularAmpliacao(Reinos reinos, Dados.Reino reino) {
      reinos.recolherParaEstoque(reino);
      if (!Ampliacao.iniciar(reino)) {
         return false;
      } else {
         Ampliacao.trabalhar(reino, Ampliacao.trabalhoNecessario(reino.nivel + 1));
         return reinos.evoluir(reino).ok();
      }
   }

   private void avancar(double dias) {
      this.p.armazem.deslocamento += (long)(dias * 8.64E7);
   }

   public void rodar(CommandSender s) {
      this.s = s;
      long deslocOriginal = this.p.armazem.deslocamento;
      HashMap<UUID, Dados.Jogador> jogOrig = new HashMap<>(this.p.armazem.jogadores);
      LinkedHashMap<String, Dados.Reino> reiOrig = new LinkedHashMap<>(this.p.armazem.reinos);
      ArrayList<Dados.Casamento> casOrig = new ArrayList<>(this.p.armazem.casamentos);
      HashMap<String, Dados.Tratado> traOrig = new HashMap<>(this.p.armazem.tratados);
      ArrayList<Dados.Espiao> espOrig = new ArrayList<>(this.p.armazem.espioes);
      s.sendMessage("=== REINOS autoteste ===");

      try {
         this.cenario();
      } catch (Exception var13) {
         this.falhas++;
         s.sendMessage("  [ERRO] " + var13);
         this.p.getLogger().log(Level.SEVERE, "autoteste", (Throwable)var13);
      } finally {
         this.p.intrigas.capitaoAtivo = true;
         this.p.armazem.deslocamento = deslocOriginal;
         this.p.armazem.jogadores.clear();
         this.p.armazem.jogadores.putAll(jogOrig);
         this.p.armazem.reinos.clear();
         this.p.armazem.reinos.putAll(reiOrig);
         this.p.armazem.casamentos.clear();
         this.p.armazem.casamentos.addAll(casOrig);
         this.p.armazem.tratados.clear();
         this.p.armazem.tratados.putAll(traOrig);
         this.p.armazem.espioes.clear();
         this.p.armazem.espioes.addAll(espOrig);
      }

      s.sendMessage("=== Resultado: " + this.ok + " ok, " + this.falhas + " falhas ===");
   }

   private void cenario() {
      Reinos rs = this.p.reinos;
      UUID ana = UUID.randomUUID();
      UUID bia = UUID.randomUUID();
      UUID caio = UUID.randomUUID();
      Dados.Jogador ja = this.p.armazem.jogador(ana, "Ana");
      ja.raca = Raca.ANAO;
      ja.sexo = 'F';
      ja.classe = Classe.ENGENHEIRO;
      Dados.Jogador jb = this.p.armazem.jogador(bia, "Bia");
      jb.raca = Raca.ELFO;
      jb.sexo = 'F';
      jb.classe = Classe.ARQUEIRO;
      Dados.Jogador jc = this.p.armazem.jogador(caio, "Caio");
      jc.raca = Raca.ORC;
      jc.classe = Classe.GUERREIRO;
      this.s.sendMessage("Reinos:");
      this.checar("Ana funda Pedraforte", rs.fundar(ana, "Ana", "Pedraforte", "teste", 0, 64, 0).ok());
      this.checar("Bia funda Folhaverde longe dali", rs.fundar(bia, "Bia", "Folhaverde", "teste", 1000, 64, 0).ok());
      this.checar("Caio não pode fundar colado em Pedraforte", !rs.fundar(caio, "Caio", "Colado", "teste", 10, 64, 10).ok());
      Dados.Reino pf = this.p.armazem.reinos.get("pedraforte");
      Dados.Reino fv = this.p.armazem.reinos.get("folhaverde");
      this.checar("Acampamento começa com 3 cidadãos", pf.cidadaos() == 3);
      this.checar("Materiais e calendário não pulam a obra dos cidadãos", !rs.evoluir(pf).ok());
      this.avancar(3.0);
      rs.recolherParaEstoque(pf);
      this.checar("Cidadãos produziram madeira offline (≥128)", pf.estoque.getOrDefault("madeira", 0) >= 128);
      this.checar("Pedraforte vira Vila com obra simulada", this.simularAmpliacao(rs, pf) && pf.nivel == 2);
      this.checar("Vila tem 6 cidadãos", pf.cidadaos() == 6);
      this.s.sendMessage("Recuperação de quem ficou pra trás:");
      rs.depositar(pf, "pedra", 1000);
      rs.depositar(pf, "ferro", 200);
      this.avancar(5.0);
      this.checar("Pedraforte vira Cidade", this.simularAmpliacao(rs, pf) && pf.nivel == 3);
      this.avancar(7.0);
      this.checar("Pedraforte vira Fortaleza", this.simularAmpliacao(rs, pf) && pf.nivel == 4);
      rs.recolherParaEstoque(fv);
      this.checar("Folhaverde vira Vila", this.simularAmpliacao(rs, fv));
      rs.depositar(fv, "pedra", 300);
      rs.depositar(fv, "ferro", 40);
      this.avancar(2.6);
      this.checar("Folhaverde vira Cidade com obra simulada", this.simularAmpliacao(rs, fv) && fv.nivel == 3);
      this.s.sendMessage("Casamento entre jogadores:");
      this.checar("Ana pede Bia em casamento", rs.pedir(ana, bia).ok());
      this.checar("Bia aceita", rs.aceitar(bia).ok());
      this.checar("Pedraforte e Folhaverde viram aliados", rs.aliados(pf, fv));
      this.checar("Caio não pode pedir uma pessoa casada", !rs.pedir(caio, ana).ok());
      this.checar("Sem herdeiro no mesmo dia", !rs.herdeiro(ana).ok());
      this.avancar(2.0);
      this.checar("Herdeiro nasce após 2 dias de casamento", rs.herdeiro(ana).ok());
      Dados.Casamento c = this.p.armazem.casamentoDe(ana);
      Dados.Herdeiro h = c.herdeiros.get(0);
      this.checar("Herdeiro tem raça de um dos pais (" + h.raca() + ")", h.raca() == Raca.ANAO || h.raca() == Raca.ELFO);
      this.checar("Segundo herdeiro tem espera de 7 dias", !rs.herdeiro(bia).ok());
      this.avancar(14.0);
      this.checar("Herdeiro vira adulto em 14 dias", Regras.faseVida(h.nascido(), this.p.armazem.agora()) == Regras.FaseVida.ADULTO);
      ja.ultimoLogin = this.p.armazem.agora() - 950400000L;
      this.checar("Com Ana ausente há 11 dias, o herdeiro vira regente", h.nome().equals(rs.regente(pf)));
      this.s.sendMessage("Divórcio e casamento arranjado:");
      this.checar("Divórcio", rs.divorciar(bia).ok());
      this.checar("Aliança acaba no divórcio", !rs.aliados(pf, fv));
      this.checar("Espera de 3 dias para casar de novo", !rs.casarComNobre(ana).ok());
      this.avancar(3.0);
      this.checar("Casamento arranjado com nobre NPC (reino Cidade+)", rs.casarComNobre(ana).ok());
      this.checar("Caio sem reino não pode casamento arranjado", !rs.casarComNobre(caio).ok());
      this.economiaEDiplomacia(pf, fv, ana, bia);
      this.intrigas(pf, fv, ana, bia);
      this.s.sendMessage("Persistência:");
      this.p.armazem.salvar();
      int antes = this.p.armazem.reinos.size();
      this.p.armazem.carregar();
      this.checar(
         "Salvar e recarregar mantém os reinos (" + antes + ")", this.p.armazem.reinos.size() == antes && this.p.armazem.reinos.get("pedraforte").nivel == 4
      );
      this.checar("Casamento com nobre persiste", this.p.armazem.casamentoDe(ana) != null && this.p.armazem.casamentoDe(ana).nobreNpc != null);
      this.checar(
         "Reputação, tesouro e tratados persistem",
         this.p.armazem.reinos.get("t_mercadores") != null
            && this.p.armazem.reinos.get("t_mercadores").reputacao.containsKey("pedraforte")
            && this.p.armazem.relacao("pedraforte", "t_mercadores") == Mundo.Relacao.ALIANCA
      );
   }

   private void intrigas(Dados.Reino pf, Dados.Reino fv, UUID ana, UUID bia) {
      Intrigas it = this.p.intrigas;
      Class<Intriga> I = Intriga.class;
      this.s.sendMessage("Povo e lealdade:");
      pf.estoque.put("comida", 1000);
      pf.taxa = 1.0;
      pf.lealdade = 70;
      pf.festaAte = 0L;
      pf.raidPerdidaEm = 0L;
      pf.raidVencidaEm = 0L;
      pf.ultimaLealdade = this.p.armazem.agora();
      pf.ultimoConsumo = this.p.armazem.agora();
      this.p.reinos.produzir(pf);
      pf.producao.put("comida", 0.0);
      double colhe = Regras.producao(pf.nivel, pf.cidadaos(), 0L, 86400000L).getOrDefault("comida", 0.0);
      this.avancar(1.0);
      it.povo(pf);
      double sobrou = pf.producao.getOrDefault("comida", 0.0);
      this.checar(
         "Cidadãos comem 1 por dia, primeiro da colheita não recolhida (colheram "
            + Math.round(colhe)
            + ", sobrou "
            + Math.round(sobrou)
            + ", "
            + pf.cidadaos()
            + " cidadãos; estoque intacto)",
         Math.abs(colhe - sobrou - pf.cidadaos()) < 1.01 && pf.estoque.get("comida") == 1000
      );
      pf.producao.put("comida", 0.0);
      pf.ultimoConsumo = this.p.armazem.agora();
      pf.ultimaProducao = this.p.armazem.agora() + 2592000000L;
      pf.estoque.put("comida", 1000);
      this.avancar(10.0);
      it.povo(pf);
      this.checar(
         "Ausente por 10 dias: o povo só come 2 dias do estoque (" + (1000 - pf.estoque.get("comida")) + "; mesmo teto offline da produção)",
         1000 - pf.estoque.get("comida") == 2 * pf.cidadaos()
      );
      pf.ultimaProducao = this.p.armazem.agora();
      this.checar("Impostos 2,0x: o povo tende a ficar revoltado (" + it.taxa(pf, 2.0).msg() + ")", it.alvoLealdade(pf) < 40);
      this.avancar(3.0);
      it.povo(pf);
      this.checar("Três dias de imposto alto derrubam a lealdade (" + pf.lealdade + ")", pf.lealdade < 45);
      it.taxa(pf, 0.5);
      pf.tesouro += 500.0;
      int antesFesta = pf.lealdade;
      this.checar("Festa custa comida e coroas", it.festa(pf).ok());
      this.avancar(3.0);
      it.povo(pf);
      this.checar("Imposto baixo + festa: lealdade sobe 10/dia (" + antesFesta + " → " + pf.lealdade + ")", pf.lealdade >= antesFesta + 29);
      pf.estoque.put("comida", 0);
      pf.producao.put("comida", 0.0);
      this.checar("Sem comida o povo fica revoltado (tende a " + it.alvoLealdade(pf) + ")", it.alvoLealdade(pf) < 60);
      pf.estoque.put("comida", 2000);
      pf.taxa = 1.0;
      this.s.sendMessage("Espiões:");
      this.p.armazem.espioes.clear();
      Dados.Jogador jb = this.p.armazem.jogadores.get(bia);
      jb.coroas = 10.0;
      this.checar("Espião custa coroas (Bia sem dinheiro não manda)", !it.enviarEspiao(bia, fv, pf, jb.classe).ok());
      jb.coroas = 500.0;
      jb.classe = Classe.LADINO;
      double antes = jb.coroas;
      this.checar(
         "Bia (Ladina) manda um espião para Pedraforte pela metade do preço", it.enviarEspiao(bia, fv, pf, jb.classe).ok() && antes - jb.coroas == 50.0
      );
      this.checar("No começo o espião ainda está a caminho", it.ativos(pf) == 0L);
      pf.protecaoEspioesAte = 0L;
      it.capitaoAtivo = false;
      Runnable soFolha = () -> this.p.armazem.espioes.removeIf(x -> x.alvo.equals(pf.id) && !x.origem.equals(fv.id));
      this.avancar(1.1);
      it.tique();
      soFolha.run();
      this.checar("Depois de 1 dia ele chega disfarçado", it.ativos(pf) == 1L);
      HashMap<String, Integer> estoqueAntes = new HashMap<>(pf.estoque);
      int lealAntes = pf.lealdade;
      int rumoresAntes = pf.rumores.size();
      this.avancar(2.1);
      List<Intrigas.Aviso> av = it.tique();
      soFolha.run();
      Dados.Espiao e = this.p.armazem.espioesEm(pf.id).get(0);
      this.checar(
         "Depois do disfarce (2 dias) ele age: "
            + av.stream().filter(x -> pf.id.equals(x.reino()) || fv.id.equals(x.reino())).map(x -> x.texto()).findFirst().orElse("-"),
         e.acoes == 1
      );
      this.checar(
         "A ação teve efeito (estoque, lealdade ou relatório para Folhaverde)",
         !estoqueAntes.equals(pf.estoque) || pf.lealdade < lealAntes || !fv.rumores.isEmpty()
      );
      this.checar("Pistas e rumores aparecem para Pedraforte", pf.rumores.size() > rumoresAntes);
      this.checar("Depois de uma traição o reino fica 3 dias protegido", pf.protecaoEspioesAte > this.p.armazem.agora() + 172800000L);
      this.avancar(1.0);
      it.tique();
      soFolha.run();
      this.checar("Na proteção o espião não age de novo", e.acoes == 1);
      String achado = it.encontrar(ana, pf);
      this.checar("Investigação acha o espião de Folhaverde", achado != null && achado.equals(e.id));
      this.checar("Soberana decide: agente duplo", it.decidir(ana, pf, "duplo").ok());
      Dados.Espiao duplo = this.p.armazem.espioes.stream().filter(x -> x.duplo).findFirst().orElse(null);
      this.checar("Agora há um agente duplo de Pedraforte dentro de Folhaverde", duplo != null && duplo.origem.equals(pf.id) && duplo.alvo.equals(fv.id));
      this.checar("Folhaverde recebeu informação falsa", fv.rumores.stream().anyMatch(x -> x.texto().contains("tesouro vazio")));
      this.checar("Pedraforte não tem mais espião inimigo", this.p.armazem.espioesEm(pf.id).isEmpty());
      it.capitaoAtivo = true;
      Dados.Reino pequeno = new Dados.Reino("t_pequeno", "Pequeno");
      pequeno.nivel = 1;
      this.p.armazem.reinos.put(pequeno.id, pequeno);
      this.p.armazem.jogador(ana, "Ana").coroas = 500.0;
      this.checar("Reino grande (" + Regras.nomeNivel(pf.nivel) + ") não pode espionar um Acampamento", !it.enviarEspiao(ana, pf, pequeno, null).ok());
      this.p.armazem.reinos.remove(pequeno.id);
      this.s.sendMessage("Traidores e espiões NPC:");
      this.p.armazem.espioes.clear();
      Dados.Reino orcs = this.p.armazem.reinos.get("t_conquista");
      this.p.armazem.tratados.put(Dados.chave(orcs.id, pf.id), new Dados.Tratado());
      this.p.armazem.tratado(orcs.id, pf.id).relacao = Mundo.Relacao.GUERRA;
      pf.lealdade = 0;
      pf.taxa = 2.0;
      pf.estoque.put("comida", 0);
      pf.producao.put("comida", 0.0);
      pf.ultimaProducao = this.p.armazem.agora() + 8640000000L;
      pf.ultimaIntriga = this.p.armazem.agora();
      pf.protecaoEspioesAte = 0L;
      this.avancar(20.0);
      it.tique();
      boolean traiu = this.p.armazem.espioesEm(pf.id).stream().anyMatch(x -> this.p.armazem.relacao(x.origem, pf.id) == Mundo.Relacao.GUERRA);
      this.checar(
         "Em guerra e com o povo revoltado, surgem espiões/traidores dos inimigos em Pedraforte (" + this.p.armazem.espioesEm(pf.id).size() + ")", traiu
      );
      pf.estoque.put("comida", 2000);
      pf.taxa = 1.0;
      pf.lealdade = 70;
      this.p.armazem.espioes.clear();
      this.s.sendMessage("Casos secretos e bastardos:");
      Dados.Casamento c = this.p.armazem.casamentoDe(ana);
      Dados.Reino merc = this.p.armazem.reinos.get("t_mercadores");
      this.checar("Sem ligar as intrigas, não há caso", !it.iniciarCaso(ana, merc).ok());
      c.intrigasA = true;
      int repAntes = this.p.diplomacia.rep(merc, pf);
      this.checar("Com intrigas ligadas, Ana começa um caso com nobre dos Mercadores", it.iniciarCaso(ana, merc).ok() && c.casoDe != null);
      this.checar("Só um caso por vez", !it.iniciarCaso(ana, merc).ok());
      this.avancar(2.0);
      List<Intrigas.Aviso> avs0 = it.tique();
      this.checar(
         "O caso melhora a reputação com o reino do amante (" + repAntes + " → " + this.p.diplomacia.rep(merc, pf) + ")",
         this.p.diplomacia.rep(merc, pf) > repAntes || c.casoDe == null
      );
      int lealCaso = pf.lealdade;
      boolean escandalo = avs0.stream().anyMatch(x -> x.texto().contains("ESCÂNDALO"));
      boolean bastardo = false;

      for (int k = 0; k < 30 && c.casoDe != null; k++) {
         this.avancar(2.0);
         List<Intrigas.Aviso> avs = it.tique();
         if (avs.stream().anyMatch(x -> x.texto().contains("ESCÂNDALO"))) {
            escandalo = true;
         }
      }

      bastardo = c.herdeiros.stream().anyMatch(h -> h.bastardo());
      this.checar("Com o tempo o caso termina em escândalo (público) ou continua com bastardo nascido", escandalo || bastardo);
      if (!bastardo) {
         c.herdeiros.add(new Dados.Herdeiro("Bastian Teste", Raca.ANAO, "teste", this.p.armazem.agora(), 'M', true, merc.id));
      }

      Dados.Herdeiro b = c.herdeiros.stream().filter(Dados.Herdeiro::bastardo).findFirst().get();
      pf.tesouro += 1000.0;
      this.checar(
         "Legitimar o bastardo custa 300 coroas e ele entra na sucessão",
         it.legitimar(ana, b.nome()).ok() && c.herdeiros.stream().noneMatch(h -> h.nome().equals(b.nome()) && h.bastardo())
      );
      c.herdeiros.add(new Dados.Herdeiro("Brisa Pretendente", Raca.ANAO, "teste", this.p.armazem.agora() - 1728000000L, 'F', true, merc.id));
      merc.reputacao.put(pf.id, -30);
      this.p.armazem.tratados.remove(Dados.chave(merc.id, pf.id));
      List<Intrigas.Aviso> avc = it.tique();
      this.checar(
         "Bastarda adulta não legitimada: os Mercadores declaram guerra em nome dela",
         this.p.armazem.relacao(merc.id, pf.id) == Mundo.Relacao.GUERRA && avc.stream().anyMatch(x -> x.texto().contains("reivindica o trono"))
      );
      this.p.armazem.tratados.remove(Dados.chave(merc.id, pf.id));
      this.p.armazem.tratado(merc.id, pf.id).relacao = Mundo.Relacao.ALIANCA;
      c.casoDe = null;
   }

   private void economiaEDiplomacia(Dados.Reino pf, Dados.Reino fv, UUID ana, UUID bia) {
      Diplomacia d = this.p.diplomacia;
      Class<Mundo.Personalidade> P = Mundo.Personalidade.class;
      this.s.sendMessage("Economia:");
      double t0 = pf.tesouro;
      this.p.reinos.produzir(pf);
      double t1 = pf.tesouro;
      this.avancar(1.0);
      this.p.reinos.produzir(pf);
      this.checar("Impostos dos cidadãos caem no tesouro com o tempo (+" + Diplomacia.fmt(pf.tesouro - t1) + " em 1 dia)", pf.tesouro > t1);
      Dados.Reino merc = d.criarNpc("T_Mercadores", Raca.ANAO, Mundo.Personalidade.MERCADOR, "teste", 5000, 64, 0);
      Dados.Reino exp = d.criarNpc("T_Conquista", Raca.ORC, Mundo.Personalidade.EXPANSIONISTA, "teste", -5000, 64, 0);
      Dados.Reino bar = d.criarNpc("T_Barbaros", Raca.GOBLIN, Mundo.Personalidade.BARBARO, "teste", 0, 64, 5000);
      this.checar("Bárbaros já nascem em guerra com todo mundo", d.relacao(bar, pf) == Mundo.Relacao.GUERRA);
      this.checar("Anões mercadores gostam de um reino anão (reputação inicial " + d.rep(merc, pf) + ")", d.rep(merc, pf) == 30);
      this.checar("Orcs desconfiam de um reino élfico (reputação inicial " + d.rep(exp, fv) + ")", d.rep(exp, fv) < 0);
      pf.estoque.put("ferro", 400);
      double tes = pf.tesouro;
      Reinos.R v1 = d.venderDoEstoque(pf, merc, "ferro", 100);
      double ganho1 = pf.tesouro - tes;
      tes = pf.tesouro;
      Reinos.R v2 = d.venderDoEstoque(pf, merc, "ferro", 100);
      double ganho2 = pf.tesouro - tes;
      this.checar("Venda de 100 ferro rende coroas (" + Diplomacia.fmt(ganho1) + ")", v1.ok() && ganho1 > 500.0);
      this.checar("Segunda venda seguida rende menos: mercado saturado (" + Diplomacia.fmt(ganho2) + ")", v2.ok() && ganho2 < ganho1);
      double cotAgora = d.cotacaoVenda(merc, pf, "ferro");
      this.avancar(2.0);
      double cotDepois = d.cotacaoVenda(merc, pf, "ferro");
      this.checar(
         "Dois dias depois o preço do ferro se recuperou (" + Diplomacia.fmt(cotAgora) + " → " + Diplomacia.fmt(cotDepois) + ")", cotDepois > cotAgora * 1.5
      );
      this.checar("Bárbaros não compram nada", !d.venderDoEstoque(pf, bar, "ferro", 10).ok());
      this.checar("Não vende mais do que tem no estoque", !d.venderDoEstoque(pf, merc, "diamante", 1).ok());
      double compra = d.custoCompra(merc, pf, "diamante", 1);
      this.checar("Comprar diamante custa mais do que vender (" + Diplomacia.fmt(compra) + " coroas)", compra > d.cotacaoVenda(merc, pf, "diamante"));
      this.checar("Compra entra no estoque e sai do tesouro", d.comprarParaEstoque(pf, merc, "diamante", 1).ok() && pf.estoque.getOrDefault("diamante", 0) >= 1);
      this.s.sendMessage("Diplomacia com NPC:");
      int r0 = d.rep(merc, pf);
      pf.tesouro += 1000.0;
      this.checar("Presente de 200 coroas sobe a reputação", d.presente(pf, merc, 200).ok() && d.rep(merc, pf) > r0);
      pf.estoque.merge(merc.missaoCat, merc.missaoQtd, Integer::sum);
      int r1 = d.rep(merc, pf);
      this.checar("Cumprir missão: +15 reputação e recompensa", d.cumprirMissao(pf, merc).ok() && d.rep(merc, pf) == Math.min(100, r1 + 15));

      while (d.rep(merc, pf) < 60) {
         d.presente(pf, merc, 400);
      }

      this.checar("Com reputação 60+, os mercadores aceitam aliança", d.pedirAliancaNpc(pf, merc).ok());
      this.checar("Aliança com NPC conta como aliados", this.p.reinos.aliados(pf, merc));
      this.checar("Bárbaros recusam aliança sempre", !d.pedirAliancaNpc(pf, bar).ok());
      this.checar("Paz com bárbaros sem tributo é recusada", !d.pedirPazNpc(pf, bar, false).ok());
      this.checar("Paz com bárbaros pagando tributo", d.pedirPazNpc(pf, bar, true).ok() && d.relacao(pf, bar) == Mundo.Relacao.TREGUA);
      this.checar("Durante a trégua não dá para declarar guerra", !d.declararGuerra(pf, bar).ok());
      this.s.sendMessage("IA dos reinos NPC:");
      exp.reputacao.put(fv.id, -40);
      exp.fundadoEm = this.p.armazem.agora() - 1728000000L;
      List<Diplomacia.Evento> ev = d.tique(Set.of());
      this.checar("Reinos NPC crescem sozinhos com o tempo (orcs nível " + exp.nivel + ")", exp.nivel >= 3);
      this.checar(
         "Expansionista forte declara guerra a quem não gosta",
         d.relacao(exp, fv) == Mundo.Relacao.GUERRA && ev.stream().anyMatch(e -> e.texto().contains("declarou guerra a " + fv.nome))
      );
      this.checar("Sem defensor online, ninguém sofre raid", ev.stream().noneMatch(e -> e.raidNpc() != null));
      this.avancar(3.1);
      List<Diplomacia.Evento> ev2 = d.tique(Set.of(fv.id, pf.id));
      this.checar("Trégua com os bárbaros venceu e eles voltaram à guerra", d.relacao(pf, bar) == Mundo.Relacao.GUERRA);
      this.checar("Com defensores online e dias de guerra, raids são marcadas", ev2.stream().anyMatch(e -> e.raidNpc() != null));
      int antesMerc = d.rep(merc, pf);
      pf.nivel = 6;
      Dados.Reino terceiro = new Dados.Reino("t_terceiro", "Terceiro");
      terceiro.nivel = 2;
      this.p.armazem.reinos.put(terceiro.id, terceiro);
      this.avancar(5.0);
      d.tique(Set.of());
      this.checar("Quem dispara na frente perde reputação com os NPC (" + antesMerc + " → " + d.rep(merc, pf) + ")", d.rep(merc, pf) < antesMerc - 10);
      pf.nivel = 4;
      this.p.armazem.reinos.remove(terceiro.id);
      this.s.sendMessage("Diplomacia entre jogadores:");
      this.checar("Folhaverde propõe aliança a Pedraforte", d.propor(fv, pf, "alianca").ok());
      this.checar("Pedraforte aceita: aliados por tratado", d.aceitar(pf, fv).ok() && this.p.reinos.aliados(pf, fv));
      this.checar("Romper aliança", d.romperAlianca(pf, fv).ok() && !this.p.reinos.aliados(pf, fv));
      this.checar("Pedraforte declara guerra a Folhaverde", d.declararGuerra(pf, fv).ok() && d.relacao(pf, fv) == Mundo.Relacao.GUERRA);
      this.checar("Pedido de paz + aceite = trégua", d.propor(fv, pf, "paz").ok() && d.aceitar(pf, fv).ok() && d.relacao(pf, fv) == Mundo.Relacao.TREGUA);
      double antes = fv.tesouro;
      pf.tesouro += 50.0;
      this.checar("Tributo entre reinos de jogadores", d.pagar(pf, fv, 50).ok() && fv.tesouro == antes + 50.0);
   }
}
