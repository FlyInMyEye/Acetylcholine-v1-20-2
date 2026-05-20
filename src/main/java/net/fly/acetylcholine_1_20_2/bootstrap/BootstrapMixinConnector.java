package net.fly.acetylcholine_1_20_2.bootstrap;

import org.spongepowered.asm.mixin.connect.IMixinConnector;

public class BootstrapMixinConnector implements IMixinConnector {

    @Override
    public void connect() {
        IMixinConnector delegate = CoreBootstrap.mixinConnector();
        if (delegate != null) {
            delegate.connect();
        }
    }
}
