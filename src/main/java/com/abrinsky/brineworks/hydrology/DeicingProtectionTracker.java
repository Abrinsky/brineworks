package com.abrinsky.brineworks.hydrology;

import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Tracks recently de-iced positions so salted walkways resist refreezing for a configurable duration.
 */
public final class DeicingProtectionTracker {
    private static final int PRUNE_THRESHOLD = 4096;
    private static final Map<String, Map<Long, Long>> PROTECTED_UNTIL = new HashMap<>();

    private DeicingProtectionTracker() {
    }

    public static synchronized void markProtected(String dimensionKey, BlockPos pos, long nowTick, int durationTicks) {
        markProtected(dimensionKey, pos.asLong(), nowTick, durationTicks);
    }

    public static synchronized void markProtected(String dimensionKey, long posKey, long nowTick, int durationTicks) {
        if (durationTicks <= 0) {
            return;
        }
        Map<Long, Long> map = PROTECTED_UNTIL.computeIfAbsent(dimensionKey, k -> new HashMap<>());
        map.put(posKey, nowTick + durationTicks);
        if (map.size() > PRUNE_THRESHOLD) {
            prune(map, nowTick);
        }
    }

    public static synchronized boolean isProtected(String dimensionKey, long posKey, long nowTick) {
        Map<Long, Long> map = PROTECTED_UNTIL.get(dimensionKey);
        if (map == null) {
            return false;
        }
        Long expiry = map.get(posKey);
        if (expiry == null) {
            return false;
        }
        if (nowTick >= expiry) {
            map.remove(posKey);
            return false;
        }
        return true;
    }

    public static synchronized void clearDimension(String dimensionKey) {
        PROTECTED_UNTIL.remove(dimensionKey);
    }

    public static synchronized void clearAll() {
        PROTECTED_UNTIL.clear();
    }

    private static void prune(Map<Long, Long> map, long nowTick) {
        Iterator<Map.Entry<Long, Long>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue() <= nowTick) {
                it.remove();
            }
        }
    }
}
