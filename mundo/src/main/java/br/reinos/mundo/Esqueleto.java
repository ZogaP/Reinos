package br.reinos.mundo;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.*;
import net.kyori.adventure.key.Key;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Criatura com ossos: um ItemDisplay por osso, todos no mesmo ponto do mob, cada um com sua matriz
 * (giro do corpo × pivô × animação). O servidor manda a matriz a cada 2 tiques e o cliente interpola.
 */
final class Esqueleto {
    record Osso(String nome, Vector3f pivo, int pai, String papel, Vector3f rot, float fator) {}

    private final MundoPlugin p;
    private final String rig;
    private final List<Osso> ossos = new ArrayList<>();
    private final ItemDisplay[] disp;
    private final boolean luz, flutua, voa;
    private final float escala;
    private Location antes;
    private float fase, amp;

    Esqueleto(MundoPlugin p, String rig, JsonArray meta, float escala, boolean luz, boolean voa) {
        this.p = p; this.rig = rig; this.escala = escala; this.luz = luz; this.voa = voa;
        Map<String, Integer> idx = new HashMap<>();
        // pais sempre antes dos filhos
        List<JsonObject> lista = new ArrayList<>();
        for (JsonElement e : meta) lista.add(e.getAsJsonObject());
        List<JsonObject> ordem = new ArrayList<>();
        while (ordem.size() < lista.size()) {
            boolean mudou = false;
            for (JsonObject o : lista) {
                if (ordem.contains(o)) continue;
                String pai = o.has("pai") && !o.get("pai").isJsonNull() ? o.get("pai").getAsString() : null;
                if (pai == null || ordem.stream().anyMatch(x -> x.get("nome").getAsString().equals(pai))) { ordem.add(o); mudou = true; }
            }
            if (!mudou) { for (JsonObject o : lista) if (!ordem.contains(o)) ordem.add(o); }
        }
        boolean fl = false;
        for (JsonObject o : ordem) {
            String nome = o.get("nome").getAsString();
            String pai = o.has("pai") && !o.get("pai").isJsonNull() ? o.get("pai").getAsString() : null;
            String papel = o.has("papel") && !o.get("papel").isJsonNull() ? o.get("papel").getAsString() : "";
            if (papel.equals("flutua")) fl = true;
            idx.put(nome, ossos.size());
            ossos.add(new Osso(nome, vec(o.getAsJsonArray("pivo")), pai == null ? -1 : idx.getOrDefault(pai, -1), papel,
                    o.has("rot") ? vec(o.getAsJsonArray("rot")) : new Vector3f(), o.has("fator") ? o.get("fator").getAsFloat() : 1f));
        }
        this.flutua = fl;
        disp = new ItemDisplay[ossos.size()];
    }

