package ru.classmath.classroom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.VillagerEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.state.property.Properties;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Builds a compact first-pass replica of the photographed classroom on first entry. */
public final class ClassMathMap {
    public static int FLOOR_Y = 63;
    private static final int X_MIN = -12, X_MAX = 12, Z_MIN = -10, Z_MAX = 12;
    private static final int LOBBY_X_MIN = 21, LOBBY_X_MAX = 34, LOBBY_Z_MIN = -14, LOBBY_Z_MAX = 0;
    private static final Map<UUID, ArmorStandEntity> seatAnchors = new HashMap<>();
    private static ArmorStandEntity teacherSeatAnchor;
    private static boolean teacherReturning;
    private static int spawnedStudentStyle;

    private ClassMathMap() { }

    public static void enter(ServerWorld world, ServerPlayerEntity player) {
        if (!ClassMathOptions.startRequested && !ClassMathOptions.inWorldSession) return;
        ClassMathNetwork.sendTransition(player, "ЗАГРУЗКА КЛАССА");
        if (!ClassMathOptions.inWorldSession) {
            int existingFloor = findExistingFloor(world);
            FLOOR_Y = existingFloor > 0 ? existingFloor : chooseFloorY(world);
        }
        if (!world.getBlockState(markerPos()).isOf(Blocks.LODESTONE)) build(world);
        ClassMathOptions.inWorldSession = true;
        ClassMathOptions.startRequested = false;
        if (ClassMathGame.phase() == ClassMathGame.Phase.ACTIVE || ClassMathGame.phase() == ClassMathGame.Phase.ENDED) {
            sendToLobby(world, player);
            player.sendMessage(Text.literal("§eРаунд уже идёт или завершён. Дождись следующего раунда."), false);
            return;
        }
        ensureClassroomActors(world);
        ensureTeacherSeated(world);
        ensureStudentsSeated(world);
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
        int seat = Math.floorMod(world.getPlayers().indexOf(player), 15);
        double[] xs = {-7.5, -0.5, 6.5, -7.5, -0.5, 6.5, -7.5, -0.5, 6.5, -7.5, -0.5, 6.5, -7.5, -0.5, 6.5};
        double[] zs = {11.5, 11.5, 11.5, 7.5, 7.5, 7.5, 3.5, 3.5, 3.5, -0.5, -0.5, -0.5, -4.5, -4.5, -4.5};
        double x = xs[seat], z = zs[seat];
        player.teleport(world, x, FLOOR_Y + 1, z, 180.0f, 0.0f);
        ArmorStandEntity oldAnchor = seatAnchors.remove(player.getUuid());
        if (oldAnchor != null) oldAnchor.discard();
        ArmorStandEntity anchor = newSeatAnchor(world, x, FLOOR_Y, z);
        if (anchor != null) {
            seatAnchors.put(player.getUuid(), anchor);
            player.startRiding(anchor, true);
        }
        player.sendMessage(Text.literal("§aКабинет математики §7• §fместо " + (seat + 1)), true);
    }

    public static void sendToLobby(ServerWorld world, ServerPlayerEntity player) {
        clearSeat(player.getUuid());
        player.stopRiding();
        player.teleport(world, 27.5, FLOOR_Y + 1, -7.5, 90.0f, 0.0f);
        player.setPose(EntityPose.STANDING);
    }

    public static void clearSeat(UUID playerId) {
        ArmorStandEntity anchor = seatAnchors.remove(playerId);
        if (anchor != null) anchor.discard();
    }

    public static void clearSeatAnchors() {
        for (ArmorStandEntity anchor : seatAnchors.values()) anchor.discard();
        seatAnchors.clear();
        if (teacherSeatAnchor != null) teacherSeatAnchor.discard();
        teacherSeatAnchor = null;
        teacherReturning = false;
    }

    private static ArmorStandEntity newSeatAnchor(ServerWorld world, double x, double y, double z) {
        ArmorStandEntity anchor = EntityType.ARMOR_STAND.create(world);
        if (anchor == null) return null;
        anchor.refreshPositionAndAngles(x, y, z, 180.0f, 0.0f);
        anchor.setInvisible(true);
        anchor.setNoGravity(true);
        anchor.setInvulnerable(true);
        anchor.setSilent(true);
        world.spawnEntity(anchor);
        return anchor;
    }

