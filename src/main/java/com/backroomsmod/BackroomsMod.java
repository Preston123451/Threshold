package com.backroomsmod;

import com.backroomsmod.block.ModBlocks;
import com.backroomsmod.entity.ModEntities;
import com.backroomsmod.entity.StalkerSpawner;
import com.backroomsmod.item.ModItems;
import com.backroomsmod.world.BackroomsCommand;
import com.backroomsmod.world.ModWorldgen;
import com.backroomsmod.world.Noclip;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BackroomsMod implements ModInitializer {
    public static final String MOD_ID = "backrooms";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModSounds.init();
        ModBlocks.init();
        ModEntities.init();
        ModItems.init();
        ModWorldgen.init();
        Noclip.init();
        StalkerSpawner.init();
        BackroomsCommand.init();
        LOGGER.info("You noclipped out of reality...");
    }
}
