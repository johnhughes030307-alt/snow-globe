package com.snowglobe.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Purely visual/audio winter effects. Everything is spawned locally on this
 * client only: other players and the server never see or hear any of it.
 */
final class WinterEffects {
    private WinterEffects() {}

    /** "Jingle Bells" (1857, public domain) chorus, as semitones relative to E. */
    private static final int[] JINGLE = {0, 0, 0, 0, 0, 0, 0, 3, -4, -2, 0};
    private static int noteIndex = 0;
    private static int sprintTicks = 0;
    private static int tickCount = 0;

    static void tick(Minecraft mc) {
        SnowGlobeConfig cfg = SnowGlobeConfig.get();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (!cfg.winterEffects || level == null || player == null) return;
        tickCount++;
        RandomSource random = level.getRandom();

        if (cfg.worldSnow && level.dimension() == Level.OVERWORLD) {
            worldSnow(level, player, random, cfg.snowDensity);
        }
        if (cfg.frostyBreath && tickCount % 5 == 0) {
            frostyBreath(level, random);
        }
        if (player.isSprinting() && player.onGround()) {
            sprintTicks++;
            if (cfg.sparkleTrail) sparkleTrail(level, player, random);
            if (cfg.jingleBells && sprintTicks % 6 == 0) jingle(level, player);
        } else {
            sprintTicks = 0;
            noteIndex = 0;
        }
    }

    /** Snowflakes drifting down around the player wherever the sky is open. */
    private static void worldSnow(ClientLevel level, Player player, RandomSource random, int density) {
        for (int i = 0; i < density; i++) {
            double x = player.getX() + (random.nextDouble() - 0.5) * 24.0;
            double z = player.getZ() + (random.nextDouble() - 0.5) * 24.0;
            double y = player.getY() + 6.0 + random.nextDouble() * 8.0;
            if (!level.canSeeSky(BlockPos.containing(x, y, z))) continue;
            level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z,
                    (random.nextDouble() - 0.5) * 0.02, -0.04 - random.nextDouble() * 0.03,
                    (random.nextDouble() - 0.5) * 0.02);
        }
    }

    /** Little white puffs from every nearby player's mouth in cold places. */
    private static void frostyBreath(ClientLevel level, RandomSource random) {
        for (Player p : level.players()) {
            // Each player breathes on their own ~2.5s rhythm.
            if ((tickCount / 5 + p.getId()) % 10 != 0) continue;
            boolean cold = level.getBiome(p.blockPosition()).value().getBaseTemperature() < 0.2F
                    || p.getY() > 140;
            if (!cold || p.isUnderWater()) continue;

            Vec3 look = p.getLookAngle();
            Vec3 mouth = p.getEyePosition().add(look.scale(0.6)).add(0, -0.15, 0);
            for (int i = 0; i < 3; i++) {
                level.addParticle(ParticleTypes.WHITE_SMOKE,
                        mouth.x + (random.nextDouble() - 0.5) * 0.1,
                        mouth.y + (random.nextDouble() - 0.5) * 0.1,
                        mouth.z + (random.nextDouble() - 0.5) * 0.1,
                        look.x * 0.03, 0.01, look.z * 0.03);
            }
        }
    }

    /** Glittery snow kicked up at your feet while sprinting. */
    private static void sparkleTrail(ClientLevel level, Player player, RandomSource random) {
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.SNOWFLAKE,
                    player.getX() + (random.nextDouble() - 0.5) * 0.6,
                    player.getY() + 0.1,
                    player.getZ() + (random.nextDouble() - 0.5) * 0.6,
                    0.0, 0.05 + random.nextDouble() * 0.05, 0.0);
        }
    }

    /** Plays the next note of Jingle Bells on a bell, only for you. */
    private static void jingle(ClientLevel level, Player player) {
        int semitone = JINGLE[noteIndex];
        noteIndex = (noteIndex + 1) % JINGLE.length;
        float pitch = (float) Math.pow(2.0, semitone / 12.0);
        level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.25F, pitch, false);
    }
}
