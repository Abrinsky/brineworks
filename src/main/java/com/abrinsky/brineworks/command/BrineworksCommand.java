package com.abrinsky.brineworks.command;

import com.abrinsky.brineworks.BrineworksConfig;
import com.abrinsky.brineworks.hydrology.BrineworksEvents;
import com.abrinsky.brineworks.hydrology.EvaporationLogic;
import com.abrinsky.brineworks.hydrology.SalineBiomeDetector;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;

import java.util.Locale;

/**
 * Player-accessible hydrology diagnostic command:
 * - /brineworks info
 */
public final class BrineworksCommand {
    private BrineworksCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("brineworks")
                        .then(Commands.literal("info")
                                .executes(ctx -> info(ctx.getSource())))
        );
    }

    private static int info(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        Holder<Biome> biomeHolder = level.getBiome(pos);
        String biomeId = biomeHolder.unwrapKey()
                .map(key -> key.location().toString())
                .orElse("unknown");
        boolean saline = SalineBiomeDetector.isSalineBiome(biomeHolder);

        boolean rateLimitEnabled = BrineworksConfig.SERVER.enableRateLimitedWaterSources.get();
        int posCooldown = BrineworksConfig.SERVER.waterSourceRegenCooldownTicks.get();
        int chunkCooldown = BrineworksConfig.SERVER.waterSourceChunkCooldownTicks.get();
        String dimKey = level.dimension().location().toString();
        long now = level.getGameTime();
        long remPos = BrineworksEvents.WATER_REGEN_LIMITER.getRemainingPosCooldown(dimKey, pos.asLong(), now, posCooldown);
        long remChunk = BrineworksEvents.WATER_REGEN_LIMITER.getRemainingChunkCooldown(dimKey, ChunkPos.asLong(pos), now, chunkCooldown);

        Biome biome = biomeHolder.value();
        boolean canSeeSky = level.canSeeSky(pos.above());
        boolean isDay = level.isDay();
        boolean isRaining = level.isRainingAt(pos.above());
        double sunMult = EvaporationLogic.computeSunMultiplier(
                biome.getBaseTemperature(),
                biome.hasPrecipitation() ? 0.5F : 0.0F,
                canSeeSky,
                isDay,
                isRaining
        );

        String sunNote;
        if (sunMult <= 0.0) {
            if (!canSeeSky) {
                sunNote = "0.00x (Sheltered)";
            } else if (!isDay) {
                sunNote = "0.00x (Night)";
            } else {
                sunNote = "0.00x (Raining)";
            }
        } else {
            sunNote = String.format(Locale.ROOT, "%.2fx (Active Sunlight)", sunMult);
        }

        source.sendSuccess(() -> Component.literal("[Brineworks] Hydrology Info at "
                + pos.getX() + ", " + pos.getY() + ", " + pos.getZ())
                .withStyle(ChatFormatting.AQUA), false);

        source.sendSuccess(() -> Component.literal("  Biome: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(biomeId).withStyle(ChatFormatting.WHITE))
                .append(Component.literal(saline ? " [Saline Ocean/Beach]" : " [Freshwater]")
                        .withStyle(saline ? ChatFormatting.DARK_AQUA : ChatFormatting.GREEN)), false);

        String cooldownText = rateLimitEnabled
                ? "Enabled (pos " + posCooldown + "t, chunk " + chunkCooldown + "t; remaining pos=" + remPos + "t, chunk=" + remChunk + "t)"
                : "Disabled";
        source.sendSuccess(() -> Component.literal("  Water Source Rate Limit: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(cooldownText).withStyle(rateLimitEnabled ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY)), false);

        source.sendSuccess(() -> Component.literal("  Solar Evaporation Multiplier: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(sunNote).withStyle(sunMult > 0.0 ? ChatFormatting.GOLD : ChatFormatting.GRAY)), false);

        return 1;
    }
}
