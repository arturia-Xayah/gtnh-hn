package dev.structureterminal.compat;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;

import cpw.mods.fml.common.event.FMLMissingMappingsEvent;
import cpw.mods.fml.common.registry.GameRegistry;

public final class NamespaceMigration {

    private NamespaceMigration() {}

    public static void tile(Class<? extends TileEntity> type, String path, String... legacy) {
        GameRegistry.registerTileEntityWithAlternatives(type, NamespaceIds.ID + ":" + path, legacy);
    }

    public static void missing(FMLMissingMappingsEvent event) {
        // get(), scoped to the NEW mod ID, would silently miss all old namespaces.
        for (FMLMissingMappingsEvent.MissingMapping m : event.getAll()) {
            String target = NamespaceIds.LEGACY.get(m.name);
            if (target == null) {
                // Preserve the already-released retirement rule; do not map old casing to an unrelated block.
                if ("aestoragevault:casing".equals(m.name)) m.ignore();
                continue;
            }
            if (m.type == GameRegistry.Type.BLOCK) {
                Block block = (Block) Block.blockRegistry.getObject(target);
                if (block == null || block == Blocks.air) m.fail();
                else m.remap(block);
            } else {
                Item item = (Item) Item.itemRegistry.getObject(target);
                if (item == null) m.fail();
                else m.remap(item);
            }
        }
    }
}
