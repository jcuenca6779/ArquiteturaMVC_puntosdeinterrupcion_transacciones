package util;

public class LayerDisabledException extends RuntimeException {

    private final Layer layer;

    public LayerDisabledException(Layer layer) {
        super("La capa " + layer + " esta deshabilitada. La capa anterior no puede continuar.");
        this.layer = layer;
    }

    public Layer getLayer() {
        return layer;
    }
}