    private static void ensureClassroomActors(ServerWorld world) {
        Box room = new Box(X_MIN - 2, FLOOR_Y, Z_MIN - 2, X_MAX + 2, FLOOR_Y + 12, Z_MAX + 2);
        for (VillagerEntity old : world.getEntitiesByClass(VillagerEntity.class, room,
                v -> v.getCustomName() != null && (v.getCustomName().getString().contains("Ученик")
                        || v.getCustomName().getString().contains("Учитель")))) old.discard();
        java.util.List<ClassMathNpcEntity> actors = world.getEntitiesByClass(ClassMathNpcEntity.class, room, entity -> true);
        boolean hasTeacher = actors.stream().anyMatch(ClassMathNpcEntity::isTeacher);
        int students = (int) actors.stream().filter(entity -> !entity.isTeacher()).count();
        if (!hasTeacher) spawnTeacher(world, 0.5, FLOOR_Y + 1, -2.5);
        double[][] studentSeats = new double[15][2];
        int seatIndex = 0;
        for (int row = 0; row < 5; row++) for (int col = 0; col < 3; col++) {
            studentSeats[seatIndex][0] = -7.5 + col * 7;
            studentSeats[seatIndex][1] = -0.5 + row * 4;
            seatIndex++;
        }
        spawnedStudentStyle = students;
        for (int i = students; i < studentSeats.length; i++)
            spawnStudent(world, studentSeats[i][0], FLOOR_Y + 1, studentSeats[i][1]);
    }

    private static void ensureTeacherSeated(ServerWorld world) {
        for (ClassMathNpcEntity teacher : world.getEntitiesByClass(ClassMathNpcEntity.class,
                new Box(-16, FLOOR_Y, -16, 16, FLOOR_Y + 10, 16),
                v -> v.getCustomName() != null && v.getCustomName().getString().contains("Учитель"))) {
            seatTeacher(world, teacher);
            return;
        }
    }

    private static void ensureStudentsSeated(ServerWorld world) {
        for (ClassMathNpcEntity npc : world.getEntitiesByClass(ClassMathNpcEntity.class,
                new Box(-16, FLOOR_Y, -16, 16, FLOOR_Y + 10, 16),
                entity -> !entity.isTeacher())) {
            if (npc.getVehicle() != null) continue;
            ArmorStandEntity anchor = newSeatAnchor(world, npc.getX(), FLOOR_Y, npc.getZ());
            if (anchor != null) {
                npc.setAiDisabled(true);
                seatAnchors.put(npc.getUuid(), anchor);
                npc.startRiding(anchor, true);
            }
        }
    }

    private static void seatTeacher(ServerWorld world, ClassMathNpcEntity teacher) {
        if (teacher.getVehicle() != null) return;
        teacherSeatAnchor = newSeatAnchor(world, 0.5, FLOOR_Y, -2.5);
        if (teacherSeatAnchor != null) {
            teacher.setAiDisabled(true);
            teacher.startRiding(teacherSeatAnchor, true);
            teacherReturning = false;
        }
    }

    public static void releaseTeacherSeat(ClassMathNpcEntity teacher) {
        teacher.stopRiding();
        if (teacherSeatAnchor != null) teacherSeatAnchor.discard();
        teacherSeatAnchor = null;
        teacher.setAiDisabled(false);
    }

    public static void tickTeacherReturn(ServerWorld world) {
        if (!teacherReturning) return;
        for (ClassMathNpcEntity teacher : world.getEntitiesByClass(ClassMathNpcEntity.class,
                new Box(-16, FLOOR_Y, -16, 16, FLOOR_Y + 10, 16),
                v -> v.getCustomName() != null && v.getCustomName().getString().contains("Учитель"))) {
            if (teacher.squaredDistanceTo(0.5, FLOOR_Y + 1, -2.5) <= 2.25) {
                teacher.getNavigation().stop();
                seatTeacher(world, teacher);
            }
            return;
        }
        teacherReturning = false;
    }

    public static void teacherReturningToSeat() { teacherReturning = true; }

    private static void buildSupportPillars(ServerWorld world) {
        buildSupportGrid(world, X_MIN, X_MAX, Z_MIN, Z_MAX, 5);
        buildSupportGrid(world, LOBBY_X_MIN, LOBBY_X_MAX, LOBBY_Z_MIN, LOBBY_Z_MAX, 4);
        buildSupportGrid(world, X_MAX, LOBBY_X_MIN, -12, -8, 4);
    }

