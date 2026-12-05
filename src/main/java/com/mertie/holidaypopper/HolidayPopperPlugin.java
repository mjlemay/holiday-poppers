package com.mertie.holidaypopper;

import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.mertie.holidaypopper.giftbox.CooldownTracker;
import com.mertie.holidaypopper.giftbox.GiftBoxUseSystem;
import com.mertie.holidaypopper.offer.OfferPollSystem;
import com.mertie.holidaypopper.offer.OfferTracker;
import com.mertie.holidaypopper.pop.FallDamageGuard;
import com.mertie.holidaypopper.pop.FallProtection;
import com.mertie.holidaypopper.pop.FallProtectionSystem;
import com.mertie.holidaypopper.pop.PopLauncher;
import com.mertie.holidaypopper.pop.PopSystem;
import com.mertie.holidaypopper.pop.PopperLaunchCommand;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Entry point for the Holiday Poppers mod. */
public class HolidayPopperPlugin extends JavaPlugin {
    /** Every popper color. All of them behave the same. */
    public static final List<String> POPPER_ITEM_IDS =
        List.of("Holiday_Popper_Red", "Holiday_Popper_Green", "Holiday_Popper_Blue");
    public static final String GIFT_BOX_ID = "Holiday_Popper_Gift_Box";
    public static final String OFFER_ROOT_INTERACTION = "Holiday_Popper_Offer";
    public static final String POP_ROOT_INTERACTION = "Holiday_Popper_Pop";
    public static final String POP_HINT = "holidaypoppers.interactionHints.pop";

    /** How long a player waits between gift box uses. */
    private static final long GIFT_BOX_COOLDOWN_MILLIS = 5_000;

    private final OfferTracker offerTracker = new OfferTracker();
    private final FallProtection fallProtection = new FallProtection(System::currentTimeMillis);
    private final PopLauncher popLauncher = new PopLauncher(fallProtection, new Random());
    private final CooldownTracker giftBoxCooldowns =
        new CooldownTracker(GIFT_BOX_COOLDOWN_MILLIS, System::currentTimeMillis);

    public HolidayPopperPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        getEntityStoreRegistry().registerSystem(
            new OfferPollSystem(offerTracker, line -> getLogger().atInfo().log("Holiday Poppers " + line)));
        getEventRegistry().register(PlayerDisconnectEvent.class, event -> {
            UUID player = event.getPlayerRef().getUuid();
            offerTracker.forget(player);
            fallProtection.forget(player);
        });
        getEntityStoreRegistry().registerSystem(new FallProtectionSystem(fallProtection));
        getEntityStoreRegistry().registerSystem(new FallDamageGuard(fallProtection));
        getEntityStoreRegistry().registerSystem(new PopSystem(
            offerTracker, popLauncher, new Random(), line -> getLogger().atInfo().log("Holiday Poppers " + line)));
        getEntityStoreRegistry().registerSystem(new GiftBoxUseSystem(giftBoxCooldowns, new Random()));
        getCommandRegistry().registerCommand(new PopperLaunchCommand(popLauncher));
        getLogger().atInfo().log("Holiday Poppers loaded");
    }

    /** True when the item id is one of the popper colors. */
    public static boolean isPopper(String itemId) {
        return itemId != null && POPPER_ITEM_IDS.contains(itemId);
    }
}
