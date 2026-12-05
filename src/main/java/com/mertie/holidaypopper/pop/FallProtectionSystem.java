package com.mertie.holidaypopper.pop;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

/** Tells FallProtection each tick whether each player is on the ground. */
public final class FallProtectionSystem extends EntityTickingSystem<EntityStore> {
    private final FallProtection fallProtection;

    public FallProtectionSystem(FallProtection fallProtection) {
        this.fallProtection = fallProtection;
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(PlayerRef.getComponentType(), MovementStatesComponent.getComponentType());
    }

    @Override
    public void tick(float deltaTime, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        PlayerRef player = chunk.getComponent(index, PlayerRef.getComponentType());
        MovementStatesComponent states = chunk.getComponent(index, MovementStatesComponent.getComponentType());
        if (player == null || states == null) {
            return;
        }
        fallProtection.observe(player.getUuid(), states.getMovementStates().onGround);
    }
}
