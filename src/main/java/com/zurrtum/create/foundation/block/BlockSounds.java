package com.zurrtum.create.foundation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.Function;

/**
 * Plays sounds from a block's sound set. Any sound in a set can be missing, and a missing one plays nothing.
 */
public final class BlockSounds {
    private static final SoundEvent SILENT = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(
        "intentionally_empty"));

    private BlockSounds() {
    }

    public static void playPlace(LevelAccessor level, @Nullable Entity except, BlockPos pos, BlockState state) {
        BlockSoundSet sounds = state.getSounds(level);
        play(level, except, pos, sounds.placeSound(), SoundSource.BLOCKS, (sounds.volume() + 1) / 2, sounds.pitch() * 0.8f);
    }

    public static void playBreak(LevelAccessor level, @Nullable Entity except, BlockPos pos, BlockState state) {
        BlockSoundSet sounds = state.getSounds(level);
        play(level, except, pos, sounds.breakSound(), SoundSource.BLOCKS, (sounds.volume() + 1) / 2, sounds.pitch() * 0.8f);
    }

    public static void play(
        LevelAccessor level,
        @Nullable Entity except,
        BlockPos pos,
        Optional<Holder<SoundEvent>> sound,
        SoundSource source,
        float volume,
        float pitch
    ) {
        sound.ifPresent(event -> level.playSound(except, pos, event, source, volume, pitch));
    }

    public static SoundEvent event(Optional<Holder<SoundEvent>> sound) {
        return sound.map(Holder::value).orElse(SILENT);
    }

    public static SoundEvent event(
        LevelReader level,
        ResourceKey<BlockSoundSet> key,
        Function<BlockSoundSet, Optional<Holder<SoundEvent>>> sound
    ) {
        return event(sound.apply(get(level, key)));
    }

    public static BlockSoundSet get(LevelReader level, ResourceKey<BlockSoundSet> key) {
        return level.holderLookup(Registries.BLOCK_SOUND_SET).getOrThrow(key).value();
    }

    public static boolean uses(BlockState state, ResourceKey<BlockSoundSet> key) {
        return state.getSounds().equals(Optional.of(key));
    }
}
