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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
    private static final Map<UUID, PlayerState> players = new HashMap<>();
    private static final Map<UUID, Integer> coins = new HashMap<>();
    private static final Map<UUID, Integer> bankedPhotoPasses = new HashMap<>();
    private static final Map<UUID, Integer> calmVouchers = new HashMap<>();
    private static ClassMathProfiles profileState;
    private static boolean profilesLoaded;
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
        profileState = null;
        profilesLoaded = false;
    }

    public static void begin(ServerWorld currentWorld) {
        if (phase == Phase.ACTIVE) return;
        ensureProfiles(currentWorld);
        world = currentWorld;
        phase = Phase.ACTIVE;
        elapsedTicks = 0;
        transitioning.clear();
        players.clear();
        ClassMathMap.resetTeacherToFront(world);
        ClassMathMap.sendParticipantsToSeats(world);
        int index = 0;
        double[] seatX = {-8.5, -3.5, 3.5, 8.5};
        double[] seatZ = {7.5, 7.5, 7.5, 7.5};
        for (ServerPlayerEntity player : world.getPlayers()) {
            int seat = index++ % seatX.length;
            PlayerState state = new PlayerState(seatX[seat], seatZ[seat], player.getName().getString());
            state.phoneUseLimit = 1 + bankedPhotoPasses.getOrDefault(player.getUuid(), 0);
            state.calmVouchers = calmVouchers.getOrDefault(player.getUuid(), 0);
            calmVouchers.remove(player.getUuid());
            bankedPhotoPasses.remove(player.getUuid());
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
            ClassMathNetwork.sendPhoneUses(player, state.phoneUseLimit);
            player.sendMessage(Text.literal("§eСдай телефон на стол учителя — тогда появится пробник."), false);
        }
        saveProfiles();
        for (ServerPlayerEntity player : world.getPlayers()) {
            player.sendMessage(Text.literal("§aПробник начался. На выполнение — " + ClassMathOptions.roundMinutes() + " игровых минут."), true);
        }
    }

    public static void playerJoined(ServerPlayerEntity player) {
        ensureProfiles(player.getServerWorld());
        coins.putIfAbsent(player.getUuid(), 0);
        saveProfiles();
        player.sendMessage(Text.literal("§6Монеты: " + coins.get(player.getUuid())), true);
    }

    private static void ensureProfiles(ServerWorld serverWorld) {
        if (profilesLoaded) return;
        profileState = serverWorld.getPersistentStateManager().getOrCreate(
                ClassMathProfiles::read, ClassMathProfiles::new, "classmath_profiles");
        coins.clear();
        coins.putAll(profileState.coins);
        bankedPhotoPasses.clear();
        bankedPhotoPasses.putAll(profileState.photoPasses);
        calmVouchers.clear();
        calmVouchers.putAll(profileState.calmVouchers);
        profilesLoaded = true;
    }

    private static void saveProfiles() {
        if (profileState == null) return;
        profileState.coins.clear();
        profileState.coins.putAll(coins);
        profileState.photoPasses.clear();
        profileState.photoPasses.putAll(bankedPhotoPasses);
        profileState.calmVouchers.clear();
        profileState.calmVouchers.putAll(calmVouchers);
        profileState.markDirty();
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
        state.returningToSeatTicks = 20 * 12;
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
        if (state.phoneUses >= state.phoneUseLimit) {
            player.sendMessage(Text.literal("§cНа телефоне закончились снимки."), true);
            ClassMathNetwork.sendPhoneUses(player, 0);
            return;
        }
        state.phoneUses++;
        ClassMathNetwork.sendPhoneUses(player, state.phoneUseLimit - state.phoneUses);
        double teacherDistance = teacherDistance(player);
        double exposure = teacherDistance < 5.0 ? 32 : teacherDistance < 10.0 ? 24 : 16;
        PlayerState playerState = players.get(player.getUuid());
        if (horizontalDistance(player.getX(), player.getZ(), playerState.seatX, playerState.seatZ) > 1.8) exposure += 8;
        state.suspicion = Math.min(100, state.suspicion + exposure);
        state.riskyAction = true;
        String notice = teacherDistance < 5.0 ? "Учитель прямо рядом! " : teacherDistance < 10.0 ? "Учитель может заметить экран. " : "Движение телефона замечено. ";
        player.sendMessage(Text.literal("§c" + notice + "Подозрительность " + (int) state.suspicion + "%"), true);
    }

    public static void requestSnapshot(ServerPlayerEntity player, int question) {
        PlayerState state = players.get(player.getUuid());
        if (phase != Phase.ACTIVE || state == null || !state.hasSheet || state.eliminated
                || question < 0 || question >= ClassMathOptions.tasks) {
            player.sendMessage(Text.literal("§cСнимок сейчас недоступен."), true);
            return;
        }
        if (state.phoneUses >= state.phoneUseLimit) {
            player.sendMessage(Text.literal("§cСнимки закончились. Дополнительный можно купить в лобби."), true);
            ClassMathNetwork.sendPhoneUses(player, 0);
            return;
        }
        state.phoneUses++;
        state.riskyAction = true;
        double teacherDistance = teacherDistance(player);
        double exposure = teacherDistance < 5.0 ? 32 : teacherDistance < 10.0 ? 24 : 16;
        if (horizontalDistance(player.getX(), player.getZ(), state.seatX, state.seatZ) > 1.8) exposure += 8;
        state.suspicion = Math.min(100, state.suspicion + exposure);
        ClassMathNetwork.sendPhoneUses(player, state.phoneUseLimit - state.phoneUses);
        ClassMathNetwork.sendSnapshot(player, question);
        player.sendMessage(Text.literal("§cСнимок сделан. Подозрительность " + (int) state.suspicion + "%"), true);
    }

    public static void submitAnswer(ServerPlayerEntity player, int question, int selected) {
        PlayerState state = players.get(player.getUuid());
        if (phase != Phase.ACTIVE || state == null || !state.hasSheet || state.eliminated) return;
        if (question < 0 || question >= ClassMathOptions.tasks || selected < 0 || selected > 3) return;
        int previous = state.choices.getOrDefault(question, -1);
        if (previous == selected) return;
        state.choices.put(question, selected);
        state.answered.add(question);
        boolean correct = ClassMathProblem.create(world.getSeed(), question, ClassMathOptions.difficulty).correct == selected;
        if (previous >= 0) {
            boolean wasCorrect = ClassMathProblem.create(world.getSeed(), question, ClassMathOptions.difficulty).correct == previous;
            if (wasCorrect) state.correct = Math.max(0, state.correct - 1);
        }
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
            int basePenalty = Math.min(12, 4 + (state.mistakes - 1) * 2);
            int penalty = state.calmVouchers > 0 ? Math.max(1, basePenalty / 2) : basePenalty;
            if (state.calmVouchers > 0) {
                state.calmVouchers--;
                player.sendMessage(Text.literal("§bТалон спокойствия смягчил штраф! Осталось: " + state.calmVouchers), true);
            }
            state.suspicion = Math.min(100, state.suspicion + penalty);
            player.sendMessage(Text.literal("§cНеверно. Ошибок: " + state.mistakes + "; подозрительность +" + penalty + "%. Серия прервана."), true);
        }
        if (state.correct >= ClassMathOptions.requiredPoints() && previous < 0) {
            player.sendMessage(Text.literal("§6Цель достигнута: " + ClassMathOptions.requiredPoints() + " баллов. Раунд продолжается — можно исправлять ответы или сдать работу."), false);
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
        int question = 0;
        while (question < ClassMathOptions.tasks && state.answered.contains(question)) question++;
        if (question >= ClassMathOptions.tasks) {
            player.sendMessage(Text.literal("§7В листке больше нет неотвеченных заданий."), true);
            return;
        }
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
        } else if (pos.equals(new BlockPos(32, ClassMathMap.FLOOR_Y + 1, -6))
                || pos.equals(new BlockPos(32, ClassMathMap.FLOOR_Y + 1, -9))) {
            openShop(player);
        }
    }

    private static void openShop(ServerPlayerEntity player) {
        if (phase == Phase.ACTIVE || world == null || player.getWorld() != world) {
            player.sendMessage(Text.literal("§cМагазин доступен только в лобби между раундами."), true);
            return;
        }
        double dx = player.getX() - 32.5, dz = player.getZ() + 7.5;
        if (dx * dx + dz * dz > 64) {
            player.sendMessage(Text.literal("§eПодойди к стойке магазина в лобби."), true);
            return;
        }
        ClassMathNetwork.sendShop(player, coins.getOrDefault(player.getUuid(), 0),
                bankedPhotoPasses.getOrDefault(player.getUuid(), 0), calmVouchers.getOrDefault(player.getUuid(), 0));
    }

    public static void buyShopOffer(ServerPlayerEntity player, int offer) {
        if (phase == Phase.ACTIVE || world == null || player.getWorld() != world) {
            ClassMathNetwork.sendShopUpdate(player, coins.getOrDefault(player.getUuid(), 0),
                    bankedPhotoPasses.getOrDefault(player.getUuid(), 0), calmVouchers.getOrDefault(player.getUuid(), 0), "Магазин закрыт во время раунда.");
            return;
        }
        double dx = player.getX() - 32.5, dz = player.getZ() + 7.5;
        if (dx * dx + dz * dz > 64) return;
        int cost;
        String message;
        if (offer == 0) {
            cost = 20;
            int balance = coins.getOrDefault(player.getUuid(), 0);
            if (balance < cost) { ClassMathNetwork.sendShopUpdate(player, balance, bankedPhotoPasses.getOrDefault(player.getUuid(), 0), calmVouchers.getOrDefault(player.getUuid(), 0), "Не хватает монет на фото-пропуск."); return; }
            coins.put(player.getUuid(), balance - cost);
            bankedPhotoPasses.merge(player.getUuid(), 1, Integer::sum);
            message = "Куплен дополнительный снимок на следующий раунд.";
        } else if (offer == 1) {
            cost = 5;
            int balance = coins.getOrDefault(player.getUuid(), 0);
            if (balance < cost) { ClassMathNetwork.sendShopUpdate(player, balance, bankedPhotoPasses.getOrDefault(player.getUuid(), 0), calmVouchers.getOrDefault(player.getUuid(), 0), "Не хватает монет на бумагу."); return; }
            if (!player.getInventory().insertStack(new ItemStack(ClassMathItems.CRUMPLED_PAPER))) {
                ClassMathNetwork.sendShopUpdate(player, balance, bankedPhotoPasses.getOrDefault(player.getUuid(), 0), calmVouchers.getOrDefault(player.getUuid(), 0), "Освободи слот инвентаря для бумажки."); return;
            }
            coins.put(player.getUuid(), balance - cost);
            message = "Куплена дополнительная бумажка для отвлечения ученика.";
        } else if (offer == 2) {
            cost = 25;
            int balance = coins.getOrDefault(player.getUuid(), 0);
            if (balance < cost) { ClassMathNetwork.sendShopUpdate(player, balance, bankedPhotoPasses.getOrDefault(player.getUuid(), 0), calmVouchers.getOrDefault(player.getUuid(), 0), "Не хватает монет на талон спокойствия."); return; }
            coins.put(player.getUuid(), balance - cost);
            calmVouchers.merge(player.getUuid(), 1, Integer::sum);
            message = "Куплен талон: следующая ошибка в раунде даст вдвое меньший штраф.";
        } else return;
        saveProfiles();
        ClassMathNetwork.sendShopUpdate(player, coins.getOrDefault(player.getUuid(), 0),
                bankedPhotoPasses.getOrDefault(player.getUuid(), 0), calmVouchers.getOrDefault(player.getUuid(), 0), message);
    }

    private static boolean hasItem(ServerPlayerEntity player, net.minecraft.item.Item item) {
        for (int i = 0; i < player.getInventory().size(); i++)
            if (player.getInventory().getStack(i).isOf(item)) return true;
        return false;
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
                state.hasLeftSeat = true;
                player.setPose(net.minecraft.entity.EntityPose.STANDING);
                if (state.returningToSeatTicks > 0) {
                    state.returningToSeatTicks--;
                    ClassMathNetwork.sendRoundStatus(player, (int) state.suspicion, Math.max(0, roundTicks() - elapsedTicks) / 20,
                            state.correct, ClassMathOptions.requiredPoints());
                    continue;
                }
                double distance = horizontalDistance(player.getX(), player.getZ(), state.seatX, state.seatZ);
                double movement = Math.sqrt(player.getVelocity().x * player.getVelocity().x + player.getVelocity().z * player.getVelocity().z);
                if (!grace) state.suspicion = Math.min(100, state.suspicion + (distance > 8 ? 0.16 : 0.08));
                if (movement > 0.10) state.suspicion = Math.min(100, state.suspicion + 0.08);
                if (sprinting) state.suspicion = Math.min(100, state.suspicion + 0.42);
                if (airborne) state.suspicion = Math.min(100, state.suspicion + 0.55);
                if (state.warningTicks > 0) state.riskyAction = true;
            } else {
                state.returningToSeatTicks = 0;
                if (state.hasLeftSeat) {
                    ClassMathMap.sitAtAssignedSeat(world, player);
                    state.hasLeftSeat = false;
                }
                player.setPose(player.getVehicle() != null ? net.minecraft.entity.EntityPose.SITTING
                        : net.minecraft.entity.EntityPose.STANDING);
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
                int seconds = Math.max(0, (roundTicks() - elapsedTicks) / 20);
                ClassMathNetwork.sendRoundStatus(player, (int) state.suspicion, seconds, state.correct,
                        ClassMathOptions.requiredPoints());
            }
        }
        ClassMathMap.tickTeacherReturn(world);
        if ((elapsedTicks >= roundTicks() || everyoneDone()) && transitioning.isEmpty()) endRound();
    }

    private static int roundTicks() { return ClassMathOptions.roundMinutes() * 60 * 20; }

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
            villager.setTeacherAlert(true);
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
        if (world == null || phase != Phase.ACTIVE) return;
        phase = Phase.ENDED;
        List<PlayerState> ranking = new ArrayList<>(players.values());
        ranking.sort(Comparator.comparing((PlayerState s) -> s.eliminated)
                .thenComparing(Comparator.comparingInt((PlayerState s) -> s.correct).reversed())
                .thenComparingInt(s -> s.mistakes).thenComparingDouble(s -> s.suspicion));
        PlayerState top = ranking.isEmpty() ? null : ranking.get(0);
        boolean timedOut = elapsedTicks >= roundTicks();
        boolean teamWon = ClassMathOptions.coop && !ranking.isEmpty()
                && ranking.stream().allMatch(s -> s.finished && !s.eliminated);
        int teamScore = ranking.stream().mapToInt(s -> s.correct).sum();
        int survivors = (int) ranking.stream().filter(s -> !s.eliminated).count();
        for (ServerPlayerEntity player : world.getPlayers()) {
            PlayerState state = players.get(player.getUuid());
            if (state != null) {
                int rank = ranking.indexOf(state) + 1;
                int winBonus = state.eliminated ? 0 : (ClassMathOptions.coop ? (teamWon ? 6 : 0) : (rank == 1 && state.finished ? 10 : 0));
                int cleanBonus = !state.eliminated && state.mistakes == 0 && state.correct > 0 ? 5 : 0;
                int earned = state.eliminated ? 0 : state.coinsEarned + cleanBonus + winBonus;
                if (earned > 0) coins.put(player.getUuid(), coins.getOrDefault(player.getUuid(), 0) + earned);
                String result;
                if (ClassMathOptions.coop) result = teamWon ? "§aКОМАНДА ПОБЕДИЛА" : "§cКОМАНДНАЯ ЦЕЛЬ НЕ ВЫПОЛНЕНА";
                else result = rank == 1 && !state.eliminated && state.finished ? "§6ПОБЕДА" : (state.eliminated ? "§4ПОРАЖЕНИЕ" : "§eРАУНД ЗАВЕРШЁН");
                String payout = state.eliminated ? "Награда: 0 (выбытие)." : "Монеты: +" + earned
                        + (winBonus > 0 ? " (победа +" + winBonus + ")" : "")
                        + (cleanBonus > 0 ? " (без ошибок +5)" : "");
                player.sendMessage(Text.literal("§8§m────────────────────────"), false);
                player.sendMessage(Text.literal(result + (timedOut ? " §7• время вышло" : " §7• все закончили")), false);
                player.sendMessage(Text.literal("§fТвой итог: " + state.correct + " верных, " + state.mistakes
                        + " ошибок, серия " + state.bestStreak + ". " + payout), false);
                if (ClassMathOptions.coop) player.sendMessage(Text.literal("§bКомандный результат: " + teamScore
                        + " баллов; в игре осталось " + survivors + " из " + ranking.size() + "."), false);
                else if (top != null) player.sendMessage(Text.literal("§eЛучший результат: " + top.name + " — "
                        + top.correct + " верных; место " + rank + "/" + ranking.size() + "."), false);
                String standings = ClassMathOptions.coop
                        ? "Командный счёт: " + teamScore + " • цель каждого: " + ClassMathOptions.requiredPoints()
                        : "Победитель: " + (top == null ? "нет" : top.name + " (" + top.correct + ")");
                ClassMathNetwork.sendRoundResult(player, result,
                        "Место: " + rank + " / " + ranking.size(),
                        "Ответы: " + state.correct + " верно • " + state.mistakes + " ошибок",
                        "Лучшая серия: " + state.bestStreak + " • цель: " + ClassMathOptions.requiredPoints(),
                        standings,
                        "Монеты: +" + earned + " • баланс: " + coins.getOrDefault(player.getUuid(), 0),
                        timedOut ? "Время раунда истекло." : "Все участники завершили или выбыли.");
                player.sendMessage(Text.literal("§7Стойка с изумрудом — новый раунд; золото/лазурит — магазин."), false);
            }
            ClassMathNetwork.sendRoundStatus(player, 0, 0, 0, 0);
            boolean needsPhone = state != null && state.hasSheet;
            for (int slot = 0; slot < player.getInventory().size(); slot++) {
                ItemStack stack = player.getInventory().getStack(slot);
                if (stack.isOf(ClassMathItems.EXAM_SHEET) || stack.isOf(ClassMathItems.CRUMPLED_PAPER)
                        || (needsPhone && stack.isOf(ClassMathItems.PHONE)))
                    player.getInventory().setStack(slot, ItemStack.EMPTY);
            }
            if (needsPhone) player.giveItemStack(new ItemStack(ClassMathItems.PHONE));
            ClassMathMap.sendToLobby(world, player);
        }
        saveProfiles();
    }

    private static final class PlayerState {
        final double seatX, seatZ;
        final Set<Integer> answered = new HashSet<>();
        final Map<Integer, Integer> choices = new HashMap<>();
        double suspicion;
        int warningTicks, returningToSeatTicks, correct, coinsEarned, phoneUses, phoneUseLimit = 1, streak, bestStreak, mistakes, calmVouchers;
        boolean hasSheet, eliminated, finished, riskyAction, startedWithPhone, hasLeftSeat;
        String name;
        PlayerState(double seatX, double seatZ, String name) { this.seatX = seatX; this.seatZ = seatZ; this.name = name; }
    }
}
