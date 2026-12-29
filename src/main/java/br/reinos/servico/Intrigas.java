package br.reinos.servico;

import br.reinos.dados.Armazem;
import br.reinos.modelo.Classe;
import br.reinos.modelo.Dados;
import br.reinos.regras.EconomiaVila;
import br.reinos.regras.Intriga;
import br.reinos.regras.Mundo;
import br.reinos.regras.Regras;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.Map.Entry;

public final class Intrigas {
   private final Armazem a;
   private final Diplomacia d;
   private final Random rnd;
   public boolean capitaoAtivo = true;
   private final Map<UUID, String> pendentes = new HashMap<>();
   private long ultimoTique;
   public Reinos pr;
   public EstoqueBau estoqueBau;
   private static final String COMIDA = "comida";
   private static final long DIA = 86_400_000L;
   private static final String[] PISTAS = new String[]{
      "Um cidadão foi visto perto do portão de madrugada.",
      "Um imigrante recente faz perguntas demais sobre o tesouro.",
      "Alguém mexeu nos baús à noite; as marcas na poeira não batem.",
      "Um mensageiro desconhecido saiu da vila antes do amanhecer.",
      "Um morador fala com sotaque de outro reino quando acha que ninguém ouve."
   };

   public Intrigas(Armazem a, Diplomacia d, Random rnd) {
      this.a = a;
      this.d = d;
      this.rnd = rnd;
   }

   private boolean emGuerra(Dados.Reino r) {
      for (Dados.Reino o : this.a.reinos.values()) {
         if (o != r && this.a.relacao(r.id, o.id) == Mundo.Relacao.GUERRA) {
            return true;
         }
      }

      return false;
   }

   public void povo(Dados.Reino r) {
      long t = this.a.agora();
      if (!r.npc) {
         if (r.ultimoConsumo <= 0L) {
            r.ultimoConsumo = t;
         }

         if (r.ultimaLealdade <= 0L) {
            r.ultimaLealdade = t;
         }

         long desde = Math.max(r.ultimoConsumo, t - 2 * DIA);
         double porDia = Intriga.consumoComidaPorDia(r.cidadaos());
         int come = (int)Math.floor(porDia * (t - desde) / DIA);
         if (come > 0) {
            if (this.pr != null) {
               this.pr.produzir(r);
            }

            int daReserva = retirarSaldo(r.reservaCidadaos, come);
            this.retirarComidaDaVila(r, come - daReserva);
            // A rodada cobre o período vencido, mesmo quando falta comida.
            r.ultimoConsumo = desde + (long)Math.ceil(come * DIA / porDia);
         }

         double comidaPorCidadao = this.comidaDisponivel(r) / Math.max(1, r.cidadaos());
         int alvo = EconomiaVila.alvoFelicidade(
            comidaPorCidadao, r.taxa, r.cotaVila, t < r.festaAte, t - r.raidPerdidaEm < 259200000L, t - r.raidVencidaEm < 259200000L, this.emGuerra(r)
         );
         double dl = (t - r.ultimaLealdade) / 8.64E7;
         r.lealdade = Intriga.moverLealdade(r.lealdade, alvo, dl);
         r.ultimaLealdade = t;
      }
   }

   private static boolean nomeUsado(Dados.Casamento c, String nome) {
      return c.herdeiros.stream().anyMatch(h -> h.nome().equals(nome));
   }

   public double comidaDisponivel(Dados.Reino r) {
      return (double)this.comidaDaVila(r) + Math.max(0, r.reservaCidadaos.getOrDefault(COMIDA, 0));
   }

   private long comidaDaVila(Dados.Reino r) {
      int estoque = this.estoqueBau != null ? this.estoqueBau.totalRetiravel(r, COMIDA)
         : Math.max(0, r.estoque.getOrDefault(COMIDA, 0));
      return (long)estoque + comidaDaColheita(r);
   }

   private static int comidaDaColheita(Dados.Reino r) {
      return Math.max(0, (int)Math.floor(r.producao.getOrDefault(COMIDA, 0.0)));
   }

   private static int retirarSaldo(Map<String, Integer> saldos, int quantidade) {
      int retirar = Math.min(quantidade, Math.max(0, saldos.getOrDefault(COMIDA, 0)));
      if (retirar > 0) saldos.merge(COMIDA, -retirar, Integer::sum);
      return retirar;
   }

