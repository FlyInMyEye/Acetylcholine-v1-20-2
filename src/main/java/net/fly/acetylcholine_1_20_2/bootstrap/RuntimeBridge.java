package net.fly.acetylcholine_1_20_2.bootstrap;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class RuntimeBridge {

    private static volatile Method ensureInjectedForClass;
    private static volatile Method wrapCurrent;
    private static volatile Method pushVersion;
    private static volatile Method popVersion;

    private RuntimeBridge() {
    }

    public static void ensureInjectedForClass(Class<?> cls) {
        invokeVoid(method("net.fly.acetylcholine.core.cache.WrapperInjector", "ensureInjectedForClass", Class.class), cls);
    }

    public static Object wrapCurrent(String wrapperClassName, Object raw) {
        try {
            return method("net.fly.acetylcholine.core.cache.WrapperInjector", "wrapCurrent", String.class, Object.class)
                    .invoke(null, wrapperClassName, raw);
        } catch (InvocationTargetException e) {
            throw rethrow(e.getCause());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static void pushVersion(int version) {
        invokeVoid(versionMethod("push", int.class), version);
    }

    public static void popVersion() {
        invokeVoid(versionMethod("pop"));
    }

    private static Method method(String className, String name, Class<?>... parameterTypes) {
        if ("ensureInjectedForClass".equals(name) && ensureInjectedForClass != null) {
            return ensureInjectedForClass;
        }
        if ("wrapCurrent".equals(name) && wrapCurrent != null) {
            return wrapCurrent;
        }
        try {
            Method method = Class.forName(className, true, CoreBootstrap.coreLoader()).getMethod(name, parameterTypes);
            if ("ensureInjectedForClass".equals(name)) {
                ensureInjectedForClass = method;
            } else if ("wrapCurrent".equals(name)) {
                wrapCurrent = method;
            }
            return method;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static Method versionMethod(String name, Class<?>... parameterTypes) {
        if ("push".equals(name) && pushVersion != null) {
            return pushVersion;
        }
        if ("pop".equals(name) && popVersion != null) {
            return popVersion;
        }
        try {
            Method method = Class.forName("net.fly.acetylcholine.core.cache.VersionStack", true, CoreBootstrap.coreLoader()).getMethod(name, parameterTypes);
            if ("push".equals(name)) {
                pushVersion = method;
            } else if ("pop".equals(name)) {
                popVersion = method;
            }
            return method;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void invokeVoid(Method method, Object... args) {
        try {
            method.invoke(null, args);
        } catch (InvocationTargetException e) {
            throw rethrow(e.getCause());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static RuntimeException rethrow(Throwable throwable) {
        if (throwable instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        if (throwable instanceof Error error) {
            throw error;
        }
        return new RuntimeException(throwable);
    }
}
