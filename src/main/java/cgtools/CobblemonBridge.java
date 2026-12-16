package cgtools;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Liest Cobblemon-Daten zur Laufzeit per Reflection.
 * Dadurch braucht die Mod Cobblemon nicht zum Kompilieren, und kleine
 * API-Aenderungen zwischen Cobblemon-Versionen fuehren nicht zum Absturz:
 * schlaegt etwas fehl, liefert die Methode einfach "nichts gefunden".
 *
 * Wichtig: Vanilla-Methoden (z. B. Component#getString) werden NICHT per
 * Reflection aufgerufen, weil ihre Namen zur Laufzeit umbenannt (remapped) sind.
 */
public final class CobblemonBridge {
    private CobblemonBridge() {}

    private static Class<?> pokemonEntityClass;
    private static boolean lookedUp = false;
    private static boolean warned = false;

    /** Beschreibung eines Pokemon: alle Namen, unter denen es gefunden werden kann. */
    public record PokemonInfo(String speciesName, String speciesId, String displayName) {
        /** Schoenster Name fuer die Anzeige. */
        public String label() {
            if (displayName != null && !displayName.isBlank()) return displayName;
            if (speciesName != null) return speciesName;
            return speciesId != null ? speciesId : "?";
        }
    }

    // ------------------------------------------------------------------ Entities

    public static boolean isPokemonEntity(Entity e) {
        if (!lookedUp) {
            lookedUp = true;
            try {
                pokemonEntityClass = Class.forName("com.cobblemon.mod.common.entity.pokemon.PokemonEntity");
            } catch (Throwable t) {
                CgToolsClient.LOGGER.warn("Cobblemon nicht gefunden - Hunt-Funktionen inaktiv");
            }
        }
        return pokemonEntityClass != null && pokemonEntityClass.isInstance(e);
    }

    /** true, wenn das Pokemon einem Spieler gehoert (also kein wildes Pokemon ist). */
    public static boolean isOwned(Entity e) {
        if (e instanceof TamableAnimal t && t.getOwnerUUID() != null) return true;
        Object pokemon = call(e, "getPokemon");
        Object owner = pokemon == null ? null : call(pokemon, "getOwnerUUID");
        return owner != null;
    }

    public static PokemonInfo infoFromEntity(Entity e) {
        Object pokemon = call(e, "getPokemon");
        Object species = pokemon == null ? null : call(pokemon, "getSpecies");
        String display = e.getName().getString();
        return fromSpecies(species, display);
    }

    // ------------------------------------------------------------------ Kampf

    /** Aktueller Kampf-Objekt des Clients oder null. */
    public static Object currentBattle() {
        try {
            Class<?> cc = Class.forName("com.cobblemon.mod.common.client.CobblemonClient");
            Field inst = cc.getField("INSTANCE");
            return call(inst.get(null), "getBattle");
        } catch (Throwable t) {
            return null;
        }
    }

    /** Alle aktiven gegnerischen Pokemon im aktuellen Kampf. */
    public static List<PokemonInfo> opponentPokemon(Object battle) {
        List<PokemonInfo> out = new ArrayList<>();
        if (battle == null) return out;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return out;
        UUID me = mc.player.getUUID();
        try {
            Object side1 = call(battle, "getSide1");
            Object side2 = call(battle, "getSide2");
            Object enemySide;
            if (sideHasActor(side1, me)) enemySide = side2;
            else if (sideHasActor(side2, me)) enemySide = side1;
            else return out; // nur Zuschauer

            for (Object actor : asList(call(enemySide, "getActors"))) {
                for (Object active : asList(call(actor, "getActivePokemon"))) {
                    Object bp = call(active, "getBattlePokemon");
                    if (bp == null) continue;
                    Object species = call(bp, "getSpecies");
                    Object dn = call(bp, "getDisplayName");
                    String display = dn instanceof Component c ? c.getString() : null;
                    out.add(fromSpecies(species, display));
                }
            }
        } catch (Throwable t) {
            warnOnce(t);
        }
        return out;
    }

    private static boolean sideHasActor(Object side, UUID uuid) {
        for (Object actor : asList(call(side, "getActors"))) {
            if (uuid.equals(call(actor, "getUuid"))) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ Helfer

    private static PokemonInfo fromSpecies(Object species, String display) {
        String name = null;
        String id = null;
        if (species != null) {
            Object n = call(species, "getName");
            if (n instanceof String s) name = s;
            Object rid = call(species, "getResourceIdentifier");
            if (rid != null) id = rid.toString(); // z. B. "cobblemon:pikachu"
            Object tn = call(species, "getTranslatedName");
            if ((display == null || display.isBlank()) && tn instanceof Component c) display = c.getString();
        }
        return new PokemonInfo(name, id, display);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object o) {
        if (o instanceof List<?> l) return new ArrayList<>((List<Object>) l);
        if (o instanceof Collection<?> c) return new ArrayList<>((Collection<Object>) c);
        if (o instanceof Object[] arr) return List.of(arr);
        return List.of();
    }

    /** Ruft eine parameterlose oeffentliche Methode auf; null bei Fehler. */
    public static Object call(Object target, String method) {
        if (target == null) return null;
        try {
            Method m = target.getClass().getMethod(method);
            m.setAccessible(true);
            return m.invoke(target);
        } catch (NoSuchMethodException e) {
            return null;
        } catch (Throwable t) {
            warnOnce(t);
            return null;
        }
    }

    private static void warnOnce(Throwable t) {
        if (!warned) {
            warned = true;
            CgToolsClient.LOGGER.warn("Cobblemon-Daten konnten nicht gelesen werden (Version geaendert?)", t);
        }
    }
}