   private void retirarComidaDaVila(Dados.Reino r, int quantidade) {
      if (quantidade <= 0) return;
      int colheita = Math.min(quantidade, comidaDaColheita(r));
      if (colheita > 0) r.producao.merge(COMIDA, -(double)colheita, Double::sum);
      int resto = quantidade - colheita;
      if (this.estoqueBau != null) {
         this.estoqueBau.retirar(r, COMIDA, resto);
      } else {
         retirarSaldo(r.estoque, resto);
      }
   }

   public int alvoLealdade(Dados.Reino r) {
      long t = this.a.agora();
      double cpc = this.comidaDisponivel(r) / Math.max(1, r.cidadaos());
      return EconomiaVila.alvoFelicidade(
         cpc, r.taxa, r.cotaVila, t < r.festaAte, t - r.raidPerdidaEm < 259200000L, t - r.raidVencidaEm < 259200000L, this.emGuerra(r)
      );
   }

   public Reinos.R festa(Dados.Reino r) {
      int comida = 2 * r.cidadaos();
      int coroas = 15 * r.nivel;
      if (this.pr != null) {
         this.pr.produzir(r);
      }

      if (this.comidaDaVila(r) < comida) {
         return Reinos.R.erro("Uma festa precisa de " + comida + " de comida (estoque ou colheita).");
      } else if (r.tesouro < coroas) {
         return Reinos.R.erro("Uma festa custa " + coroas + " coroas do tesouro.");
      } else {
         this.retirarComidaDaVila(r, comida);
         r.tesouro -= coroas;
         r.festaAte = this.a.agora() + 259200000L;
         r.lealdade = Intriga.clamp(r.lealdade + 5);
         return Reinos.R.ok("Festa em " + r.nome + "! O povo comemora (lealdade sobe nos próximos 3 dias).");
      }
   }

   public Reinos.R taxa(Dados.Reino r, double taxa) {
      if (Double.isFinite(taxa) && !(taxa < 0.5) && !(taxa > 2.0)) {
         r.taxa = Math.round(taxa * 100.0) / 100.0;
         double porHora = EconomiaVila.impostoEfetivoPorHora(r.cidadaos(), r.nivel, r.taxa, r.lealdade);
         return Reinos.R.ok(
            "Impostos ajustados para "
               + r.taxa
               + "x ("
               + Diplomacia.fmt(porHora)
               + " coroas/hora). Felicidade tende a "
               + this.alvoLealdade(r)
               + " ("
               + Intriga.humor(this.alvoLealdade(r))
               + ")."
         );
      } else {
         return Reinos.R.erro("A taxa de impostos vai de 0,5 (generoso) a 2,0 (pesado).");
      }
   }

   public Reinos.R cota(Dados.Reino r, int novaCota) {
      if (novaCota >= 0 && novaCota <= 100) {
         int anterior = r.cotaVila;
         r.cotaVila = novaCota;
         int delta = novaCota - anterior;
         if (delta >= 20 && novaCota > 55) {
            r.lealdade = Intriga.clamp(r.lealdade - Math.min(8, delta / 5));
         } else if (delta <= -20 && novaCota < 45) {
            r.lealdade = Intriga.clamp(r.lealdade + Math.min(6, -delta / 6));
         }

         int alvo = this.alvoLealdade(r);
         int ficaCid = 100 - novaCota;
         return Reinos.R.ok(
            "Cota da vila ajustada: "
               + novaCota
               + "% vai para a vila e "
               + ficaCid
               + "% fica com os cidadãos ("
               + EconomiaVila.rotuloCota(novaCota)
               + "). Felicidade: "
               + r.lealdade
               + " → tende a "
               + alvo
               + " ("
               + Intriga.humor(alvo)
               + ")."
         );
      } else {
         return Reinos.R.erro("Informe uma porcentagem entre 0 e 100 (% da produção que vai para a vila).");
      }
   }

   private String novoId() {
      return Long.toString(this.rnd.nextLong() & 4294967295L, 36);
   }