    private static Vector3f vec(JsonArray a) { return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()); }

    boolean valido() { for (ItemDisplay d : disp) if (d == null || !d.isValid()) return false; return true; }

    void remover() { for (ItemDisplay d : disp) if (d != null) d.remove(); }

    void criar(LivingEntity base) {
        remover();
        Location l = base.getLocation(); l.setYaw(0); l.setPitch(0);
        for (int i = 0; i < ossos.size(); i++) {
            Osso o = ossos.get(i);
            ItemStack it = ItemStack.of(Material.PAPER);
            it.setData(DataComponentTypes.ITEM_MODEL, Key.key(MundoPlugin.NS, "rig_" + rig + "_" + o.nome()));
            disp[i] = base.getWorld().spawn(l, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemStack(it);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setTeleportDuration(2);
                d.setInterpolationDuration(3);
                d.setViewRange(1.0f);
                if (luz) d.setBrightness(new Display.Brightness(15, 15));
            });
        }
        disp[0].setShadowRadius(0.45f * escala * (float) Math.max(1, base.getWidth()));
        disp[0].setShadowStrength(0.7f);
        antes = l;
        posar(base, 0, true);
    }

    /** Chamado todo tique: segue o mob; a cada 2 tiques recalcula a pose. */
    void tique(LivingEntity base, long t, boolean perto, boolean parado) {
        Location l = base.getLocation(); l.setYaw(0); l.setPitch(0);
        for (ItemDisplay d : disp) d.teleport(l);
        double dist = antes == null || antes.getWorld() != l.getWorld() ? 0 : Math.hypot(l.getX() - antes.getX(), l.getZ() - antes.getZ());
        antes = l;
        if (dist > 2) dist = 0; // teleporte
        fase += (float) (dist * 2.6);
        float alvo = (float) Math.min(1, dist / 0.11);
        amp += (alvo - amp) * 0.3f;
        if (parado) amp = 0;
        if (perto && t % 2 == 0) posar(base, t, false);
    }

    private void posar(LivingEntity base, long t, boolean primeira) {
        float giro = (float) Math.toRadians(p.getConfig().getDouble("criaturas.girar-modelo", 180));
        float corpoYaw = base.getBodyYaw(), cabecaYaw = base.getLocation().getYaw(), pitch = base.getLocation().getPitch();
        float rel = (float) Math.toRadians(Math.max(-55, Math.min(55, embrulhar(cabecaYaw - corpoYaw))));
        float olhar = (float) Math.toRadians(Math.max(-35, Math.min(35, pitch)));
        boolean voando = voa && !base.isOnGround();
        boolean atacando = base instanceof Mob m && m.getTarget() != null && m.getTarget().getWorld() == base.getWorld()
                && m.getTarget().getLocation().distanceSquared(base.getLocation()) < 12;
        float s = (float) Math.sin(fase), a = amp * 0.8f;
        float bob = flutua ? (float) Math.sin(t * 0.09) * 0.08f : 0;
        Matrix4f raiz = new Matrix4f().rotateY((float) Math.toRadians(-corpoYaw)).translate(0, bob, 0).scale(escala);
        Matrix4f[] mats = new Matrix4f[ossos.size()];
        int seg = 0;
        for (int i = 0; i < ossos.size(); i++) {
            Osso o = ossos.get(i);
            Matrix4f m;
            if (o.pai() < 0) m = new Matrix4f(raiz).translate(o.pivo().x / 16f, o.pivo().y / 16f, o.pivo().z / 16f);
            else {
                Vector3f pp = ossos.get(o.pai()).pivo();
                m = new Matrix4f(mats[o.pai()]).translate((o.pivo().x - pp.x) / 16f, (o.pivo().y - pp.y) / 16f, (o.pivo().z - pp.z) / 16f);
            }
            float rx = (float) Math.toRadians(o.rot().x), ry = (float) Math.toRadians(o.rot().y), rz = (float) Math.toRadians(o.rot().z);
            switch (o.papel()) {
                case "perna_fe", "perna_td" -> rx += s * a;
                case "perna_fd", "perna_te" -> rx -= s * a;
                case "braco_e" -> rx += atacando ? -1.35f + (float) Math.sin(t * 0.5) * 0.15f : -s * a * 0.8f;
                case "braco_d" -> rx += atacando ? -1.35f - (float) Math.sin(t * 0.5) * 0.15f : s * a * 0.8f;
                case "asa_e" -> rz += voando ? (float) Math.sin(t * 0.7) * 0.85f : 0.08f;
                case "asa_d" -> rz -= voando ? (float) Math.sin(t * 0.7) * 0.85f : 0.08f;
                case "nadadeira_e" -> rz += (float) Math.sin(t * 0.25) * 0.45f;
                case "nadadeira_d" -> rz -= (float) Math.sin(t * 0.25) * 0.45f;
                case "cabeca" -> { ry -= rel; rx += olhar + (float) Math.sin(t * 0.05) * 0.03f; }
                case "cauda" -> { ry += (float) Math.sin(t * 0.12) * 0.28f; rx -= 0.12f + a * 0.1f; }
                case "mandibula" -> rx -= atacando ? (float) Math.abs(Math.sin(t * 0.5)) * 0.35f : 0;
                case "tampa" -> rx -= atacando ? 0.9f : 0.05f;
                case "segmento" -> { rz += (float) Math.sin(t * 0.1 + seg * 0.9) * 0.1f; rx += (float) Math.cos(t * 0.08 + seg) * 0.08f; seg++; }
                case "corpo" -> { if (voando) rx += 0.12f; }
                default -> {}
            }
            m.rotateY(ry).rotateX(rx).rotateZ(rz);
            mats[i] = m;
            Matrix4f fim = new Matrix4f(m).scale(o.fator()).rotateY(giro);
            ItemDisplay d = disp[i];
            if (d == null || !d.isValid()) continue;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(primeira ? 0 : 3);
            d.setTransformationMatrix(fim);
        }
    }

    private static float embrulhar(float g) { g %= 360; if (g >= 180) g -= 360; if (g < -180) g += 360; return g; }
}
