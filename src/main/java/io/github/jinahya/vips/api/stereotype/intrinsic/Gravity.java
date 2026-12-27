package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.enums.VipsCompassDirection;

/**
 * Where to place one thing within another (libvips' {@code VipsCompassDirection}), e.g. an image on a larger canvas.
 */
public enum Gravity {

    /**
     * The centre.
     */
    CENTRE(VipsCompassDirection.COMPASS_DIRECTION_CENTRE),

    /**
     * The top edge, centred horizontally.
     */
    NORTH(VipsCompassDirection.COMPASS_DIRECTION_NORTH),

    /**
     * The top-right corner.
     */
    NORTH_EAST(VipsCompassDirection.COMPASS_DIRECTION_NORTH_EAST),

    /**
     * The right edge, centred vertically.
     */
    EAST(VipsCompassDirection.COMPASS_DIRECTION_EAST),

    /**
     * The bottom-right corner.
     */
    SOUTH_EAST(VipsCompassDirection.COMPASS_DIRECTION_SOUTH_EAST),

    /**
     * The bottom edge, centred horizontally.
     */
    SOUTH(VipsCompassDirection.COMPASS_DIRECTION_SOUTH),

    /**
     * The bottom-left corner.
     */
    SOUTH_WEST(VipsCompassDirection.COMPASS_DIRECTION_SOUTH_WEST),

    /**
     * The left edge, centred vertically.
     */
    WEST(VipsCompassDirection.COMPASS_DIRECTION_WEST),

    /**
     * The top-left corner.
     */
    NORTH_WEST(VipsCompassDirection.COMPASS_DIRECTION_NORTH_WEST);

    Gravity(final VipsCompassDirection direction) {
        this.direction = direction;
    }

    /**
     * Returns the left offset of something {@code inner} wide placed by this gravity in something {@code outer} wide.
     */
    int left(final int outer, final int inner) {
        return switch (this) {
            case NORTH_WEST, WEST, SOUTH_WEST -> 0;
            case NORTH, CENTRE, SOUTH -> (outer - inner) / 2;
            case NORTH_EAST, EAST, SOUTH_EAST -> outer - inner;
        };
    }

    /**
     * Returns the top offset of something {@code inner} high placed by this gravity in something {@code outer} high.
     */
    int top(final int outer, final int inner) {
        return switch (this) {
            case NORTH_WEST, NORTH, NORTH_EAST -> 0;
            case WEST, CENTRE, EAST -> (outer - inner) / 2;
            case SOUTH_WEST, SOUTH, SOUTH_EAST -> outer - inner;
        };
    }

    final VipsCompassDirection direction;
}
