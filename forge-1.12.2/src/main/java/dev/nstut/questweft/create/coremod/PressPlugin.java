package dev.nstut.questweft.create.coremod;

import java.util.Map;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.Name("QuestweftLegacyPress")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.SortingIndex(1001)
@IFMLLoadingPlugin.TransformerExclusions("dev.nstut.questweft.create.coremod.")
public final class PressPlugin implements IFMLLoadingPlugin {
    public String[] getASMTransformerClass() { return new String[]{PressTransformer.class.getName(), MillingTransformer.class.getName(), FanTransformer.class.getName(), NetworkTransformer.class.getName(), SawTransformer.class.getName()}; }
    public String getModContainerClass() { return null; }
    public String getSetupClass() { return null; }
    public void injectData(Map<String, Object> data) {}
    public String getAccessTransformerClass() { return null; }
}
