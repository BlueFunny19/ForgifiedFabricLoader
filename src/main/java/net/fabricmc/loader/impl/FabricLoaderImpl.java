/*
 * Copyright 2016 FabricMC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.fabricmc.loader.impl;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import cpw.mods.modlauncher.ArgumentHandler;
import cpw.mods.modlauncher.Launcher;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.LanguageAdapter;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.ObjectShare;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.impl.entrypoint.EntrypointStorage;
import net.fabricmc.loader.impl.metadata.EntrypointMetadata;
import net.fabricmc.loader.impl.util.Arguments;
import net.fabricmc.loader.impl.util.DefaultLanguageAdapter;
import net.fabricmc.loader.impl.util.ExceptionUtil;
import net.fabricmc.loader.impl.util.log.Log;
import net.fabricmc.loader.impl.util.log.LogCategory;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.locating.ForgeFeature;
import net.neoforged.neoforgespi.locating.IModFile;

@SuppressWarnings("deprecation")
public final class FabricLoaderImpl extends net.fabricmc.loader.FabricLoader {
    public static final FabricLoaderImpl INSTANCE = InitHelper.get();

    private final Map<IModFile, ModOrigin> discoveredOrigins = new HashMap<>();
    private final Map<String, ModContainerImpl> modMap = new HashMap<>();
    private final List<ModContainerImpl> mods = new ArrayList<>();
    private final Multimap<String, String> modAliases = HashMultimap.create();
    private final Set<String> ignoredMods = new HashSet<>();

    private final Map<String, Supplier<LanguageAdapter>> adapterMap = new HashMap<>();
    private final EntrypointStorage entrypointStorage = new EntrypointStorage();

    private final ObjectShare objectShare = new ObjectShareImpl();
    private volatile MappingResolverImpl mappingResolver;

    private String[] launchArgs;
    private boolean loadedFMLMods;
    private boolean setupDone;

    private FabricLoaderImpl() {
    }

    @Override
    public String getRawGameVersion() {
        return FMLLoader.versionInfo().mcVersion();
    }

    @Override
    public Object getGameInstance() {
        throw new UnsupportedOperationException();
    }

    @Override
    public EnvType getEnvironmentType() {
        return FMLEnvironment.dist == Dist.CLIENT ? EnvType.CLIENT : EnvType.SERVER;
    }

    /**
     * @return The game instance's root directory.
     */
    @Override
    public Path getGameDir() {
        return FMLPaths.GAMEDIR.get().toAbsolutePath().normalize();
    }

    @Override
    @Deprecated
    public File getGameDirectory() {
        return getGameDir().toFile();
    }

    /**
     * @return The game instance's configuration directory.
     */
    @Override
    public Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    @Deprecated
    public File getConfigDirectory() {
        return getConfigDir().toFile();
    }

    @Override
    public <T> List<T> getEntrypoints(String key, Class<T> type) {
        return entrypointStorage.getEntrypoints(key, type);
    }

    @Override
    public <T> List<EntrypointContainer<T>> getEntrypointContainers(String key, Class<T> type) {
        return entrypointStorage.getEntrypointContainers(key, type);
    }

    @Override
    public <T> void invokeEntrypoints(String key, Class<T> type, Consumer<? super T> invoker) {
        if (!hasEntrypoints(key)) {
            Log.debug(LogCategory.ENTRYPOINT, "No subscribers for entrypoint '%s'", key);
            return;
        }

        RuntimeException exception = null;
        Collection<EntrypointContainer<T>> entrypoints = FabricLoaderImpl.INSTANCE.getEntrypointContainers(key, type);

        Log.debug(LogCategory.ENTRYPOINT, "Iterating over entrypoint '%s'", key);

        for (EntrypointContainer<T> container : entrypoints) {
            try {
                invoker.accept(container.getEntrypoint());
            } catch (Throwable t) {
                exception = ExceptionUtil.gatherExceptions(t,
                        exception,
                        exc -> new RuntimeException(String.format(
                                "Could not execute entrypoint stage '%s' due to errors, provided by '%s' at '%s'!",
                                key, container.getProvider().getMetadata().getId(), container.getDefinition()),
                                exc));
            }
        }

        if (exception != null) {
            throw exception;
        }
    }

    @Override
    public MappingResolverImpl getMappingResolver() {
        if (mappingResolver == null) {
            synchronized (this) {
                if (mappingResolver == null) {
                    mappingResolver = new MappingResolverImpl();
                }
            }
        }
        return mappingResolver;
    }

    @Override
    public ObjectShare getObjectShare() {
        return objectShare;
    }

    @Override
    public Optional<ModContainer> getModContainer(String id) {
        return Optional.ofNullable(modMap.get(id));
    }

    @Override
    public Collection<ModContainer> getAllMods() {
        return Collections.unmodifiableList(mods);
    }

    @Override
    public boolean isModLoaded(String id) {
        return modMap.containsKey(id);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLEnvironment.production;
    }

    @Override
    public synchronized String[] getLaunchArguments(boolean sanitize) {
        if (launchArgs == null) {
            try {
                Field argumentHandlerField = Launcher.class.getDeclaredField("argumentHandler");
                argumentHandlerField.setAccessible(true);
                ArgumentHandler handler = (ArgumentHandler) argumentHandlerField.get(Launcher.INSTANCE);
                launchArgs = handler.buildArgumentList();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot read ModLauncher arguments", e);
            }
        }

        return sanitize ? Arguments.sanitize(launchArgs) : launchArgs.clone();
    }

    public boolean hasEntrypoints(String key) {
        return entrypointStorage.hasEntrypoints(key);
    }

    public Collection<Object> getModInstances(String modid) {
        return entrypointStorage.getModInstances().get(modid);
    }

    // FML can recreate a file's metadata during validation. Keep the origin with the file instead.
    public void registerModOrigin(IModFile file, ModOrigin origin) {
        discoveredOrigins.put(file, origin);
    }

    public synchronized void addFmlMods(List<? extends IModInfo> fmlMods) {
        if (loadedFMLMods) {
            return;
        }

        adapterMap.put("default", () -> DefaultLanguageAdapter.INSTANCE);
        for (IModInfo mod : fmlMods) {
            String id = mod.getModId();
            if (ignoredMods.contains(id)) {
                continue;
            }

            ModOrigin origin = discoveredOrigins.get(mod.getOwningFile().getFile());
            ModContainerImpl container = new ModContainerImpl(mod, origin);
            if (modMap.putIfAbsent(id, container) != null) {
                throw new IllegalStateException("Duplicate FML mod ID: " + id);
            }
            mods.add(container);
        }

        // A real ID always wins over another mod's alias, regardless of discovery order.
        for (ModContainerImpl container : mods) {
            for (String alias : container.getMetadata().getProvides()) {
                modMap.putIfAbsent(alias, container);
            }
        }

        discoveredOrigins.clear();
        loadedFMLMods = true;
    }

    public void aliasMods(Multimap<String, String> aliases) {
        modAliases.putAll(aliases);
    }

    public Collection<String> getModAliases(String modid) {
        return modAliases.get(modid);
    }

    public void ignoreMods(Collection<String> ids) {
        ignoredMods.addAll(ids);
    }

    public synchronized void setup() {
        if (setupDone) {
            return;
        }

        if (!loadedFMLMods) {
            addFmlMods(LoadingModList.get().getMods());
        }
        setupLanguageAdapters();
        setupMods();
        registerLoaderFeature();
        setupDone = true;
    }

    private static void registerLoaderFeature() {
        String path = "/net/fabricmc/loader/fabric_loader_version";
        try (var stream = FabricLoaderImpl.class.getResourceAsStream(path)) {
            if (stream != null) {
                String version = new String(stream.readAllBytes(), StandardCharsets.UTF_8).trim();
                var feature = ForgeFeature.VersionFeatureTest.forVersionString(IModInfo.DependencySide.BOTH, version);
                ForgeFeature.registerFeature("fabricLoader", feature);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the Fabric Loader version", e);
        }
    }

    private void setupLanguageAdapters() {
        for (ModContainerImpl mod : mods) {
            for (Map.Entry<String, String> laEntry : mod.getMetadata().getLanguageAdapterDefinitions().entrySet()) {
                if (adapterMap.containsKey(laEntry.getKey())) {
                    throw new IllegalStateException("Duplicate language adapter " + laEntry.getKey()
                            + " in mod " + mod.getMetadata().getId());
                }

                Supplier<LanguageAdapter> supplier = Suppliers.memoize(() -> {
                    try {
                        var loader = Thread.currentThread().getContextClassLoader();
                        return Class.forName(laEntry.getValue(), true, loader)
                                .asSubclass(LanguageAdapter.class)
                                .getDeclaredConstructor()
                                .newInstance();
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to instantiate language adapter: " + laEntry.getKey(), e);
                    }
                });
                adapterMap.put(laEntry.getKey(), supplier);
            }
        }
    }

    private void setupMods() {
        for (ModContainerImpl mod : mods) {
            try {
                for (String in : mod.getMetadata().getOldInitializers()) {
                    String adapter = mod.getMetadata().getOldStyleLanguageAdapter();
                    entrypointStorage.addDeprecated(mod, adapter, in);
                }

                for (String key : mod.getMetadata().getEntrypointKeys()) {
                    for (EntrypointMetadata in : mod.getMetadata().getEntrypoints(key)) {
                        entrypointStorage.add(mod, key, in, adapterMap);
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException(
                        String.format("Failed to setup mod %s (%s)", mod.getMetadata().getName(), mod.getOrigin()), e);
            }
        }
    }

    /**
     * Provides singleton for static init assignment regardless of load order.
     */
    public static class InitHelper {
        private static FabricLoaderImpl instance;

        public static FabricLoaderImpl get() {
            if (instance == null) {
                instance = new FabricLoaderImpl();
            }

            return instance;
        }
    }
}
