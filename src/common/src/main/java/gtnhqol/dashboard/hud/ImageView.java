package gtnhqol.dashboard.hud;

/** Zooming into a picture element and moving around in it. The view is kept inside the picture. */
public final class ImageView {

    private static final float MAX_ZOOM = 16;
    private static final float ZOOM_STEP = 1.25f;

    private ImageView() {
    }

    /** Toward the mouse, so the part of the picture under it stays there. Positive steps zoom in. */
    public static void zoom(HudElement element, HudBounds bounds, int mouseX, int mouseY, int steps) {
        float zoom = HudLayout.getZoom(element);
        float newZoom = Math.max(1, Math.min(MAX_ZOOM, zoom * (float) Math.pow(ZOOM_STEP, steps)));
        float mouseFractionX = (mouseX - bounds.x) / (float) bounds.width;
        float mouseFractionY = (mouseY - bounds.y) / (float) bounds.height;
        float pointX = HudLayout.getViewX(element) + (mouseFractionX - 0.5f) / zoom;
        float pointY = HudLayout.getViewY(element) + (mouseFractionY - 0.5f) / zoom;
        setView(element, newZoom, pointX - (mouseFractionX - 0.5f) / newZoom,
                pointY - (mouseFractionY - 0.5f) / newZoom);
    }

    /** Drags the picture along with the mouse. */
    public static void pan(HudElement element, HudBounds bounds, int movedX, int movedY) {
        float zoom = HudLayout.getZoom(element);
        if (zoom > 1) {
            setView(element, zoom, HudLayout.getViewX(element) - movedX / (float) bounds.width / zoom,
                    HudLayout.getViewY(element) - movedY / (float) bounds.height / zoom);
        }
    }

    public static void reset(HudElement element) {
        HudLayout.setZoom(element, 1, 0.5f, 0.5f);
    }

    /** Kept inside the picture, so no empty space shows at the edges. */
    private static void setView(HudElement element, float zoom, float viewX, float viewY) {
        float half = 0.5f / zoom;
        HudLayout.setZoom(element, zoom, Math.max(half, Math.min(1 - half, viewX)),
                Math.max(half, Math.min(1 - half, viewY)));
    }
}
