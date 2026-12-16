package com.abrinsky.brineworks.hydrology;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java de-icing salt logic for melting snow and ice patches cleanly.
 */
public final class DeicingLogic {
    private DeicingLogic() {
    }

    public enum ColdBlockKind {
        NONE,
        SNOW,
        ICE
    }

    public enum MeltOutcome {
        NONE,
        TO_AIR,
        TO_WATER
    }

    public record Offset(int dx, int dz) {
    }

    /**
     * Returns all horizontal offsets in a square patch of side (2 * radius + 1).
     * For radius = 1, returns 9 offsets (a clean 3x3 patch).
     */
    public static List<Offset> computePatchOffsets(int radius) {
        int clamped = Math.max(0, radius);
        List<Offset> offsets = new ArrayList<>((2 * clamped + 1) * (2 * clamped + 1));
        for (int dx = -clamped; dx <= clamped; dx++) {
            for (int dz = -clamped; dz <= clamped; dz++) {
                offsets.add(new Offset(dx, dz));
            }
        }
        return offsets;
    }

    public static MeltOutcome determineOutcome(ColdBlockKind kind, boolean ultraWarmDimension) {
        return switch (kind) {
            case SNOW -> MeltOutcome.TO_AIR;
            case ICE -> ultraWarmDimension ? MeltOutcome.TO_AIR : MeltOutcome.TO_WATER;
            case NONE -> MeltOutcome.NONE;
        };
    }
}
