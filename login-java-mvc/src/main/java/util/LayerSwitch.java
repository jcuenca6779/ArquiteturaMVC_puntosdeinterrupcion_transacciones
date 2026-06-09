package util;

import java.util.EnumSet;
import java.util.Set;

public final class LayerSwitch {

    private static final Set<Layer> ENABLED = EnumSet.allOf(Layer.class);

    private LayerSwitch() {}

    public static boolean isEnabled(Layer layer) {
        return ENABLED.contains(layer);
    }

    public static void enable(Layer layer) {
        ENABLED.add(layer);
        System.out.println("    [SWITCH] Capa " + layer + " ACTIVADA");
    }

    public static void disable(Layer layer) {
        ENABLED.remove(layer);
        System.out.println("    [SWITCH] Capa " + layer + " DESACTIVADA");
    }

    public static void ensureEnabled(Layer layer) {
        if (!isEnabled(layer)) {
            System.out.println("    >>> [BLOQUEO] " + layer + " esta DESHABILITADA -> se rompe la cadena de capas");
            throw new LayerDisabledException(layer);
        }
    }
}
