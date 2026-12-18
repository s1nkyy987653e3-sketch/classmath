package ru.classmath.classroom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.state.property.Properties;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Builds a compact first-pass replica of the photographed classroom on first entry. */
public final class ClassMathMap {
    public static final int FLOOR_Y = 63;
    private static final int X_MIN = -16, X_MAX = 16, Z_MIN = -14, Z_MAX = 16;
    private static final BlockPos MAP_MARKER = new BlockPos(X_MAX, FLOOR_Y - 1, Z_MAX);

    private ClassMathMap() { }

    public static void enter(ServerWorld world, ServerPlayerEntity player) {
        if (!ClassMathOptions.startRequested && !ClassMathOptions.inWorldSession) return;
        if (!world.getBlockState(MAP_MARKER).isOf(Blocks.LODESTONE)) build(world);
        ClassMathOptions.inWorldSession = true;
        ClassMathOptions.startRequested = false;
        if (ClassMathGame.phase() == ClassMathGame.Phase.ACTIVE || ClassMathGame.phase() == ClassMathGame.Phase.ENDED) {
            sendToLobby(world, player);
            player.sendMessage(Text.literal("§eРаунд уже идёт или завершён. Дождись следующего раунда."), false);
            return;
        }
        int joined = world.getPlayers().size();
        int required = ClassMathOptions.coop ? ClassMathOptions.players : 1;
        if (joined < required) {
            for (ServerPlayerEntity waiting : world.getPlayers()) {
                sendToLobby(world, waiting);
                waiting.sendMessage(Text.literal("§fОжидаем игроков §a" + joined + "§7/§f" + required), true);
                ClassMathNetwork.sendWaiting(waiting, joined, required);
            }
            return;
        }
        ClassMathGame.begin(world);
    }

    public static void sendParticipantsToSeats(ServerWorld world) {
        for (ServerPlayerEntity participant : world.getPlayers()) sendToSeat(world, participant);
    }

    private static void sendToSeat(ServerWorld world, ServerPlayerEntity player) {
        int seat = Math.floorMod(world.getPlayers().indexOf(player), 4);
        double[] xs = {-9.0, -7.0, -1.0, 1.0};
        player.teleport(world, xs[seat], FLOOR_Y + 1, 9.5, 180.0f, 0.0f);
        player.sendMessage(Text.literal("§aКабинет математики §7• §fместо " + (seat + 1)), true);
    }

    public static void sendToLobby(ServerWorld world, ServerPlayerEntity player) {
        player.teleport(world, 27.5, FLOOR_Y + 1, 0.5, 180.0f, 0.0f);
    }

    private static void build(ServerWorld world) {
        BlockState floor = Blocks.SMOOTH_STONE.getDefaultState();
        BlockState wall = Blocks.WHITE_CONCRETE.getDefaultState();
        BlockState greenWall = Blocks.GREEN_TERRACOTTA.getDefaultState();
        BlockState ceiling = Blocks.QUARTZ_BLOCK.getDefaultState();
        for (int x = X_MIN; x <= X_MAX; x++) for (int z = Z_MIN; z <= Z_MAX; z++) {
            world.setBlockState(new BlockPos(x, FLOOR_Y, z), floor, Block.NOTIFY_ALL);
            world.setBlockState(new BlockPos(x, FLOOR_Y + 7, z), ceiling, Block.NOTIFY_ALL);
        }
        for (int y = FLOOR_Y + 1; y < FLOOR_Y + 7; y++) {
            for (int x = X_MIN; x <= X_MAX; x++) {
                world.setBlockState(new BlockPos(x, y, Z_MIN), x > -6 && x < 7 && y < FLOOR_Y + 5 ? greenWall : wall, Block.NOTIFY_ALL);
                world.setBlockState(new BlockPos(x, y, Z_MAX), wall, Block.NOTIFY_ALL);
            }
            for (int z = Z_MIN; z <= Z_MAX; z++) {
                world.setBlockState(new BlockPos(X_MIN, y, z), wall, Block.NOTIFY_ALL);
                // A wide window bank along the classroom's right-hand wall.
                BlockState right = y >= FLOOR_Y + 2 && y <= FLOOR_Y + 5 && z > -10 && z < 12
                        ? Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState() : wall;
                world.setBlockState(new BlockPos(X_MAX, y, z), right, Block.NOTIFY_ALL);
            }
        }
        // Green feature wall and front teaching area.
        for (int x = -7; x <= 7; x++) for (int y = FLOOR_Y + 2; y <= FLOOR_Y + 4; y++)
            world.setBlockState(new BlockPos(x, y, Z_MIN + 1), Blocks.GREEN_TERRACOTTA.getDefaultState(), Block.NOTIFY_ALL);
        put(world, "chalkboard", 0, FLOOR_Y + 2, Z_MIN + 2, Direction.SOUTH);
        world.setBlockState(new BlockPos(-7, FLOOR_Y + 1, Z_MIN + 2), Blocks.BLACK_CONCRETE.getDefaultState(), Block.NOTIFY_ALL);
        world.setBlockState(new BlockPos(-7, FLOOR_Y + 2, Z_MIN + 2), Blocks.BLACK_CONCRETE.getDefaultState(), Block.NOTIFY_ALL);
        put(world, "teacher_desk", 0, FLOOR_Y + 1, Z_MIN + 5, Direction.SOUTH);
        put(world, "teacher_chair", 0, FLOOR_Y + 1, Z_MIN + 7, Direction.SOUTH);
        // Rows of paired student desks face the board; each oversized model spans a wider footprint.
        for (int row = 0; row < 4; row++) for (int col = 0; col < 3; col++) {
            int x = -10 + col * 8;
            int z = -3 + row * 5;
            put(world, "student_desk", x, FLOOR_Y + 1, z, Direction.NORTH);
            put(world, "student_chair", x, FLOOR_Y + 1, z + 2, Direction.NORTH);
            put(world, "student_chair", x + 2, FLOOR_Y + 1, z + 2, Direction.NORTH);
        }
        // Storage at the back, plus ceiling lights and a clock.
        for (int x = -8; x <= 8; x += 4) put(world, "cabinet", x, FLOOR_Y + 1, 13, Direction.NORTH);
        for (int x = -11; x <= 11; x += 7) for (int z = -8; z <= 8; z += 8)
            put(world, "ceiling_light", x, FLOOR_Y + 6, z, Direction.NORTH);
        put(world, "wall_clock", 12, FLOOR_Y + 4, Z_MIN + 1, Direction.NORTH);
        // Entry opening on the rear wall.
        for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++) for (int x = -1; x <= 1; x++)
            world.setBlockState(new BlockPos(x, y, Z_MAX), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        // Give the world a simple clear approach; the map is deliberately self-contained.
        for (int x = -2; x <= 2; x++) for (int z = Z_MAX + 1; z <= Z_MAX + 5; z++)
            world.setBlockState(new BlockPos(x, FLOOR_Y, z), Blocks.SMOOTH_STONE.getDefaultState(), Block.NOTIFY_ALL);
        buildLobby(world);
        buildLobbyCorridor(world);
        world.setBlockState(MAP_MARKER, Blocks.LODESTONE.getDefaultState(), Block.NOTIFY_ALL);
        spawnTeacher(world, 0.5, FLOOR_Y + 1, -7.5);
        spawnStudent(world, -12.5, FLOOR_Y + 1, -7.5);
        spawnStudent(world, 12.5, FLOOR_Y + 1, 1.5);
        spawnStudent(world, -12.5, FLOOR_Y + 1, 8.5);
    }

