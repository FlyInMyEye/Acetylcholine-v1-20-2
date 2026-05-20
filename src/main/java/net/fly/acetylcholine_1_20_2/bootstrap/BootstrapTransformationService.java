package net.fly.acetylcholine_1_20_2.bootstrap;

import cpw.mods.modlauncher.api.IEnvironment;
import cpw.mods.modlauncher.api.ITransformationService;
import cpw.mods.modlauncher.api.ITransformer;
import cpw.mods.modlauncher.api.IncompatibleEnvironmentException;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class BootstrapTransformationService implements ITransformationService {

    @Override
    public String name() {
        return "acetylcholine.bootstrap.1.20.2";
    }

    @Override
    public void initialize(IEnvironment environment) {
        ITransformationService delegate = CoreBootstrap.transformationService();
        if (delegate != null) {
            delegate.initialize(environment);
        }
    }

    @Override
    public void onLoad(IEnvironment env, Set<String> otherServices) throws IncompatibleEnvironmentException {
        ITransformationService delegate = CoreBootstrap.transformationService();
        if (delegate != null) {
            delegate.onLoad(env, otherServices);
        }
    }

    @SuppressWarnings("rawtypes")
    @Override
    public List<ITransformer> transformers() {
        ITransformationService delegate = CoreBootstrap.transformationService();
        if (delegate == null) {
            return Collections.emptyList();
        }
        return delegate.transformers();
    }
}
