package gtnhqol.dashboard.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * Snaps a dragged element to other elements: lining up their edges and centers, or sitting right next to them. Each
 * axis takes the closest spot within the snap distance, or stays where it is, and remembers the line it lined up with.
 */
public final class ElementSnap {

    private final HudBounds moving;
    private final int distance;
    private final int minX;
    private final int minY;
    private final int maxX;
    private final int maxY;
    private int x;
    private int y;
    private int distanceX;
    private int distanceY;
    private int lineX;
    private int lineY;
    private HudBounds otherX;
    private HudBounds otherY;

    /**
     * moving is where the element would be without snapping. Spots for its top left corner outside min and max are
     * skipped, since the element could not get there.
     */
    public ElementSnap(HudBounds moving, int distance, int minX, int minY, int maxX, int maxY) {
        this.moving = moving;
        this.distance = distance;
        this.minX = minX;
        this.minY = minY;
        this.maxX = maxX;
        this.maxY = maxY;
        x = moving.x;
        y = moving.y;
        distanceX = distance + 1;
        distanceY = distance + 1;
    }

    /**
     * Side by side only counts when the elements are level with each other, so far away elements do not pull it over.
     */
    public void consider(HudBounds other, int sideGap) {
        boolean levelY = moving.y < other.getBottom() + distance && moving.getBottom() > other.y - distance;
        boolean levelX = moving.x < other.getRight() + distance && moving.getRight() > other.x - distance;
        int lineShift = sideGap > 0 ? 0 : 1;
        considerX(other.x, other.x - 1, other);
        considerX(other.getRight() - moving.width, other.getRight(), other);
        considerX(other.x + (other.width - moving.width) / 2, other.x + other.width / 2, other);
        if (levelY) {
            considerX(other.getRight() + sideGap, other.getRight() - lineShift, other);
            considerX(other.x - moving.width - sideGap, other.x - 1 + lineShift, other);
        }
        considerY(other.y, other.y - 1, other);
        considerY(other.getBottom() - moving.height, other.getBottom(), other);
        considerY(other.y + (other.height - moving.height) / 2, other.y + other.height / 2, other);
        if (levelX) {
            considerY(other.getBottom() + sideGap, other.getBottom() - lineShift, other);
            considerY(other.y - moving.height - sideGap, other.y - 1 + lineShift, other);
        }
    }

    private void considerX(int spot, int line, HudBounds other) {
        int gap = Math.abs(moving.x - spot);
        if (gap < distanceX && spot >= minX && spot <= maxX) {
            distanceX = gap;
            x = spot;
            lineX = line;
            otherX = other;
        }
    }

    private void considerY(int spot, int line, HudBounds other) {
        int gap = Math.abs(moving.y - spot);
        if (gap < distanceY && spot >= minY && spot <= maxY) {
            distanceY = gap;
            y = spot;
            lineY = line;
            otherY = other;
        }
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public boolean snappedX() {
        return distanceX <= distance;
    }

    public boolean snappedY() {
        return distanceY <= distance;
    }

    /** A line along the edge it lined up with, from one element to the other, where an axis snapped. */
    public List<HudBounds> getGuides() {
        List<HudBounds> guides = new ArrayList<>(2);
        if (snappedX()) {
            int top = Math.min(y, otherX.y) - 1;
            int bottom = Math.max(y + moving.height, otherX.getBottom()) + 1;
            guides.add(new HudBounds(lineX, top, 1, bottom - top));
        }
        if (snappedY()) {
            int left = Math.min(x, otherY.x) - 1;
            int right = Math.max(x + moving.width, otherY.getRight()) + 1;
            guides.add(new HudBounds(left, lineY, right - left, 1));
        }
        return guides;
    }

    /**
     * Pulls the position onto the screen edges or the center line when it is close to them. Otherwise, if the grid is
     * on, pulls either edge of the element onto a close grid line. Grid lines start from the screen center.
     */
    public static int snapToScreen(int position, int elementSize, int screenSize, int distance, int gridSize,
            boolean grid) {
        int centered = (screenSize - elementSize) / 2;
        int farEdge = screenSize - elementSize;
        if (Math.abs(position) <= distance) {
            return 0;
        }
        if (Math.abs(position - farEdge) <= distance) {
            return farEdge;
        }
        if (Math.abs(position - centered) <= distance) {
            return centered;
        }
        if (!grid) {
            return position;
        }
        int startOnGrid = nearestGridLine(position, screenSize, gridSize);
        int endOnGrid = nearestGridLine(position + elementSize, screenSize, gridSize) - elementSize;
        int startDistance = Math.abs(position - startOnGrid);
        int endDistance = Math.abs(position - endOnGrid);
        if (startDistance <= endDistance && startDistance <= distance) {
            return startOnGrid;
        }
        return endDistance <= distance ? endOnGrid : position;
    }

    private static int nearestGridLine(int position, int screenSize, int gridSize) {
        int center = screenSize / 2;
        return center + Math.round((position - center) / (float) gridSize) * gridSize;
    }
}
