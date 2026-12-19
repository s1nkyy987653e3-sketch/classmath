package ru.classmath.classroom;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.text.Text;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import java.util.ArrayList;
import java.util.List;

public class ClassMathMod implements ModInitializer {
    public static final String MOD_ID = "classmath";
    private static final List<Block> CLASSROOM_BLOCKS = new ArrayList<>();
    private static final String[] DIRECTIONAL = {"student_desk", "student_chair", "teacher_desk", "teacher_chair", "cabinet", "bookshelf"};

    @Override public void onInitialize() {
        for (String id : new String[]{"student_desk","student_chair","teacher_desk","teacher_chair","chalkboard","cabinet","bookshelf","display_screen","ceiling_light","wall_clock","potted_tree","paper_stack","classroom_floor","classroom_wall","chalkboard_wall","ceiling_panel","classroom_door"}) {
            boolean light = "ceiling_light".equals(id);
            boolean solidRoomBlock = id.startsWith("classroom_") || "chalkboard_wall".equals(id) || "ceiling_panel".equals(id);
            AbstractBlock.Settings settings = (light
                    ? AbstractBlock.Settings.copy(Blocks.SEA_LANTERN)
                    : AbstractBlock.Settings.copy(solidRoomBlock ? Blocks.WHITE_CONCRETE : Blocks.OAK_PLANKS))
                    .strength(1.5f);
            if (!solidRoomBlock) settings = settings.nonOpaque();
            Block block = isDirectional(id) ? new FacingFurnitureBlock(id, settings)
                    : "classroom_door".equals(id) ? new ClassroomDoorBlock(settings) : new Block(settings);
            Registry.register(Registries.BLOCK, new Identifier(MOD_ID, id), block);
            Registry.register(Registries.ITEM, new Identifier(MOD_ID, id), new BlockItem(block, new Item.Settings()));
            CLASSROOM_BLOCKS.add(block);
        }
        ClassMathItems.PHONE.getTranslationKey();
        ClassMathItems.EXAM_SHEET.getTranslationKey();
        ClassMathItems.CRUMPLED_PAPER.getTranslationKey();
        ItemGroup group = FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.classmath.classroom"))
                .icon(() -> new ItemStack(CLASSROOM_BLOCKS.get(0)))
                .entries((context, entries) -> {
                    CLASSROOM_BLOCKS.forEach(entries::add);
                    entries.add(ClassMathItems.PHONE);
                    entries.add(ClassMathItems.EXAM_SHEET);
                    entries.add(ClassMathItems.CRUMPLED_PAPER);
                }).build();
        Registry.register(Registries.ITEM_GROUP, new Identifier(MOD_ID, "classroom"), group);

        FabricDefaultAttributeRegistry.register(ClassMathEntities.CLASSROOM_NPC, ClassMathNpcEntity.createAttributes());
        ClassMathNetwork.registerServer();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> {
            if (ClassMathOptions.inWorldSession) {
                ClassMathMap.enter(server.getOverworld(), handler.player);
                ClassMathGame.playerJoined(handler.player);
            }
        }));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                server.execute(() -> ClassMathGame.playerDisconnected(handler.player, server)));
        ServerTickEvents.END_SERVER_TICK.register(ClassMathGame::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ClassMathOptions.startRequested = false;
            ClassMathOptions.inWorldSession = false;
            ClassMathMap.clearSeatAnchors();
            ClassMathGame.resetServerState();
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer
                    && player.getStackInHand(hand).isOf(ClassMathItems.PHONE)) ClassMathGame.usedPhone(serverPlayer);
            return TypedActionResult.pass(player.getStackInHand(hand));
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity serverPlayer) || !(world instanceof ServerWorld serverWorld)) return ActionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            BlockState clicked = world.getBlockState(pos);
            if (clicked.isOf(Registries.BLOCK.get(new Identifier(MOD_ID, "teacher_desk")))) {
                ClassMathGame.surrender(serverPlayer, pos);
                return ActionResult.SUCCESS;
            }
            if (clicked.isOf(Blocks.EMERALD_BLOCK) || clicked.isOf(Blocks.GOLD_BLOCK) || clicked.isOf(Blocks.LAPIS_BLOCK)) {
                ClassMathGame.interactLobby(serverPlayer, pos, serverWorld);
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity serverPlayer)
                    || !player.getStackInHand(hand).isOf(ClassMathItems.CRUMPLED_PAPER)) return ActionResult.PASS;
            if (entity instanceof ClassMathNpcEntity npc && !npc.isTeacher()) {
                ClassMathGame.distractStudent(serverPlayer, entity);
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
    }

    private static boolean isDirectional(String id) {
        for (String candidate : DIRECTIONAL) if (candidate.equals(id)) return true;
        return false;
    }

    private static final class ClassroomDoorBlock extends Block {
        private static final net.minecraft.state.property.EnumProperty<net.minecraft.block.enums.DoubleBlockHalf> HALF = Properties.DOUBLE_BLOCK_HALF;
        ClassroomDoorBlock(Settings settings) {
            super(settings);
            setDefaultState(getStateManager().getDefaultState().with(HALF, net.minecraft.block.enums.DoubleBlockHalf.LOWER));
        }
        @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(HALF); }
    }

    private static final class FacingFurnitureBlock extends HorizontalFacingBlock {
        private final VoxelShape shape;

        FacingFurnitureBlock(String id, Settings settings) {
            super(settings);
            setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
            if (id.endsWith("desk")) shape = Block.createCuboidShape(0, 8, 0, 16, 10, 16);
            else if (id.equals("cabinet") || id.equals("bookshelf")) shape = Block.createCuboidShape(0, 0, 0, 16, 28, 16);
            else if (id.endsWith("chair")) shape = VoxelShapes.union(Block.createCuboidShape(3, 7, 4, 13, 10, 13),
                    Block.createCuboidShape(3, 9, 11, 13, 16, 13),
                    Block.createCuboidShape(4, 0, 5, 5, 7, 6), Block.createCuboidShape(11, 0, 5, 12, 7, 6),
                    Block.createCuboidShape(4, 0, 10, 5, 7, 11), Block.createCuboidShape(11, 0, 10, 12, 7, 11));
            else shape = Block.createCuboidShape(0, 0, 0, 16, 16, 16);
        }

        @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(FACING); }
        @Override public BlockState getPlacementState(ItemPlacementContext context) {
            return getDefaultState().with(FACING, context.getHorizontalPlayerFacing());
        }
        @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) { return shape; }
        @Override public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) { return shape; }
    }
}