   public Reinos.R enviarEspiao(UUID mandante, Dados.Reino origem, Dados.Reino alvo, Classe classe) {
      if (origem == alvo) {
         return Reinos.R.erro("Escolha outro reino.");
      } else if (this.a.relacao(origem.id, alvo.id) == Mundo.Relacao.ALIANCA) {
         return Reinos.R.erro("Espionar um aliado? Rompa a aliança antes.");
      } else if (!Intriga.podeEspionar(origem.nivel, alvo.nivel)) {
         return Reinos.R.erro(alvo.nome + " é pequeno demais para receber espiões de um reino do seu tamanho.");
      } else {
         boolean bom = classe == Classe.LADINO || classe == Classe.ASSASSINO;
         int custo = Intriga.custoEspiao(bom);
         Dados.Jogador j = this.a.jogadores.get(mandante);
         if (j != null && !(j.coroas < custo)) {
            j.coroas -= custo;
            Dados.Espiao e = new Dados.Espiao(this.novoId(), origem.id, alvo.id, this.a.agora() + 86400000L);
            e.mandante = mandante;
            this.a.espioes.add(e);
            return Reinos.R.ok("Um espião partiu para " + alvo.nome + ". Chega em 1 dia, trabalha 2 dias disfarçado de imigrante e então começa a agir.");
         } else {
            return Reinos.R.erro("Contratar um espião custa " + custo + " coroas (você tem " + Diplomacia.fmt(j == null ? 0.0 : j.coroas) + ").");
         }
      }
   }

   public long ativos(Dados.Reino r) {
      long t = this.a.agora();
      return this.a.espioesEm(r.id).stream().filter(e -> t >= e.chegou).count();
   }

   private void agir(Dados.Espiao e, Dados.Reino alvo, Dados.Reino origem, List<Intrigas.Aviso> av) {
      long t = this.a.agora();
      Intriga.Acao acao = Intriga.sortearAcao(this.rnd.nextDouble());
      if (origem == null) {
         String var10000 = "alguém";
      }

      switch (acao) {
         case ROUBAR:
            String cat = alvo.estoque.entrySet().stream().max(Entry.comparingByValue()).map(Entry::getKey).orElse(null);
            int q = cat == null ? 0 : Intriga.quantoRouba(alvo.estoque.get(cat), alvo.nivel);
            if (q <= 0) {
               acao = Intriga.Acao.INCITAR;
            } else {
               alvo.estoque.merge(cat, -q, Integer::sum);
               if (origem != null) {
                  if (origem.npc) {
                     origem.tesouro = origem.tesouro + q * Mundo.PRECO_BASE.getOrDefault(cat, 1.0);
                  } else {
                     origem.estoque.merge(cat, q, Integer::sum);
                  }

                  origem.rumor(t, "Nosso espião roubou " + q + " de " + cat + " de " + alvo.nome + ".");
                  av.add(new Intrigas.Aviso(origem.id, "Seu espião em " + alvo.nome + " roubou " + q + " de " + cat + "!"));
               }

               alvo.rumor(t, "Sumiram " + q + " de " + cat + " do estoque.");
               av.add(new Intrigas.Aviso(alvo.id, "Faltam " + q + " de " + cat + " no estoque de " + alvo.nome + "... alguém roubou."));
            }
            break;
         case SABOTAR:
            int c = alvo.estoque.getOrDefault("comida", 0) / 4;
            alvo.estoque.merge("comida", -c, Integer::sum);
            alvo.lealdade = Intriga.clamp(alvo.lealdade - 5);
            alvo.rumor(t, "A comida do celeiro apodreceu de repente (" + c + " perdidas).");
            av.add(new Intrigas.Aviso(alvo.id, "Sabotagem em " + alvo.nome + ": " + c + " de comida estragada!"));
            if (origem != null) {
               origem.rumor(t, "Nosso espião sabotou o celeiro de " + alvo.nome + ".");
               av.add(new Intrigas.Aviso(origem.id, "Seu espião sabotou o celeiro de " + alvo.nome + "."));
            }
            break;
         case VAZAR:
            String rel = "Relatório de "
               + alvo.nome
               + ": centro em "
               + alvo.x
               + ","
               + alvo.y
               + ","
               + alvo.z
               + ", "
               + alvo.cidadaos()
               + " cidadãos, estoque "
               + alvo.estoque
               + ", tesouro "
               + Diplomacia.fmt(alvo.tesouro)
               + ", lealdade "
               + alvo.lealdade
               + ".";
            if (origem != null) {
               origem.rumor(t, rel);
               av.add(new Intrigas.Aviso(origem.id, "Seu espião mandou: " + rel));
            }

            alvo.rumor(t, "Alguém foi visto copiando os mapas do reino.");
      }

      if (acao == Intriga.Acao.INCITAR) {
         alvo.lealdade = Intriga.clamp(alvo.lealdade - 15);
         alvo.rumor(t, "Boatos contra o soberano correm pelas ruas.");
         av.add(new Intrigas.Aviso(alvo.id, "Há agitadores em " + alvo.nome + ": a lealdade do povo caiu."));
         if (origem != null) {
            origem.rumor(t, "Nosso espião espalhou revolta em " + alvo.nome + ".");
         }
      }

      e.acoes++;
      e.ultimaAcao = t;
      alvo.protecaoEspioesAte = t + 259200000L;
   }

