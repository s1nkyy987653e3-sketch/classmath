package ru.classmath.classroom;

import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server-authoritative round, scoring, suspicion and lobby shop state. */
public final class ClassMathGame {
    public enum Phase { WAITING, ACTIVE, ENDED }
    private static Phase phase = Phase.WAITING;
    private static ServerWorld world;
    private static int elapsedTicks;
    private static final int ROUND_TICKS = 12 * 60 * 20;
    private static final Map<UUID, PlayerState> players = new HashMap<>();
    private static final Map<UUID, Integer> coins = new HashMap<>();
    private static final Map<UUID, Integer> distracted = new HashMap<>();
    private static final Map<UUID, Integer> transitioning = new HashMap<>();

    private ClassMathGame() { }

    public static Phase phase() { return phase; }
    public static long worldSeed() { return world == null ? 0L : world.getSeed(); }

    public static void resetServerState() {
        phase = Phase.WAITING;
        world = null;
        elapsedTicks = 0;
        players.clear();
        distracted.clear();
        transitioning.clear();
    }

    public static void begin(ServerWorld currentWorld) {
        if (phase == Phase.ACTIVE) return;
        world = currentWorld;
        phase = Phase.ACTIVE;
        elapsedTicks = 0;
        transitioning.clear();
        players.clear();
        ClassMathMap.sendParticipantsToSeats(world);
        int index = 0;
        double[] seatX = {-8.5, -3.5, 3.5, 8.5};
        double[] seatZ = {7.5, 7.5, 7.5, 7.5};
        for (ServerPlayerEntity player : world.getPlayers()) {
            int seat = index++ % seatX.length;
            PlayerState state = new PlayerState(seatX[seat], seatZ[seat]);
            for (int slot = 0; slot < player.getInventory().size(); slot++) {
                ItemStack held = player.getInventory().getStack(slot);
                if (held.isOf(ClassMathItems.EXAM_SHEET)) player.getInventory().setStack(slot, ItemStack.EMPTY);
            }
            state.startedWithPhone = hasItem(player, ClassMathItems.PHONE);
            if (!state.startedWithPhone) player.giveItemStack(new ItemStack(ClassMathItems.PHONE));
            if (!hasItem(player, ClassMathItems.CRUMPLED_PAPER))
                player.giveItemStack(new ItemStack(ClassMathItems.CRUMPLED_PAPER));
            players.put(player.getUuid(), state);
            ClassMathNetwork.sendOptions(player);
            ClassMathNetwork.sendPhoneUses(player, 1);
            player.sendMessage(Text.literal("§eСдай телефон на стол учителя — тогда появится пробник."), false);
        }
        for (ServerPlayerEntity player : world.getPlayers()) {
            player.sendMessage(Text.literal("§aПробник начался. На выполнение — 12 игровых минут."), true);
        }
    }

    public static void playerJoined(ServerPlayerEntity player) {
        coins.putIfAbsent(player.getUuid(), 0);
        player.sendMessage(Text.literal("§6Монеты: " + coins.get(player.getUuid())), true);
    }

    public static void playerDisconnected(ServerPlayerEntity player, MinecraftServer server) {
        ClassMathMap.clearSeat(player.getUuid());
        PlayerState state = players.get(player.getUuid());
        if (phase == Phase.ACTIVE && state != null && !state.eliminated && !state.finished) {
            state.eliminated = true;
            transitioning.remove(player.getUuid());
        }
        if (phase == Phase.WAITING && ClassMathOptions.inWorldSession) {
            int joined = world == null ? 0 : world.getPlayers().size();
            int required = ClassMathOptions.coop ? ClassMathOptions.players : 1;
            if (world != null) for (ServerPlayerEntity waiting : world.getPlayers())
                ClassMathNetwork.sendWaiting(waiting, joined, required);
        }
    }