    private static void buildSupportGrid(ServerWorld world, int xMin, int xMax, int zMin, int zMax, int step) {
        for (int x = xMin; x <= xMax; x += step) for (int z = zMin; z <= zMax; z += step) {
            int surface = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);
            for (int y = surface; y < FLOOR_Y; y++)
                world.setBlockState(new BlockPos(x, y, z), Blocks.POLISHED_ANDESITE.getDefaultState(), Block.NOTIFY_ALL);
        }
        for (int x : new int[]{xMin, xMax}) for (int z = zMin; z <= zMax; z += step) {
            int surface = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);
            for (int y = surface; y < FLOOR_Y; y++)
                world.setBlockState(new BlockPos(x, y, z), Blocks.POLISHED_ANDESITE.getDefaultState(), Block.NOTIFY_ALL);
        }
        for (int z : new int[]{zMin, zMax}) for (int x = xMin; x <= xMax; x += step) {
            int surface = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);
            for (int y = surface; y < FLOOR_Y; y++)
                world.setBlockState(new BlockPos(x, y, z), Blocks.POLISHED_ANDESITE.getDefaultState(), Block.NOTIFY_ALL);
        }
    }

    private static BlockPos markerPos() { return new BlockPos(X_MAX - 1, FLOOR_Y - 1, Z_MAX); }

    private static int findExistingFloor(ServerWorld world) {
        int maxY = world.getTopY();
        for (int y = 40; y < maxY; y++)
            if (world.getBlockState(new BlockPos(X_MAX, y, Z_MAX)).isOf(Blocks.LODESTONE)) return y + 1;
        // Migrate worlds created by the older 33x31-block map whose marker was at (16, 62, 16).
        if (world.getBlockState(new BlockPos(16, 62, 16)).isOf(Blocks.LODESTONE)) return 63;
        return -1;
    }

    private static int chooseFloorY(ServerWorld world) {
        int highestSurface = 0;
        int minZ = Math.min(Z_MIN, LOBBY_Z_MIN);
        int maxZ = Math.max(Z_MAX, LOBBY_Z_MAX);
        for (int x = X_MIN; x <= LOBBY_X_MAX; x++) for (int z = minZ; z <= maxZ; z++)
            highestSurface = Math.max(highestSurface, world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z));
        return Math.max(64, highestSurface);
    }

    private static void build(ServerWorld world) {
        spawnedStudentStyle = 0;
        buildSupportPillars(world);
        BlockState floor = Blocks.SMOOTH_STONE.getDefaultState();
        BlockState wall = Blocks.WHITE_CONCRETE.getDefaultState();
        BlockState greenWall = Blocks.GREEN_TERRACOTTA.getDefaultState();
        BlockState ceiling = Blocks.QUARTZ_BLOCK.getDefaultState();
        for (int x = X_MIN; x <= X_MAX; x++) for (int z = Z_MIN; z <= Z_MAX; z++) {
            for (int y = FLOOR_Y + 1; y < FLOOR_Y + 7; y++)
                world.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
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
        // Fake a bright courtyard beyond the glazing: the classroom is a self-contained scene,
        // not a window into the random forest/terrain of the host world.
        for (int z = -7; z < 12; z++) for (int y = FLOOR_Y + 2; y <= FLOOR_Y + 5; y++) {
            BlockState backdrop = ((z + y) & 1) == 0 ? Blocks.LIGHT_BLUE_CONCRETE.getDefaultState()
                    : Blocks.WHITE_CONCRETE.getDefaultState();
            world.setBlockState(new BlockPos(X_MAX + 1, y, z), backdrop, Block.NOTIFY_ALL);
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
        for (int row = 0; row < 5; row++) for (int col = 0; col < 3; col++) {
            int x = -8 + col * 7;
            int z = -3 + row * 4;
            put(world, "student_desk", x, FLOOR_Y + 1, z, Direction.NORTH);
            // One chair per desk, directly behind it, with a clear central aisle.
            put(world, "student_chair", x, FLOOR_Y + 1, z + 2, Direction.NORTH);
        }
        // Storage at the back, plus ceiling lights and a clock.
        for (int z = -6; z <= 8; z += 4) put(world, "cabinet", -11, FLOOR_Y + 1, z, Direction.EAST);
        for (int x = -9; x <= 9; x += 6) for (int z = -6; z <= 8; z += 7)
            put(world, "ceiling_light", x, FLOOR_Y + 6, z, Direction.NORTH);
        put(world, "wall_clock", 9, FLOOR_Y + 4, Z_MIN + 1, Direction.NORTH);
        buildLobby(world);
        buildLobbyCorridor(world);
        world.setBlockState(markerPos(), Blocks.LODESTONE.getDefaultState(), Block.NOTIFY_ALL);
        spawnTeacher(world, 0.5, FLOOR_Y + 1, -2.5);
        for (int row = 0; row < 5; row++) for (int col = 0; col < 3; col++)
            spawnStudent(world, -7.5 + col * 7, FLOOR_Y + 1, -0.5 + row * 4);
    }

    private static void buildLobby(ServerWorld world) {
        for (int x = LOBBY_X_MIN; x <= LOBBY_X_MAX; x++) for (int z = LOBBY_Z_MIN; z <= LOBBY_Z_MAX; z++) {
            for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 6; y++)
                world.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            world.setBlockState(new BlockPos(x, FLOOR_Y, z), Blocks.POLISHED_ANDESITE.getDefaultState(), Block.NOTIFY_ALL);
            if (x == LOBBY_X_MIN || x == LOBBY_X_MAX || z == LOBBY_Z_MIN || z == LOBBY_Z_MAX) {
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 6; y++)
                    world.setBlockState(new BlockPos(x, y, z), y == FLOOR_Y + 1 ? Blocks.GREEN_TERRACOTTA.getDefaultState() : Blocks.WHITE_CONCRETE.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
        for (int x = 23; x <= 32; x += 3) {
            world.setBlockState(new BlockPos(x, FLOOR_Y + 1, -13), Blocks.SEA_LANTERN.getDefaultState(), Block.NOTIFY_ALL);
            world.setBlockState(new BlockPos(x, FLOOR_Y + 1, -1), Blocks.SEA_LANTERN.getDefaultState(), Block.NOTIFY_ALL);
        }
        for (int x = LOBBY_X_MIN; x <= LOBBY_X_MAX; x++) for (int z = LOBBY_Z_MIN; z <= LOBBY_Z_MAX; z++)
            world.setBlockState(new BlockPos(x, FLOOR_Y + 7, z), Blocks.QUARTZ_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
        world.setBlockState(new BlockPos(29, FLOOR_Y + 1, -7), Blocks.EMERALD_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
        world.setBlockState(new BlockPos(32, FLOOR_Y + 1, -6), Blocks.GOLD_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
        world.setBlockState(new BlockPos(32, FLOOR_Y + 1, -9), Blocks.LAPIS_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
    }

    private static void buildLobbyCorridor(ServerWorld world) {
        for (int z = -12; z <= -8; z++) for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++)
            world.setBlockState(new BlockPos(X_MAX, y, z), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        for (int x = X_MAX; x <= LOBBY_X_MIN; x++) for (int z = -12; z <= -8; z++) {
            world.setBlockState(new BlockPos(x, FLOOR_Y, z), Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), Block.NOTIFY_ALL);
            for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 6; y++) {
                boolean side = (z == -12 || z == -8) && x != X_MAX && x != LOBBY_X_MIN;
                world.setBlockState(new BlockPos(x, y, z), side ? Blocks.WHITE_CONCRETE.getDefaultState() : Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
        for (int x = X_MAX; x <= LOBBY_X_MIN; x++) for (int z = -12; z <= -8; z++)
            world.setBlockState(new BlockPos(x, FLOOR_Y + 7, z), Blocks.QUARTZ_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
        for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++)
            world.setBlockState(new BlockPos(LOBBY_X_MIN, y, -10), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
    }

    private static void put(ServerWorld world, String id, int x, int y, int z, Direction facing) {
        Block block = Registries.BLOCK.get(new Identifier(ClassMathMod.MOD_ID, id));
        BlockState state = block.getDefaultState();
        if (state.contains(Properties.HORIZONTAL_FACING)) state = state.with(Properties.HORIZONTAL_FACING, facing);
        world.setBlockState(new BlockPos(x, y, z), state, Block.NOTIFY_ALL);
    }

    private static void spawnTeacher(ServerWorld world, double x, double y, double z) {
        ClassMathNpcEntity teacher = ClassMathEntities.CLASSROOM_NPC.create(world);
        if (teacher == null) return;
        teacher.setTeacher(true);
        teacher.refreshPositionAndAngles(x, y, z, 180.0f, 0.0f);
        teacher.setAiDisabled(true);
        teacher.setCustomName(Text.literal("§fУчитель математики"));
        teacher.setCustomNameVisible(true);
        teacher.setPersistent();
        world.spawnEntity(teacher);
        seatTeacher(world, teacher);
    }

    private static void spawnStudent(ServerWorld world, double x, double y, double z) {
        ClassMathNpcEntity student = ClassMathEntities.CLASSROOM_NPC.create(world);
        if (student == null) return;
        student.setTeacher(false);
        student.setStyle(spawnedStudentStyle++);
        student.refreshPositionAndAngles(x, y, z, 180.0f, 0.0f);
        student.setAiDisabled(true);
        student.setCustomName(Text.literal("§7Ученик 9 «Б»"));
        student.setCustomNameVisible(false);
        student.setPersistent();
        world.spawnEntity(student);
        ArmorStandEntity anchor = newSeatAnchor(world, x, FLOOR_Y, z);
        if (anchor != null) {
            seatAnchors.put(student.getUuid(), anchor);
            student.startRiding(anchor, true);
        }
    }
}