   public Reinos.R investigar(UUID quem, Dados.Reino r, Classe classe) {
      int custo = Intriga.custoInvestigacao(r.nivel);
      if (r.tesouro < custo) {
         return Reinos.R.erro("Investigar custa " + custo + " coroas do tesouro.");
      } else {
         r.tesouro -= custo;
         long t = this.a.agora();
         List<Dados.Espiao> l = this.a.espioesEm(r.id).stream().filter(e -> t >= e.chegou && !e.duplo).toList();
         if (l.isEmpty()) {
            return Reinos.R.ok("A investigação não encontrou nada. O povo parece leal.");
         } else {
            long pistas = r.rumores.stream().filter(x -> t - x.quando() < 259200000L && Arrays.asList(PISTAS).contains(x.texto())).count();
            double chance = Intriga.chanceInvestigacao(
               classe == Classe.LADINO || classe == Classe.ASSASSINO, classe == Classe.CLERIGO || classe == Classe.PALADINO, (int)pistas, r.nivel >= 3
            );
            if (this.rnd.nextDouble() >= chance) {
               return Reinos.R.ok("Nada conclusivo desta vez (chance era " + Math.round(chance * 100.0) + "%). Mais pistas ajudam.");
            } else {
               Dados.Espiao e2 = l.get(0);
               this.pendentes.put(quem, e2.id);
               Dados.Reino o = this.a.reinos.get(e2.origem);
               return Reinos.R.ok(
                  "Espião encontrado! Ele trabalha para "
                     + (o == null ? "um desconhecido" : o.nome)
                     + ". Decida: /reino espiao prender | expulsar | executar | duplo"
               );
            }
         }
      }
   }

   public String encontrar(UUID quem, Dados.Reino r) {
      List<Dados.Espiao> l = this.a.espioesEm(r.id).stream().filter(e -> this.a.agora() >= e.chegou && !e.duplo).toList();
      if (l.isEmpty()) {
         return null;
      } else {
         this.pendentes.put(quem, l.get(0).id);
         return l.get(0).id;
      }
   }

   public Reinos.R decidir(UUID quem, Dados.Reino r, String decisao) {
      String id = this.pendentes.remove(quem);
      Dados.Espiao e = id == null ? null : this.a.espioes.stream().filter(x -> x.id.equals(id)).findFirst().orElse(null);
      if (e == null) {
         return Reinos.R.erro("Nenhum espião capturado esperando decisão. Use /reino investigar.");
      } else {
         Dados.Reino o = this.a.reinos.get(e.origem);
         String nomeO = o == null ? "um desconhecido" : o.nome;
         long t = this.a.agora();
         switch (decisao) {
            case "prender":
               this.a.espioes.remove(e);
               if (o != null && o.npc) {
                  this.d.mudarRep(o, r, -10);
               }

               if (o != null) {
                  o.rumor(t, "Nosso espião foi preso em " + r.nome + ".");
               }

               return Reinos.R.ok("O espião de " + nomeO + " foi preso. " + nomeO + " perdeu o olho dentro do seu reino.");
            case "expulsar":
               this.a.espioes.remove(e);
               return Reinos.R.ok("O espião foi expulso em silêncio.");
            case "executar":
               this.a.espioes.remove(e);
               r.lealdade = Intriga.clamp(r.lealdade + 5);
               if (o != null && o.npc) {
                  this.d.mudarRep(o, r, -20);
               }

               for (Dados.Reino npc : this.d.npcs()) {
                  if (npc != o && o != null && !o.npc) {
                     this.d.mudarRep(npc, o, -5);
                  }
               }

               return Reinos.R.ok("O espião de " + nomeO + " foi executado em praça pública. O povo se sente seguro (+5 lealdade).");
            case "duplo":
               this.a.espioes.remove(e);
               if (o == null) {
                  return Reinos.R.ok("Ele não tinha para quem voltar; foi solto.");
               }

               Dados.Espiao novo = new Dados.Espiao(this.novoId(), r.id, o.id, t);
               novo.duplo = true;
               novo.ultimaAcao = t;
               novo.mandante = quem;
               this.a.espioes.add(novo);
               o.rumor(t, "Relatório de " + r.nome + ": defesas fracas, tesouro vazio, povo revoltado.");
               return Reinos.R.ok("Agora ele é seu agente duplo: voltou para " + nomeO + " levando informação falsa, e vai espionar para você.");
            default:
               this.pendentes.put(quem, id);
               return Reinos.R.erro("Escolha: prender, expulsar, executar ou duplo.");
         }
      }
   }