    public static void surrender(ServerPlayerEntity player, BlockPos deskPos) {
        if (phase != Phase.ACTIVE || !players.containsKey(player.getUuid())) return;
        if (player.squaredDistanceTo(deskPos.toCenterPos()) > 25.0) {
            player.sendMessage(Text.literal("§eПодойди к учительскому столу, чтобы сдать телефон."), true);
            return;
        }
        PlayerState state = players.get(player.getUuid());
        if (state.hasSheet) {
            player.sendMessage(Text.literal("§7Ты уже сдал телефон."), true);
            return;
        }
        boolean removed = false;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isOf(ClassMathItems.PHONE)) {
                stack.decrement(1);
                removed = true;
                break;
            }
        }
        if (!removed) {
            player.sendMessage(Text.literal("§cТелефона при тебе нет."), true);
            return;
        }
        state.hasSheet = true;
        player.giveItemStack(new ItemStack(ClassMathItems.EXAM_SHEET));
        player.sendMessage(Text.literal("§aТелефон сдан. Листок появился — открой его из инвентаря. Вернись к своей парте, чтобы сесть."), false);
    }

    public static void surrenderToLobby(ServerPlayerEntity player) {
        PlayerState state = players.get(player.getUuid());
        if (phase != Phase.ACTIVE || state == null || state.eliminated || transitioning.containsKey(player.getUuid())) {
            player.sendMessage(Text.literal("§7Сейчас сдаться нельзя."), true);
            return;
        }
        if (!state.finished) state.eliminated = true;
        transitioning.put(player.getUuid(), 20);
        ClassMathNetwork.sendTransition(player, "СДАЧА • ВОЗВРАЩЕНИЕ В ЛОББИ");
        player.sendMessage(Text.literal("§eТы сдался и ждёшь остальных в лобби."), false);
    }

    public static void usedPhone(ServerPlayerEntity player) {
        PlayerState state = players.get(player.getUuid());
        if (phase != Phase.ACTIVE || state == null) return;
        if (state.phoneUses >= 1) {
            player.sendMessage(Text.literal("§cНа телефоне закончились снимки."), true);
            ClassMathNetwork.sendPhoneUses(player, 0);
            return;
        }
        state.phoneUses++;
        ClassMathNetwork.sendPhoneUses(player, 1 - state.phoneUses);
        double teacherDistance = teacherDistance(player);
        double exposure = teacherDistance < 5.0 ? 32 : teacherDistance < 10.0 ? 24 : 16;
        PlayerState playerState = players.get(player.getUuid());
        if (horizontalDistance(player.getX(), player.getZ(), playerState.seatX, playerState.seatZ) > 1.8) exposure += 8;
        state.suspicion = Math.min(100, state.suspicion + exposure);
        state.riskyAction = true;
        String notice = teacherDistance < 5.0 ? "Учитель прямо рядом! " : teacherDistance < 10.0 ? "Учитель может заметить экран. " : "Движение телефона замечено. ";
        player.sendMessage(Text.literal("§c" + notice + "Подозрительность " + (int) state.suspicion + "%"), true);
    }

    public static void submitAnswer(ServerPlayerEntity player, int question, int selected) {
        PlayerState state = players.get(player.getUuid());
        if (phase != Phase.ACTIVE || state == null || !state.hasSheet || state.eliminated || state.finished) return;
        if (question < 0 || question >= ClassMathOptions.tasks || selected < 0 || selected > 3 || !state.answered.add(question)) return;
        boolean correct = ClassMathProblem.create(world.getSeed(), question, ClassMathOptions.difficulty).correct == selected;
        if (correct) {
            state.correct++;
            state.streak++;
            state.bestStreak = Math.max(state.bestStreak, state.streak);
            int streakBonus = state.streak >= 3 ? Math.min(6, state.streak / 3 * 2) : 0;
            state.coinsEarned += 4 + ClassMathOptions.difficulty * 2 + streakBonus;
            String combo = streakBonus > 0 ? " §6Серия x" + state.streak + "! Бонус +" + streakBonus + " монет." : "";
            player.sendMessage(Text.literal("§aВерно! Правильных ответов: " + state.correct + ". Серия: " + state.streak + "." + combo), true);
        } else {
            state.streak = 0;
            state.mistakes++;
            int penalty = Math.min(12, 4 + (state.mistakes - 1) * 2);
            state.suspicion = Math.min(100, state.suspicion + penalty);
            player.sendMessage(Text.literal("§cНеверно. Ошибок: " + state.mistakes + "; подозрительность +" + penalty + "%. Серия прервана."), true);
        }
        if (state.correct >= ClassMathOptions.requiredPoints()) {
            state.finished = true;
            player.sendMessage(Text.literal("§6Цель достигнута: " + ClassMathOptions.requiredPoints() + " баллов. Дождись конца раунда."), false);
        }
    }

    public static void distractStudent(ServerPlayerEntity player, Entity entity) {
        PlayerState state = players.get(player.getUuid());
        if (phase != Phase.ACTIVE || state == null || state.eliminated || state.finished
                || !(entity instanceof ClassMathNpcEntity student) || student.isTeacher()) return;
        if (student.getCustomName() == null || !student.getCustomName().getString().contains("Ученик")) return;
        if (distracted.containsKey(student.getUuid())) {
            player.sendMessage(Text.literal("§7Этот ученик уже отвлечён — подожди, пока он вернётся к работе."), true);
            return;
        }
        boolean hasPaper = false;
        for (int i = 0; i < player.getInventory().size(); i++)
            if (player.getInventory().getStack(i).isOf(ClassMathItems.CRUMPLED_PAPER)) { hasPaper = true; break; }
        if (!hasPaper) { player.sendMessage(Text.literal("§cНужна смятая бумажка."), true); return; }
        double teacherDistance = teacherDistance(player);
        int behavior = student.getBehavior();
        int attentionRisk = behavior == 2 ? 16 : behavior == 1 ? 8 : 0;
        int teacherRisk = teacherDistance < 5 ? 18 : teacherDistance < 10 ? 9 : 0;
        state.suspicion = Math.min(100, state.suspicion + 7 + attentionRisk + teacherRisk);
        state.riskyAction = true;
        boolean removed = false;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isOf(ClassMathItems.CRUMPLED_PAPER)) { stack.decrement(1); removed = true; break; }
        }
        if (!removed) { player.sendMessage(Text.literal("§cНужна смятая бумажка."), true); return; }
        int question = Math.floorMod((int) (world.getTime() / 20 + player.getUuid().getLeastSignificantBits()), ClassMathOptions.tasks);
        int answer = ClassMathProblem.create(world.getSeed(), question, ClassMathOptions.difficulty).correct;
        String[] letters = {"A", "B", "C", "D"};
        student.setCustomName(Text.literal("Ученик отвлёкся"));
        student.setCustomNameVisible(true);
        student.setHeadYaw(student.getYaw() + 180.0f);
        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, student.getX(), student.getY() + 2.0, student.getZ(), 8, 0.35, 0.35, 0.35, 0.02);
        distracted.put(student.getUuid(), 5 * 20);
        player.sendMessage(Text.literal("§dУченик отвлёкся на 5 секунд. Подсмотрен ответ " + (question + 1) + ": " + letters[answer]), false);
    }

    public static void interactLobby(ServerPlayerEntity player, BlockPos pos, ServerWorld serverWorld) {
        if (pos.equals(new BlockPos(29, ClassMathMap.FLOOR_Y + 1, -7))) {
            if (phase == Phase.ENDED) {
                for (ServerPlayerEntity member : serverWorld.getPlayers()) ClassMathMap.sendToLobby(serverWorld, member);
                begin(serverWorld);
            } else if (phase == Phase.WAITING) {
                player.sendMessage(Text.literal("§eРаунд начнётся, когда соберётся нужное число игроков."), true);
            }
        } else if (phase != Phase.ACTIVE && pos.equals(new BlockPos(32, ClassMathMap.FLOOR_Y + 1, -6))) {
            purchase(player, ClassMathItems.PHONE, 30, "телефон");
        } else if (phase != Phase.ACTIVE && pos.equals(new BlockPos(32, ClassMathMap.FLOOR_Y + 1, -9))) {
            purchase(player, ClassMathItems.CRUMPLED_PAPER, 5, "смятую бумажку");
        }
    }

    private static boolean hasItem(ServerPlayerEntity player, net.minecraft.item.Item item) {
        for (int i = 0; i < player.getInventory().size(); i++)
            if (player.getInventory().getStack(i).isOf(item)) return true;
        return false;
    }

    private static void purchase(ServerPlayerEntity player, net.minecraft.item.Item item, int price, String label) {
        int balance = coins.getOrDefault(player.getUuid(), 0);
        if (balance < price) { player.sendMessage(Text.literal("§cНе хватает монет: нужно " + price + "."), true); return; }
        coins.put(player.getUuid(), balance - price);
        player.giveItemStack(new ItemStack(item));
        player.sendMessage(Text.literal("§aКуплено: " + label + ". Остаток: " + (balance - price)), true);
    }

    public static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Integer> entry : new HashMap<>(transitioning).entrySet()) {
            if (entry.getValue() <= 1) {
                if (world != null) for (ServerPlayerEntity player : world.getPlayers())
                    if (player.getUuid().equals(entry.getKey())) { ClassMathMap.sendToLobby(world, player); break; }
                transitioning.remove(entry.getKey());
            } else transitioning.put(entry.getKey(), entry.getValue() - 1);
        }
        for (Map.Entry<UUID, Integer> entry : new HashMap<>(distracted).entrySet()) {
            if (entry.getValue() <= 1) {
                Entity entity = world == null ? null : world.getEntity(entry.getKey());
                if (entity != null) { entity.setCustomName(Text.literal("§7Ученик 9 «Б»")); entity.setCustomNameVisible(false); }
                distracted.remove(entry.getKey());
            } else {
                Entity entity = world == null ? null : world.getEntity(entry.getKey());
                if (entry.getValue() % 20 == 0 && entity instanceof ClassMathNpcEntity student)
                    world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, student.getX(), student.getY() + 2.0, student.getZ(), 8, 0.35, 0.35, 0.35, 0.02);
                distracted.put(entry.getKey(), entry.getValue() - 1);
            }
        }
        if (phase != Phase.ACTIVE || world == null) return;
        elapsedTicks++;
        for (ServerPlayerEntity player : world.getPlayers()) {
            PlayerState state = players.get(player.getUuid());
            if (state == null || state.eliminated || state.finished) continue;
            boolean away = horizontalDistance(player.getX(), player.getZ(), state.seatX, state.seatZ) > 1.8;
            boolean sprinting = player.isSprinting();
            boolean airborne = !player.isOnGround() && player.getVelocity().y > 0.08;
            boolean grace = elapsedTicks < 100;
            if (away) {
                player.setPose(net.minecraft.entity.EntityPose.STANDING);
                double distance = horizontalDistance(player.getX(), player.getZ(), state.seatX, state.seatZ);
                double movement = Math.sqrt(player.getVelocity().x * player.getVelocity().x + player.getVelocity().z * player.getVelocity().z);
                if (!grace) state.suspicion = Math.min(100, state.suspicion + (distance > 8 ? 0.16 : 0.08));
                if (movement > 0.10) state.suspicion = Math.min(100, state.suspicion + 0.08);
                if (sprinting) state.suspicion = Math.min(100, state.suspicion + 0.42);
                if (airborne) state.suspicion = Math.min(100, state.suspicion + 0.55);
                if (state.warningTicks > 0) state.riskyAction = true;
            } else {
                player.setPose(net.minecraft.entity.EntityPose.SITTING);
                state.suspicion = Math.max(0, state.suspicion - (state.warningTicks > 0 ? 0.03 : 0.09));
            }
            if (sprinting || airborne) state.riskyAction = true;
            if (state.suspicion >= 70 && state.warningTicks == 0) {
                state.warningTicks = 60;
                approachTeacher(player);
                player.sendMessage(Text.literal("§cУчитель рядом! Замри на 3 секунды."), false);
            }
            if (state.warningTicks > 0) {
                if (state.riskyAction) { eliminate(player, state); continue; }
                if (--state.warningTicks == 0) {
                    state.suspicion = 45;
                    teacherRetreat();
                    player.sendMessage(Text.literal("§eУчитель отошёл."), true);
                }
            }
            state.riskyAction = false;
            if (elapsedTicks % 100 == 0) {
                String hint = !state.hasSheet ? "Подойди к столу учителя и нажми ПКМ — сдать телефон" :
                        (away ? "Вернись к своей парте, чтобы сесть и снизить подозрительность" : "Открой пробник из инвентаря; смятой бумагой можно отвлечь ученика");
                player.sendMessage(Text.literal("§eЦЕЛЬ §8• §f" + hint), true);
            }
            if (elapsedTicks % 20 == 0) {
                int seconds = Math.max(0, (ROUND_TICKS - elapsedTicks) / 20);
                ClassMathNetwork.sendRoundStatus(player, (int) state.suspicion, seconds, state.correct,
                        ClassMathOptions.requiredPoints());
            }
        }
        ClassMathMap.tickTeacherReturn(world);
        if ((elapsedTicks >= ROUND_TICKS || everyoneDone()) && transitioning.isEmpty()) endRound();
    }

    private static double teacherDistance(ServerPlayerEntity player) {
        if (world == null) return Double.POSITIVE_INFINITY;
        double nearest = Double.POSITIVE_INFINITY;
        for (ClassMathNpcEntity teacher : world.getEntitiesByClass(ClassMathNpcEntity.class,
                new Box(-32, ClassMathMap.FLOOR_Y, -32, 32, ClassMathMap.FLOOR_Y + 12, 32),
                ClassMathNpcEntity::isTeacher)) {
            double dx = player.getX() - teacher.getX();
            double dz = player.getZ() - teacher.getZ();
            nearest = Math.min(nearest, Math.sqrt(dx * dx + dz * dz));
        }
        return nearest;
    }

    private static double horizontalDistance(double x, double z, double sx, double sz) {
        double dx = x - sx, dz = z - sz;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static void approachTeacher(ServerPlayerEntity player) {
        if (world == null) return;
        for (ClassMathNpcEntity villager : world.getEntitiesByClass(ClassMathNpcEntity.class,
                new Box(-32, ClassMathMap.FLOOR_Y, -32, 32, ClassMathMap.FLOOR_Y + 12, 32),
                v -> v.isTeacher())) {
            ClassMathMap.releaseTeacherSeat(villager);
            villager.getNavigation().startMovingTo(player, 1.15);
            break;
        }
    }

    private static void teacherRetreat() {
        if (world == null) return;
        for (ClassMathNpcEntity villager : world.getEntitiesByClass(ClassMathNpcEntity.class,
                new Box(-32, ClassMathMap.FLOOR_Y, -32, 32, ClassMathMap.FLOOR_Y + 12, 32),
                v -> v.isTeacher())) {
            villager.setAiDisabled(false);
            villager.getNavigation().startMovingTo(0.5, ClassMathMap.FLOOR_Y + 1, -6.5, 1.0);
            ClassMathMap.teacherReturningToSeat();
            break;
        }
    }

    private static void eliminate(ServerPlayerEntity player, PlayerState state) {
        state.eliminated = true;
        transitioning.put(player.getUuid(), 20);
        ClassMathNetwork.sendTransition(player, "ТЕБЯ СПАЛИЛИ");
        player.sendMessage(Text.literal("§4ТЕБЯ СПАЛИЛИ §8• §fТы выбыл. Жди товарищей в лобби."), false);
    }

    private static boolean everyoneDone() {
        if (players.isEmpty()) return false;
        for (PlayerState state : players.values()) if (!state.eliminated && !state.finished) return false;
        return true;
    }

    private static void endRound() {
        if (world == null) return;
        phase = Phase.ENDED;
        for (ServerPlayerEntity player : world.getPlayers()) {
            PlayerState state = players.get(player.getUuid());
            if (state != null && !state.eliminated) {
                int cleanBonus = state.mistakes == 0 && state.correct > 0 ? 5 : 0;
                int earned = state.coinsEarned + cleanBonus;
                coins.put(player.getUuid(), coins.getOrDefault(player.getUuid(), 0) + earned);
                String clean = cleanBonus > 0 ? " §aБез ошибок: бонус +5 монет!" : "";
                player.sendMessage(Text.literal("§6Раунд окончен. Верных ответов: " + state.correct + ", ошибок: " + state.mistakes + ", лучшая серия: " + state.bestStreak + ". Монеты: +" + earned + "." + clean + " Нажми на изумрудный блок в лобби для нового раунда."), false);
            }
            ClassMathNetwork.sendRoundStatus(player, 0, 0, 0, 0);
            ClassMathMap.sendToLobby(world, player);
        }
    }

    private static final class PlayerState {
        final double seatX, seatZ;
        final Set<Integer> answered = new HashSet<>();
        double suspicion;
        int warningTicks, correct, coinsEarned, phoneUses, streak, bestStreak, mistakes;
        boolean hasSheet, eliminated, finished, riskyAction, startedWithPhone;
        PlayerState(double seatX, double seatZ) { this.seatX = seatX; this.seatZ = seatZ; }
    }
}