    private static void buildLobby(ServerWorld world) {
        for (int x = 21; x <= 34; x++) for (int z = -7; z <= 7; z++) {
            world.setBlockState(new BlockPos(x, FLOOR_Y, z), Blocks.POLISHED_ANDESITE.getDefaultState(), Block.NOTIFY_ALL);
            if (x == 21 || x == 34 || z == -7 || z == 7) {
                world.setBlockState(new BlockPos(x, FLOOR_Y + 1, z), Blocks.GREEN_TERRACOTTA.getDefaultState(), Block.NOTIFY_ALL);
                world.setBlockState(new BlockPos(x, FLOOR_Y + 2, z), Blocks.WHITE_CONCRETE.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
        for (int x = 23; x <= 32; x += 3) {
            world.setBlockState(new BlockPos(x, FLOOR_Y + 1, -6), Blocks.SEA_LANTERN.getDefaultState(), Block.NOTIFY_ALL);
            world.setBlockState(new BlockPos(x, FLOOR_Y + 1, 6), Blocks.SEA_LANTERN.getDefaultState(), Block.NOTIFY_ALL);
        }
        for (int x = 24; x <= 31; x++) for (int z = -5; z <= 5; z++)
            world.setBlockState(new BlockPos(x, FLOOR_Y + 5, z), Blocks.QUARTZ_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
        world.setBlockState(new BlockPos(29, FLOOR_Y + 1, 0), Blocks.EMERALD_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
        world.setBlockState(new BlockPos(32, FLOOR_Y + 1, 1), Blocks.GOLD_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
        world.setBlockState(new BlockPos(32, FLOOR_Y + 1, -2), Blocks.LAPIS_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
    }

    private static void buildLobbyCorridor(ServerWorld world) {
        for (int z = -2; z <= 2; z++) for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++)
            world.setBlockState(new BlockPos(X_MAX, y, z), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        for (int x = X_MAX; x <= 21; x++) for (int z = -2; z <= 2; z++) {
            world.setBlockState(new BlockPos(x, FLOOR_Y, z), Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), Block.NOTIFY_ALL);
            for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++) {
                boolean side = (z == -2 || z == 2) && x != X_MAX && x != 21;
                world.setBlockState(new BlockPos(x, y, z), side ? Blocks.WHITE_CONCRETE.getDefaultState() : Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
        for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++)
            world.setBlockState(new BlockPos(21, y, 0), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
    }

    private static void put(ServerWorld world, String id, int x, int y, int z, Direction facing) {
        Block block = Registries.BLOCK.get(new Identifier(ClassMathMod.MOD_ID, id));
        BlockState state = block.getDefaultState();
        if (state.contains(Properties.HORIZONTAL_FACING)) state = state.with(Properties.HORIZONTAL_FACING, facing);
        world.setBlockState(new BlockPos(x, y, z), state, Block.NOTIFY_ALL);
    }

    private static void spawnTeacher(ServerWorld world, double x, double y, double z) {
        VillagerEntity teacher = EntityType.VILLAGER.create(world);
        if (teacher == null) return;
        teacher.refreshPositionAndAngles(x, y, z, 180.0f, 0.0f);
        teacher.setAiDisabled(true);
        teacher.setCustomName(Text.literal("§fУчитель математики"));
        teacher.setCustomNameVisible(true);
        teacher.setPersistent();
        world.spawnEntity(teacher);
    }

    private static void spawnStudent(ServerWorld world, double x, double y, double z) {
        VillagerEntity student = EntityType.VILLAGER.create(world);
        if (student == null) return;
        student.refreshPositionAndAngles(x, y, z, 0, 0);
        student.setAiDisabled(true);
        student.setCustomName(Text.literal("§7Ученик 9 «Б»"));
        student.setCustomNameVisible(false);
        student.setPersistent();
        world.spawnEntity(student);
    }
}
