package com.backroomsmod;

import com.backroomsmod.block.ModBlocks;
import com.backroomsmod.entity.ModEntities;
import com.backroomsmod.company.Company;
import com.backroomsmod.company.Nightmares;
import com.backroomsmod.entity.BackroomsSpawner;
import com.backroomsmod.entity.Jumpscares;
import com.backroomsmod.item.FlashlightToggle;
import com.backroomsmod.item.FlashlightLights;
import com.backroomsmod.item.ModComponents;
import com.backroomsmod.item.ModItems;
import com.backroomsmod.sanity.Sanity;
import com.backroomsmod.world.BackroomsCommand;
import com.backroomsmod.world.LevelTransitions;
import com.backroomsmod.world.ModWorldgen;
import com.backroomsmod.world.Noclip;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BackroomsMod implements ModInitializer {
    public static final String MOD_ID = "threshold";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModSounds.init();
        ModComponents.init();
        ModBlocks.init();
        ModEntities.init();
        ModItems.init();
        ModWorldgen.init();
        com.backroomsmod.world.ThresholdRules.init();
        com.backroomsmod.world.Blackouts.init();
        com.backroomsmod.world.Anomalies.init();
        com.backroomsmod.item.Locator.init();
        com.backroomsmod.item.WalkieTalkie.init();
        Noclip.init();
        LevelTransitions.init();
        BackroomsSpawner.init();
        Jumpscares.init();
        FlashlightToggle.init();
        Company.init();
        Nightmares.init();
        Sanity.init();
        FlashlightLights.init();
        BackroomsCommand.init();
        LOGGER.info("Threshold Recovery Corp. reminds you: you are not lost. You are on assignment.");
    }
}
