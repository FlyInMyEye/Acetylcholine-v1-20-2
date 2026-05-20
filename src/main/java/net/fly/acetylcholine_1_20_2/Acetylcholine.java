package net.fly.acetylcholine_1_20_2;

import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(Acetylcholine.MODID)
public class Acetylcholine {

    public static final String MODID = "acetylcholine_1_20_2";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public Acetylcholine() {
        LOGGER.info("Acetylcholine layer {} -> {} loaded",
                LayerMetadata.SOURCE_VERSION, LayerMetadata.TARGET_VERSION);
    }
}
