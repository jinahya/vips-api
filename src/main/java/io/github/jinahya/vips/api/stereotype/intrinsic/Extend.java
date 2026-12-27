package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.enums.VipsExtend;

/**
 * How new pixels around an image are filled (libvips' {@code VipsExtend}).
 */
public enum Extend {

    /**
     * With the {@code background} colour.
     */
    BACKGROUND(VipsExtend.EXTEND_BACKGROUND),

    /**
     * With copies of the edge pixels.
     */
    COPY(VipsExtend.EXTEND_COPY),

    /**
     * With the image repeated (tiled).
     */
    REPEAT(VipsExtend.EXTEND_REPEAT),

    /**
     * With the image mirrored.
     */
    MIRROR(VipsExtend.EXTEND_MIRROR);

    Extend(final VipsExtend extend) {
        this.extend = extend;
    }

    final VipsExtend extend;
}
