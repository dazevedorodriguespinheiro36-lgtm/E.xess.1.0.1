package com.exess.mod;

import com.exess.mod.entity.BishopEntity;
import com.exess.mod.entity.KnightEntity;
import com.exess.mod.entity.MittensEntity;
import com.exess.mod.entity.PawnEntity;
import com.exess.mod.entity.QueenEntity;
import com.exess.mod.entity.RookEntity;
import com.exess.mod.util.Spots;
import com.exess.mod.world.ExessData;
import com.exess.mod.world.HoleTask;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExessMod.MODID)
public class ServerEvents {
    /** Jogadores que entraram e estao esperando o 1 minuto da Mittens. */
    private static final Map<UUID, Long> JOINED = new HashMap<>();
    /** Jogadores para quem a mensagem "Mittens entrou no jogo" ja saiu nesta sessao. */
    private static final Set<UUID> ANNOUNCED = new HashSet<>();
    private static final Map<UUID, Integer> DIG = new HashMap<>();

    // ------------------------------------------------------------ entrada / saida

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            JOINED.put(sp.getUUID(), sp.serverLevel().getServer().overworld().getGameTime());
            ANNOUNCED.remove(sp.getUUID());
            DIG.remove(sp.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        JOINED.remove(id);
        ANNOUNCED.remove(id);
        DIG.remove(id);
    }

