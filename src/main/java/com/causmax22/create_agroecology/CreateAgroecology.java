package com.causmax22.create_agroecology;

import com.causmax22.create_agroecology.content.AgroFluids;
import com.causmax22.create_agroecology.content.AgroFluidsClient;
import com.causmax22.create_agroecology.content.AgroItems;
import com.causmax22.create_agroecology.content.harvester.CombineHarvesterSetup;
import com.causmax22.create_agroecology.content.sower.MechanicalSowerSetup;
import org.slf4j.Logger;

import com.causmax22.create_agroecology.content.sprinkler.AgroPartialModels;
import com.causmax22.create_agroecology.content.sprinkler.AgroSprinklerSetup;
import com.mojang.logging.LogUtils;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(CreateAgroecology.MODID)
public class CreateAgroecology {

    public static final String MODID = "create_agroecology";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateAgroecology(IEventBus modEventBus, ModContainer modContainer) {
        // Registrate.create(...) in AgroSprinklerSetup already hooks itself into the event bus,
        // so there must be NO registerEventListeners call here.
        AgroSprinklerSetup.register();
        CombineHarvesterSetup.register();
        AgroItems.register(modEventBus);
        AgroFluids.register(modEventBus);
        MechanicalSowerSetup.register();
        modEventBus.addListener(AgroFluids::registerCapabilities);
        modEventBus.addListener(AgroSprinklerSetup::registerCapabilities);
        modEventBus.addListener(AgroFluidsClient::registerClientExtensions);
        modEventBus.addListener(AgroFluidsClient::registerItemColors);


        if (FMLEnvironment.dist == Dist.CLIENT) {
            AgroPartialModels.init();
        }

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }
}