   public Reinos.R iniciarCaso(UUID u, Dados.Reino npc) {
      Dados.Casamento c = this.a.casamentoDe(u);
      if (c == null) {
         return Reinos.R.erro("Casos secretos só existem para quem é casado.");
      } else if (!c.intrigasLigadas()) {
         return Reinos.R.erro("As intrigas de casamento estão desligadas (/casar intrigas). Os dois cônjuges precisam ligar.");
      } else if (c.casoDe != null) {
         return Reinos.R.erro("Já existe um caso em andamento.");
      } else if (npc == null || !npc.npc || npc.personalidade == Mundo.Personalidade.BARBARO) {
         return Reinos.R.erro("Escolha um reino NPC civilizado (não bárbaro).");
      } else if (c.b == null && c.nobreNpc != null && c.nobreNpc.contains(npc.nome)) {
         return Reinos.R.erro("Esse é o reino do seu próprio cônjuge.");
      } else {
         String[] nomes = new String[]{"Lorde Edwin", "Lady Morgana", "Sir Alaric", "Dama Isolde", "Conde Varek", "Condessa Lyra"};
         c.casoDe = u;
         c.casoReino = npc.id;
         c.casoNobre = nomes[this.rnd.nextInt(nomes.length)] + " de " + npc.nome;
         c.casoDesde = this.a.agora();
         c.casoUltimo = this.a.agora();
         Dados.Reino meu = this.a.reinoDe(u);
         if (meu != null) {
            this.d.mudarRep(npc, meu, 5);
         }

         return Reinos.R.ok(
            "Encontros discretos com " + c.casoNobre + " começaram. " + npc.nome + " passa a favorecer seu reino... enquanto ninguém descobrir."
         );
      }
   }

   public Reinos.R terminarCaso(UUID u) {
      Dados.Casamento c = this.a.casamentoDe(u);
      if (c != null && c.casoDe != null && c.casoDe.equals(u)) {
         String n = c.casoNobre;
         c.casoDe = null;
         c.casoReino = null;
         c.casoNobre = null;
         return Reinos.R.ok("Você encerrou o caso com " + n + ".");
      } else {
         return Reinos.R.erro("Você não tem um caso.");
      }
   }

   public Reinos.R legitimar(UUID u, String nome) {
      Dados.Casamento c = this.a.casamentoDe(u);
      Dados.Reino r = this.a.reinoDe(u);
      if (c != null && r != null) {
         for (int i = 0; i < c.herdeiros.size(); i++) {
            Dados.Herdeiro h = c.herdeiros.get(i);
            if (h.bastardo() && h.nome().equalsIgnoreCase(nome)) {
               if (r.tesouro < 300.0) {
                  return Reinos.R.erro("Legitimar custa 300 coroas do tesouro.");
               }

               r.tesouro -= 300.0;
               c.herdeiros.set(i, new Dados.Herdeiro(h.nome(), h.raca(), h.traco(), h.nascido(), h.sexo(), false, null));
               r.lealdade = Intriga.clamp(r.lealdade - 10);
               return Reinos.R.ok(h.nome() + " agora é herdeiro legítimo e entra na linha de sucessão. Nem todos gostaram (−10 lealdade).");
            }
         }

         return Reinos.R.erro("Nenhum bastardo com esse nome.");
      } else {
         return Reinos.R.erro("Você precisa ser casado e ter um reino.");
      }
   }

