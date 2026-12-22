package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.Mundo;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;

public final class Combate {
   private final ReinosPlugin p;

   public Combate(ReinosPlugin p) {
      this.p = p;
   }

   public boolean aliado(Player a, Player b) {
      return a.getUniqueId().equals(b.getUniqueId()) || this.p.reinos.mesmoLado(a.getUniqueId(), b.getUniqueId());
   }

   public boolean pode(Player a, LivingEntity b) {
      if (a == null
         || b == null
         || b.isDead()
         || !b.isValid()
         || b instanceof ArmorStand
         || b instanceof Mannequin
         || b.isInvulnerable()
         || a.getUniqueId().equals(b.getUniqueId())
         || !a.getWorld().equals(b.getWorld())
         || this.p.salao.dentro(a)
         || b.getWorld().getName().equals("reinos_origens")) {
         return false;
      } else if (b instanceof Player o) {
         if (o.getGameMode() == GameMode.SPECTATOR || o.getGameMode() == GameMode.CREATIVE) {
            return false;
         } else if (this.p.duelos != null && this.p.duelos.duelando(a, o)) {
            return true;
         } else if (this.p.contratos != null && this.p.contratos.emLutaTorneio(a, o)) {
            return true;
         } else {
            return this.aliado(a, o) ? false : this.entreReinos(this.p.armazem.reinoDe(a.getUniqueId()), this.p.armazem.reinoDe(o.getUniqueId()));
         }
      } else {
         UUID invocador = Invocacoes.dono(b);
         if (invocador != null) {
            return a.getUniqueId().equals(invocador) ? false : this.entreReinos(this.p.armazem.reinoDe(a.getUniqueId()), this.p.armazem.reinoDe(invocador));
         } else if (!(b instanceof Tameable t && t.getOwner() != null)) {
            String papel = this.p.vida.papel(b);
            return papel != null && !papel.equals("raid")
               ? this.entreReinos(this.p.armazem.reinoDe(a.getUniqueId()), this.p.armazem.reinos.get(this.p.vida.reinoDe(b)))
               : true;
         } else {
            return a.getUniqueId().equals(t.getOwner().getUniqueId())
               ? false
               : this.entreReinos(this.p.armazem.reinoDe(a.getUniqueId()), this.p.armazem.reinoDe(t.getOwner().getUniqueId()));
         }
      }
   }

   public boolean entreReinos(Dados.Reino a, Dados.Reino b) {
      if (a != null && b != null && a.id.equals(b.id)) {
         return false;
      } else if (a != null && b != null && this.p.armazem.relacao(a.id, b.id) == Mundo.Relacao.ALIANCA) {
         return false;
      } else {
         return !this.p.getConfig().getBoolean("guerra.pvp-so-em-guerra", true)
               || a != null && b != null && this.p.armazem.relacao(a.id, b.id) == Mundo.Relacao.GUERRA
            ? !this.p.getConfig().getBoolean("guerra.proteger-pequenos", true) || a == null || b == null || a.nivel - b.nivel < 2
            : false;
      }
   }
}
