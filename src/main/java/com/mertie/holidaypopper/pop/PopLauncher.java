package com.mertie.holidaypopper.pop;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.ChangeVelocityType;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.entity.knockback.KnockbackComponent;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.Random;
import java.util.UUID;

// throws a player into the air, protects their landing, and plays the pop effects
public final class PopLauncher {
    public static final String PARTICLES = "Holiday_Popper_Confetti";
    public static final String SOUND = "SFX_Explosion_Boomshroom";

    private final FallProtection fallProtection;
    private final Random random;

    public PopLauncher(FallProtection fallProtection, Random random) {
        this.fallProtection = fallProtection;
        this.random = random;
    }

    public void launch(Store<EntityStore> store, Ref<EntityStore> launched, UUID launchedPlayer,
                       Vector3d launchedPosition, Vector3d otherPosition) {
        if (!launched.isValid()) {
            return;
        }
        Vector3d velocity = LaunchVector.compute(otherPosition, launchedPosition, random);
        fallProtection.protect(launchedPlayer);
        KnockbackComponent knockback = store.ensureAndGetComponent(launched, KnockbackComponent.getComponentType());
        knockback.setVelocity(velocity);
        knockback.setVelocityType(ChangeVelocityType.Add);
        knockback.setDuration(0f);
        knockback.setTimer(0f);
    }

    // plays pop sound
    public void playEffects(Store<EntityStore> store, Vector3d position) {
        Vector3d at = new Vector3d(position).add(0, 1.0, 0);
        ParticleUtil.spawnParticleEffect(PARTICLES, at, store);
        int sound = SoundEvent.getAssetMap().getIndex(SOUND);
        if (sound >= 0) {
            SoundUtil.playSoundEvent3d(sound, SoundCategory.SFX, at, store);
        }
    }
}