   public List<Intrigas.Aviso> tique() {
      ArrayList<Intrigas.Aviso> av = new ArrayList<>();
      long t = this.a.agora();
      double diasTique = this.ultimoTique <= 0L ? 0.003472222222222222 : Math.max(0.0, (t - this.ultimoTique) / 8.64E7);
      this.ultimoTique = t;

      for (Dados.Reino r : new ArrayList<>(this.a.reinos.values())) {
         if (!r.npc) {
            if (r.ultimaIntriga <= 0L) {
               r.ultimaIntriga = t;
            }

            double dias = (t - r.ultimaIntriga) / 8.64E7;
            r.ultimaIntriga = t;
            int lealAntes = r.lealdade;
            this.povo(r);
            if (lealAntes >= 40 && r.lealdade < 40) {
               av.add(new Intrigas.Aviso(r.id, "O povo de " + r.nome + " está " + Intriga.humor(r.lealdade) + ". Comida, festas e impostos menores ajudam."));
            }

            for (Dados.Reino npc : this.d.npcs()) {
               boolean guerra = this.a.relacao(npc.id, r.id) == Mundo.Relacao.GUERRA;
               double ch = Intriga.chanceNoPeriodo(Intriga.espioesPorDia(npc.personalidade, this.d.rep(npc, r), guerra), dias);
               boolean jaTem = this.a.espioesEm(r.id).stream().anyMatch(e -> e.origem.equals(npc.id));
               if (!jaTem && Intriga.podeEspionar(npc.nivel, r.nivel) && this.rnd.nextDouble() < ch) {
                  this.a.espioes.add(new Dados.Espiao(this.novoId(), npc.id, r.id, t));
               }
            }

            if (this.rnd.nextDouble() < Intriga.chanceNoPeriodo(Intriga.traicaoPorDia(r.lealdade), dias)) {
               Dados.Reino inimigo = this.a
                  .reinos
                  .values()
                  .stream()
                  .filter(o -> o != r && this.a.relacao(o.id, r.id) == Mundo.Relacao.GUERRA)
                  .findFirst()
                  .orElse(null);
               if (inimigo != null) {
                  Dados.Espiao e2 = new Dados.Espiao(this.novoId(), inimigo.id, r.id, t - 172800000L);
                  this.a.espioes.add(e2);
                  r.rumor(t, "Um cidadão descontente sumiu de casa por uma noite inteira.");
               } else {
                  int q = r.estoque.getOrDefault("comida", 0) / 20;
                  r.estoque.merge("comida", -q, Integer::sum);
                  r.rumor(t, "Um cidadão revoltado fugiu levando " + q + " de comida.");
                  av.add(new Intrigas.Aviso(r.id, "Um cidadão revoltado fugiu de " + r.nome + " levando " + q + " de comida."));
               }
            }

            List<Dados.Espiao> l;
            if (this.capitaoAtivo
               && this.rnd.nextDouble() < Intriga.chanceNoPeriodo(Intriga.capitaoPorDia(r.nivel), dias)
               && !(l = this.a.espioesEm(r.id).stream().filter(e -> t >= e.chegou && !e.duplo).toList()).isEmpty()) {
               Dados.Espiao e3 = l.get(0);
               this.a.espioes.remove(e3);
               Dados.Reino o2 = this.a.reinos.get(e3.origem);
               if (o2 != null && o2.npc) {
                  this.d.mudarRep(o2, r, -10);
               }

               av.add(
                  new Intrigas.Aviso(r.id, "O Capitão da Guarda prendeu um espião de " + (o2 == null ? "um desconhecido" : o2.nome) + " em " + r.nome + "!")
               );
            }
         }
      }

      for (Dados.Espiao e4 : new ArrayList<>(this.a.espioes)) {
         Dados.Reino alvo = this.a.reinos.get(e4.alvo);
         Dados.Reino origem = this.a.reinos.get(e4.origem);
         if (alvo == null) {
            this.a.espioes.remove(e4);
         } else if (t >= e4.chegou) {
            if (!alvo.npc && this.rnd.nextDouble() < Intriga.chanceNoPeriodo(0.6, diasTique)) {
               String p = PISTAS[this.rnd.nextInt(PISTAS.length)];
               alvo.rumor(t, p);
               av.add(new Intrigas.Aviso(alvo.id, "Rumor: " + p));
            }

            if (t >= e4.chegou + (e4.duplo ? 0L : 172800000L) && t >= e4.ultimaAcao + 172800000L && t >= alvo.protecaoEspioesAte) {
               this.agir(e4, alvo, origem, av);
               if (e4.acoes >= 3) {
                  this.a.espioes.remove(e4);
                  alvo.rumor(t, "Um morador antigo foi embora de repente, sem se despedir.");
               }
            }
         }
      }

      for (Dados.Casamento c : this.a.casamentos) {
         if (c.casoDe != null) {
            Dados.Reino npcx = this.a.reinos.get(c.casoReino);
            Dados.Reino meu = this.a.reinoDe(c.casoDe);
            Dados.Jogador quem = this.a.jogadores.get(c.casoDe);
            if (npcx == null) {
               c.casoDe = null;
            } else {
               double diasx = (t - c.casoUltimo) / 8.64E7;
               c.casoUltimo = t;
               if (meu != null) {
                  this.d.mudarRep(npcx, meu, (int)Math.round(3.0 * diasx));
               }

               if (this.rnd.nextDouble() < Intriga.chanceNoPeriodo(Intriga.bastardoPorDia(t - c.casoDesde), diasx)) {
                  char sexo = (char)(this.rnd.nextBoolean() ? 77 : 70);
                  String base;
                  String nome = base = (sexo == 'M' ? "Bastian" : "Brisa") + " " + npcx.nome;
                  String[] ord = new String[]{"", " II", " III", " IV", " V", " VI", " VII", " VIII"};

                  for (int k = 1; k < ord.length && nomeUsado(c, nome); k++) {
                     nome = base + ord[k];
                  }

                  c.herdeiros.add(new Dados.Herdeiro(nome, npcx.racaNpc, "filho do caso com " + c.casoNobre, t, sexo, true, npcx.id));
                  if (quem != null) {
                     av.add(
                        new Intrigas.Aviso(
                           meu == null ? null : meu.id, "Em segredo, nasceu " + nome + " em " + npcx.nome + "... (" + quem.nome + " sabe de quem é)."
                        )
                     );
                  }
               }

               int espioes = meu == null ? 0 : (int)this.a.espioesEm(meu.id).stream().filter(e -> t >= e.chegou).count();
               if (this.rnd.nextDouble() < Intriga.chanceNoPeriodo(Intriga.descobertaCasoPorDia(espioes), diasx)) {
                  String nome = quem == null ? "?" : quem.nome;
                  String txt = "ESCÂNDALO! " + nome + " tem um caso com " + c.casoNobre + "!";
                  if (meu != null) {
                     meu.lealdade = Intriga.clamp(meu.lealdade - 15);
                     meu.rumor(t, txt);
                  }

                  Dados.Jogador jt;
                  if (c.b != null && (jt = this.a.jogadores.get(c.outro(c.casoDe))) != null) {
                     jt.divorciadoEm = 0L;
                  }

                  av.add(new Intrigas.Aviso(null, txt + " O casamento está em crise e o povo de " + (meu == null ? "?" : meu.nome) + " está furioso."));
                  c.casoDe = null;
                  c.casoReino = null;
                  c.casoNobre = null;
               }
            }
         }
      }

      for (Dados.Casamento cx : this.a.casamentos) {
         for (Dados.Herdeiro h : cx.herdeiros) {
            if (h.bastardo() && h.reino() != null && Regras.faseVida(h.nascido(), t) == Regras.FaseVida.ADULTO) {
               Dados.Reino npcx = this.a.reinos.get(h.reino());
               Dados.Reino meu = this.a.reinoDe(cx.a);
               if (npcx != null && meu != null && this.a.relacao(npcx.id, meu.id) != Mundo.Relacao.GUERRA) {
                  String marca = "reivindica o trono: " + h.nome();
                  if (!npcx.rumores.stream().anyMatch(x -> x.texto().contains(marca)) && this.d.rep(npcx, meu) < 0) {
                     npcx.rumor(t, marca);
                     Dados.Tratado tr = this.a.tratado(npcx.id, meu.id);
                     tr.relacao = Mundo.Relacao.GUERRA;
                     tr.desde = t;
                     av.add(
                        new Intrigas.Aviso(
                           null, h.nome() + ", filho bastardo, reivindica o trono de " + meu.nome + "! " + npcx.nome + " declara guerra em nome dele."
                        )
                     );
                  }
               }
            }
         }
      }

      return av;
   }

   public record Aviso(String reino, String texto) {
   }
}