    // ------------------------------------------------------------ cavar atrai a Mittens

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer sp)) {
            return;
        }
        UUID id = sp.getUUID();
        if (!ANNOUNCED.contains(id)) {
            return;
        }
        ServerLevel sl = sp.serverLevel();
        if (sl.canSeeSky(sp.blockPosition())) {
            return;
        }
        int count = DIG.merge(id, 1, Integer::sum);
        if (count < Balance.DIG_BLOCKS_FOR_CHANCE) {
            return;
        }
        DIG.put(id, 0);
        if (sl.random.nextFloat() < Balance.DIG_CHASE_CHANCE && !exists(sl, MittensEntity.class)) {
            chaseBehind(sl, sp);
        }
    }

    /** A Mittens aparece atras do jogador, no tunel, e vai atras dele. */
    private static void chaseBehind(ServerLevel sl, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        double hx = look.x;
        double hz = look.z;
        double len = Math.sqrt(hx * hx + hz * hz);
        if (len < 0.01D) {
            return;
        }
        hx /= len;
        hz /= len;
        for (int d : new int[]{6, 5, 7, 4}) {
            int x = (int) Math.floor(p.getX() - hx * d);
            int z = (int) Math.floor(p.getZ() - hz * d);
            Integer y = Spots.findStandY(sl, x, z, p.blockPosition().getY(), 2);
            if (y != null) {
                MittensEntity m = ModEntities.MITTENS.get().spawn(sl, new BlockPos(x, y, z), MobSpawnType.EVENT);
                if (m != null) {
                    m.setChase(true);
                }
                return;
            }
        }
    }

    // ------------------------------------------------------------ relogio do mundo

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide) {
            return;
        }
        if (!(event.level instanceof ServerLevel sl) || sl.dimension() != Level.OVERWORLD) {
            return;
        }
        HoleTask.tick(sl);
        if (sl.getGameTime() % Balance.CHECK_INTERVAL != 0) {
            return;
        }
        List<ServerPlayer> players = sl.players().stream().filter(p -> !p.isSpectator()).toList();
        if (players.isEmpty()) {
            return;
        }
        ExessData data = ExessData.get(sl);
        RandomSource r = sl.random;
        long now = sl.getGameTime();
        long dayTime = sl.getDayTime();
        long day = dayTime / 24000L;
        boolean night = (dayTime % 24000L) >= 13000L;
        ServerPlayer rnd = players.get(r.nextInt(players.size()));

        mittensJoin(sl, data, players, now, r);
        mittensSpawn(sl, data, players, now, r);

        if (night) {
            // Peao
            if (r.nextFloat() < Balance.PAWN_CHANCE && data.queenAt < 0L
                    && !exists(sl, PawnEntity.class) && !exists(sl, QueenEntity.class)) {
                BlockPos pos = Spots.around(sl, rnd, 18, 26, r);
                if (pos != null) {
                    ModEntities.PAWN.get().spawn(sl, pos, MobSpawnType.EVENT);
                }
            }
            // Rainha: evento marcado pelo Peao
            if (data.queenAt >= 0L && now >= data.queenAt && !exists(sl, QueenEntity.class)) {
                ServerPlayer target = rnd;
                for (ServerPlayer p : players) {
                    if (p.getUUID().equals(data.queenTarget)) {
                        target = p;
                    }
                }
                BlockPos pos = Spots.around(sl, target, 20, 28, r);
                if (pos != null) {
                    ModEntities.QUEEN.get().spawn(sl, pos, MobSpawnType.EVENT);
                    data.queenAt = -1L;
                    data.setDirty();
                }
            }
            // Torre: 3 dias + 1 minuto, em cavernas
            if (day >= Balance.ROOK_DAY) {
                long ready = data.timer("rook_ready", -1L);
                if (ready < 0L) {
                    data.setTimer("rook_ready", now + Balance.ROOK_WAIT_TICKS);
                } else if (now >= ready && now >= data.timer("rook_cool", 0L) && !exists(sl, RookEntity.class)) {
                    BlockPos pos = Spots.cave(sl, rnd, 24, 48, r, 3);
                    if (pos != null) {
                        ModEntities.ROOK.get().spawn(sl, pos, MobSpawnType.EVENT);
                    }
                }
            }
            // Bispo: 4 dias
            if (day >= Balance.BISHOP_DAY && now >= data.timer("bishop_cool", 0L)
                    && r.nextFloat() < Balance.BISHOP_CHANCE && !exists(sl, BishopEntity.class)) {
                BlockPos pos = Spots.hidden(sl, rnd, 30, 48, r);
                if (pos != null) {
                    ModEntities.BISHOP.get().spawn(sl, pos, MobSpawnType.EVENT);
                    data.setTimer("bishop_cool", now + Balance.BISHOP_LIFETIME + Balance.BISHOP_COOLDOWN);
                }
            }
            // Cavalo: 5 dias
            if (day >= Balance.KNIGHT_DAY && now >= data.timer("knight_cool", 0L)
                    && r.nextFloat() < Balance.KNIGHT_CHANCE && !exists(sl, KnightEntity.class)) {
                BlockPos pos = Spots.around(sl, rnd, 22, 32, r);
                if (pos != null) {
                    ModEntities.KNIGHT.get().spawn(sl, pos, MobSpawnType.EVENT);
                    data.setTimer("knight_cool", now + Balance.KNIGHT_LIFETIME + Balance.KNIGHT_COOLDOWN);
                }
            }
        }

        // Fase final do Gato (dia 20 em diante): mexe no mundo
        if (data.catActive(sl)) {
            for (ServerPlayer p : players) {
                if (r.nextFloat() < Balance.CAT_EVENT_CHANCE) {
                    catEvent(sl, p, r);
                }
            }
        }
    }

    private static <T extends Entity> boolean exists(ServerLevel sl, Class<T> cls) {
        return !sl.getEntities(EntityTypeTest.forClass(cls), e -> true).isEmpty();
    }

    // ------------------------------------------------------------ Mittens

    /** 1 minuto depois de entrar: "Mittens entrou no jogo" em amarelo, como se fosse um jogador. */
    private static void mittensJoin(ServerLevel sl, ExessData data, List<ServerPlayer> players, long now, RandomSource r) {
        for (ServerPlayer p : players) {
            Long joined = JOINED.get(p.getUUID());
            if (joined != null && now - joined >= Balance.MITTENS_JOIN_DELAY) {
                JOINED.remove(p.getUUID());
                ANNOUNCED.add(p.getUUID());
                sl.getServer().getPlayerList().broadcastSystemMessage(
                        Component.literal("Mittens entrou no jogo").withStyle(ChatFormatting.YELLOW), false);
                data.setTimer("mittens_next", now + Balance.MITTENS_FIRST_MIN + r.nextInt(Balance.MITTENS_FIRST_RANDOM));
            }
        }
    }

    private static void mittensSpawn(ServerLevel sl, ExessData data, List<ServerPlayer> players, long now, RandomSource r) {
        ServerPlayer target = null;
        for (ServerPlayer p : players) {
            if (ANNOUNCED.contains(p.getUUID())) {
                target = p;
                break;
            }
        }
        if (target == null || now < data.timer("mittens_next", 0L) || exists(sl, MittensEntity.class)) {
            return;
        }
        BlockPos pos = mittensSpot(sl, target, r);
        if (pos != null) {
            ModEntities.MITTENS.get().spawn(sl, pos, MobSpawnType.EVENT);
            data.setTimer("mittens_next", now + Balance.MITTENS_GAP_MIN + r.nextInt(Balance.MITTENS_GAP_RANDOM));
        }
    }

    /** Sorteia COMO ela aparece: atras de arvore, nas costas, longe ou em caverna. */
    private static BlockPos mittensSpot(ServerLevel sl, ServerPlayer p, RandomSource r) {
        int roll = r.nextInt(100);
        BlockPos pos = null;
        if (roll < 25) {
            pos = Spots.behindTree(sl, p, r);
        } else if (roll < 45) {
            pos = behindPlayer(sl, p);
        } else if (roll >= 70 && !sl.canSeeSky(p.blockPosition())) {
            pos = Spots.cave(sl, p, 10, 40, r, 2);
        }
        if (pos == null) {
            pos = Spots.around(sl, p, 60, 90, r);
        }
        return pos;
    }

    private static BlockPos behindPlayer(ServerLevel sl, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        BlockPos pos = BlockPos.containing(p.getX() - look.x * 2.5D, p.getY(), p.getZ() - look.z * 2.5D);
        if (!sl.getBlockState(pos).isAir() || !sl.getBlockState(pos.above()).isAir()) {
            return null;
        }
        return pos;
    }

    // ------------------------------------------------------------ fase final do Gato

    private static void catEvent(ServerLevel sl, ServerPlayer p, RandomSource r) {
        int roll = r.nextInt(100);
        if (roll < 35) {
            if (!exists(sl, MittensEntity.class)) {
                BlockPos pos = behindPlayer(sl, p);
                if (pos != null) {
                    ModEntities.MITTENS.get().spawn(sl, pos, MobSpawnType.EVENT);
                }
            }
        } else if (roll < 60) {
            netherMobs(sl, p, r);
        } else if (roll < 80) {
            bedAndFire(sl, p, r);
        } else {
            HoleTask.start(p);
        }
    }

    private static void netherMobs(ServerLevel sl, ServerPlayer p, RandomSource r) {
        List<EntityType<? extends Mob>> types = List.of(
                EntityType.BLAZE, EntityType.WITHER_SKELETON, EntityType.MAGMA_CUBE, EntityType.ZOMBIFIED_PIGLIN);
        for (int i = 0; i < 3; i++) {
            BlockPos pos = Spots.around(sl, p, 6, 12, r);
            if (pos != null) {
                types.get(r.nextInt(types.size())).spawn(sl, pos, MobSpawnType.EVENT);
            }
        }
    }

    private static void bedAndFire(ServerLevel sl, ServerPlayer p, RandomSource r) {
        BlockPos bed = p.getRespawnPosition();
        if (bed == null || p.getRespawnDimension() != Level.OVERWORLD || !sl.hasChunkAt(bed)) {
            return;
        }
        BlockState s = sl.getBlockState(bed);
        if (s.is(BlockTags.BEDS)) {
            sl.destroyBlock(bed, false);
        }
        for (int i = 0; i < 60; i++) {
            BlockPos f = bed.offset(r.nextInt(17) - 8, r.nextInt(5) - 1, r.nextInt(17) - 8);
            if (sl.hasChunkAt(f) && sl.isEmptyBlock(f) && BaseFireBlock.canBePlacedAt(sl, f, Direction.UP)) {
                sl.setBlockAndUpdate(f, BaseFireBlock.getState(sl, f));
            }
        }
    }

    // ------------------------------------------------------------ comandos de teste

    /** /exess gato  |  /exess invocar <peao|rainha|torre|bispo|cavalo|mittens> */
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("exess")
                .requires(src -> src.hasPermission(2));

        root.then(Commands.literal("gato").executes(ctx -> {
            ServerLevel sl = ctx.getSource().getServer().overworld();
            ExessData d = ExessData.get(sl);
            d.catForce = true;
            d.setDirty();
            ctx.getSource().sendSuccess(() -> Component.literal("Fase final do Gato ligada."), true);
            return 1;
        }));

        LiteralArgumentBuilder<CommandSourceStack> summon = Commands.literal("invocar");
        for (String name : List.of("peao", "rainha", "torre", "bispo", "cavalo", "mittens")) {
            summon.then(Commands.literal(name).executes(ctx -> summon(ctx.getSource(), name)));
        }
        root.then(summon);
        event.getDispatcher().register(root);
    }

    private static int summon(CommandSourceStack src, String name) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ServerLevel sl = p.serverLevel();
        BlockPos pos = Spots.around(sl, p, 10, 16, sl.random);
        if (pos == null) {
            pos = p.blockPosition();
        }
        EntityType<? extends Mob> type = switch (name) {
            case "peao" -> ModEntities.PAWN.get();
            case "rainha" -> ModEntities.QUEEN.get();
            case "torre" -> ModEntities.ROOK.get();
            case "bispo" -> ModEntities.BISHOP.get();
            case "cavalo" -> ModEntities.KNIGHT.get();
            default -> ModEntities.MITTENS.get();
        };
        type.spawn(sl, pos, MobSpawnType.COMMAND);
        return 1;
    }
}
