package ru.classmath.classroom;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.AbstractBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.List;

public class ClassMathMod implements ModInitializer {
    public static final String MOD_ID = "classmath";
    private static final List<Block> CLASSROOM_BLOCKS = new ArrayList<>();

    @Override public void onInitialize() {
        for (String id : new String[]{"student_desk","student_chair","teacher_desk","teacher_chair","chalkboard","cabinet","bookshelf","display_screen","ceiling_light","wall_clock","potted_tree","paper_stack"}) {
            Block block = Registry.register(Registries.BLOCK, new Identifier(MOD_ID, id),
                    new Block(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(1.5f)));
            Registry.register(Registries.ITEM, new Identifier(MOD_ID, id), new BlockItem(block, new Item.Settings()));
            CLASSROOM_BLOCKS.add(block);
        }
        ItemGroup group = FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.classmath.classroom"))
                .icon(() -> new ItemStack(CLASSROOM_BLOCKS.get(0)))
                .entries((context, entries) -> CLASSROOM_BLOCKS.forEach(entries::add))
                .build();
        Registry.register(Registries.ITEM_GROUP, new Identifier(MOD_ID, "classroom"), group);
    }
}
