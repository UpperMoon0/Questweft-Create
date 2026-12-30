package dev.nstut.fixture;

import com.createtiers.api.Tier;
import com.createtiers.api.TierRegistry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.common.Mod;

/** Create Tiers ships with zero tiers. Register one for this GameTest profile only. */
@Mod("wefttierfixture")
public final class TierFixture {
    public TierFixture() {
        TierRegistry.register(ResourceLocation.parse("createtiers:wefttest"), Tier.builder()
                .name("wefttest").displayName("Weft Test").maxRPM(128).maxSU(65536).color(0x4A7359).build());
    }
}
