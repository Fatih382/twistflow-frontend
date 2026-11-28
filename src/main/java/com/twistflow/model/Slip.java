    package com.twistflow.model;

    import java.util.List;

    /** Slip upah borongan satu pengrajin. */
    public record Slip(String number, String period, String craftsmanName, String subtitle, List<SlipLine> lines, long total, int rejectedPcs, boolean paid) {
    }
