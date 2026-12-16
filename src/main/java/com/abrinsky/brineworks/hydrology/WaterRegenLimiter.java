package com.abrinsky.brineworks.hydrology;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Pure-Java rate limiter for vanilla water source regeneration.
 * Enforces both a per-position cooldown and an optional per-chunk trickle cooldown so
 * slow hand-bucketing feels completely normal while rapid industrial pumps drain small puddles.
 */
public final class WaterRegenLimiter {
    private static final int PRUNE_THRESHOLD = 4096;

    private final Map<String, DimensionState> dimensions = new HashMap<>();

    public synchronized boolean tryAllowRegen(
            String dimensionKey,
            long posKey,
            long chunkKey,
            long nowTick,
            int posCooldownTicks,
            int chunkCooldownTicks
    ) {
        DimensionState state = dimensions.computeIfAbsent(dimensionKey, k -> new DimensionState());

        Long lastPosTick = state.posLastRegen.get(posKey);
        if (lastPosTick != null && nowTick - lastPosTick < posCooldownTicks) {
            return false;
        }

        if (chunkCooldownTicks > 0) {
            Long lastChunkTick = state.chunkLastRegen.get(chunkKey);
            if (lastChunkTick != null && nowTick - lastChunkTick < chunkCooldownTicks) {
                return false;
            }
        }

        state.posLastRegen.put(posKey, nowTick);
        if (chunkCooldownTicks > 0) {
            state.chunkLastRegen.put(chunkKey, nowTick);
        }

        if (state.posLastRegen.size() > PRUNE_THRESHOLD) {
            pruneOldEntries(state, nowTick, Math.max(posCooldownTicks, chunkCooldownTicks));
        }

        return true;
    }

    public synchronized long getRemainingPosCooldown(String dimensionKey, long posKey, long nowTick, int posCooldownTicks) {
        DimensionState state = dimensions.get(dimensionKey);
        if (state == null) {
            return 0L;
        }
        Long last = state.posLastRegen.get(posKey);
        if (last == null) {
            return 0L;
        }
        long elapsed = nowTick - last;
        return elapsed >= posCooldownTicks ? 0L : (posCooldownTicks - elapsed);
    }

    public synchronized long getRemainingChunkCooldown(String dimensionKey, long chunkKey, long nowTick, int chunkCooldownTicks) {
        if (chunkCooldownTicks <= 0) {
            return 0L;
        }
        DimensionState state = dimensions.get(dimensionKey);
        if (state == null) {
            return 0L;
        }
        Long last = state.chunkLastRegen.get(chunkKey);
        if (last == null) {
            return 0L;
        }
        long elapsed = nowTick - last;
        return elapsed >= chunkCooldownTicks ? 0L : (chunkCooldownTicks - elapsed);
    }

    public synchronized void clearDimension(String dimensionKey) {
        dimensions.remove(dimensionKey);
    }

    public synchronized void clearAll() {
        dimensions.clear();
    }

    public synchronized int trackedPositionCount(String dimensionKey) {
        DimensionState state = dimensions.get(dimensionKey);
        return state == null ? 0 : state.posLastRegen.size();
    }

    private static void pruneOldEntries(DimensionState state, long nowTick, int maxCooldown) {
        long cutoff = nowTick - Math.max(1, maxCooldown);
        Iterator<Map.Entry<Long, Long>> posIt = state.posLastRegen.entrySet().iterator();
        while (posIt.hasNext()) {
            if (posIt.next().getValue() <= cutoff) {
                posIt.remove();
            }
        }
        Iterator<Map.Entry<Long, Long>> chunkIt = state.chunkLastRegen.entrySet().iterator();
        while (chunkIt.hasNext()) {
            if (chunkIt.next().getValue() <= cutoff) {
                chunkIt.remove();
            }
        }
    }

    private static final class DimensionState {
        final Map<Long, Long> posLastRegen = new HashMap<>();
        final Map<Long, Long> chunkLastRegen = new HashMap<>();
    }
}
