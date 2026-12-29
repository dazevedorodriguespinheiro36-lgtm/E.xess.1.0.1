package com.exess.mod.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class Spots {

    /** Lugar no chao entre min e max blocos de distancia do centro. Pode retornar null. */
    public static BlockPos around(ServerLevel level, Entity center, int min, int max, RandomSource r) {
        for (int i = 0; i < 8; i++) {
            double ang = r.nextDouble() * Math.PI * 2.0;
            double dist = min + r.nextDouble() * (max - min);
            int x = Mth.floor(center.getX() + Math.cos(ang) * dist);
            int z = Mth.floor(center.getZ() + Math.sin(ang) * dist);
            if (!level.hasChunkAt(new BlockPos(x, 64, z))) {
                continue;
            }
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (!level.getFluidState(top.below()).isEmpty()) {
                continue;
            }
            return top;
        }
        return null;
    }

    /** True se uma criatura com essa altura cabe em pe aqui (chao solido, ar em cima, sem agua). */
    public static boolean standable(Level level, int x, int y, int z, int height) {
        if (level.isOutsideBuildHeight(y) || !level.hasChunkAt(new BlockPos(x, y, z))) {
            return false;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y - 1, z);
        if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
            return false;
        }
        for (int h = 0; h < height; h++) {
            p.set(x, y + h, z);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Procura a altura em que da para ficar em pe nessa coluna, perto de aroundY. Null se nao tem. */
    public static Integer findStandY(Level level, int x, int z, int aroundY, int height) {
        for (int i = 0; i <= 9; i++) {
            if (standable(level, x, aroundY + i, z, height)) {
                return aroundY + i;
            }
            if (i > 0 && standable(level, x, aroundY - i, z, height)) {
                return aroundY - i;
            }
        }
        return null;
    }

    /** Um lugar de caverna (embaixo da terra) perto do centro. Pode retornar null. */
    public static BlockPos cave(ServerLevel level, Entity center, int min, int max, RandomSource r, int height) {
        for (int i = 0; i < 80; i++) {
            int x = Mth.floor(center.getX() + (r.nextDouble() * 2.0 - 1.0) * max);
            int z = Mth.floor(center.getZ() + (r.nextDouble() * 2.0 - 1.0) * max);
            int y = Mth.floor(center.getY()) - 25 + r.nextInt(35);
            double dx = x - center.getX();
            double dz = z - center.getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < min || d > max) {
                continue;
            }
            if (!standable(level, x, y, z, height)) {
                continue;
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (level.canSeeSky(pos)) {
                continue;
            }
            if (y > level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 4) {
                continue;
            }
            return pos;
        }
        return null;
    }

    /** Um lugar escondido atras de uma arvore (do ponto de vista do jogador). Pode retornar null. */
    public static BlockPos behindTree(ServerLevel level, Entity player, RandomSource r) {
        for (int i = 0; i < 40; i++) {
            double ang = r.nextDouble() * Math.PI * 2.0;
            double dist = 16.0 + r.nextDouble() * 20.0;
            int x = Mth.floor(player.getX() + Math.cos(ang) * dist);
            int z = Mth.floor(player.getZ() + Math.sin(ang) * dist);
            if (!level.hasChunkAt(new BlockPos(x, 64, z))) {
                continue;
            }
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            BlockPos trunk = top.below();
            if (!level.getBlockState(trunk).is(BlockTags.LOGS)) {
                continue;
            }
            BlockPos base = trunk;
            for (int k = 0; k < 40 && level.getBlockState(base.below()).is(BlockTags.LOGS); k++) {
                base = base.below();
            }
            double ax = x - player.getX();
            double az = z - player.getZ();
            double len = Math.sqrt(ax * ax + az * az);
            if (len < 1.0) {
                continue;
            }
            int cx = x + (int) Math.round(ax / len * 1.6);
            int cz = z + (int) Math.round(az / len * 1.6);
            Integer y = findStandY(level, cx, cz, base.getY(), 2);
            if (y != null) {
                return new BlockPos(cx, y, cz);
            }
        }
        return null;
    }

    /** Um lugar fora da linha de visao do jogador (atras de morro, arvore, construcao). */
    public static BlockPos hidden(ServerLevel level, Player p, int min, int max, RandomSource r) {
        Vec3 eye = p.getEyePosition();
        BlockPos fallback = null;
        for (int i = 0; i < 14; i++) {
            BlockPos pos = around(level, p, min, max, r);
            if (pos == null) {
                continue;
            }
            if (fallback == null) {
                fallback = pos;
            }
            Vec3 target = Vec3.atCenterOf(pos).add(0.0, 1.5, 0.0);
            BlockHitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, p));
            if (hit.getType() != HitResult.Type.MISS) {
                return pos;
            }
        }
        return fallback;
    }
}
