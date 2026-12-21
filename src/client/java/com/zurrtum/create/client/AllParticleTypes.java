package com.zurrtum.create.client;

import com.zurrtum.create.client.infrastructure.particle.*;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.core.WritableRegistry;

import static com.zurrtum.create.AllParticleTypes.*;

public class AllParticleTypes {
    public static void register() {
        WritableRegistry<ParticleProvider<?>> registry = (WritableRegistry<ParticleProvider<?>>) BuiltInClientRegistries.PARTICLE_PROVIDER;
        ParticleResources.register(registry, ROTATION_INDICATOR, RotationIndicatorParticle.Factory::new);
        ParticleResources.register(registry, AIR_FLOW, AirFlowParticle.Factory::new);
        ParticleResources.register(registry, AIR, AirParticle.Factory::new);
        ParticleResources.register(registry, STEAM_JET, SteamJetParticle.Factory::new);
        ParticleResources.register(registry, CUBE, new CubeParticle.Factory());
        ParticleResources.register(registry, FLUID_PARTICLE, new FluidParticle.Factory());
        ParticleResources.register(registry, BASIN_FLUID, new BasinFluidParticle.Factory());
        ParticleResources.register(registry, WIFI, BasicParticleFactory::wifi);
        ParticleResources.register(registry, SOUL, BasicParticleFactory::soul);
        ParticleResources.register(registry, SOUL_BASE, BasicParticleFactory::soulBase);
        ParticleResources.register(registry, SOUL_PERIMETER, BasicParticleFactory::soul);
        ParticleResources.register(registry, SOUL_EXPANDING_PERIMETER, BasicParticleFactory::soul);
    }
}
