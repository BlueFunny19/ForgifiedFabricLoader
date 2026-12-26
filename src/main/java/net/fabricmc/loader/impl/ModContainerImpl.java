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

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.impl.discovery.FMLMetadataWrapper;
import net.fabricmc.loader.impl.metadata.LoaderModMetadata;
import net.fabricmc.loader.impl.metadata.ModOriginImpl;

import net.neoforged.neoforgespi.language.IModInfo;

@SuppressWarnings("deprecation")
public class ModContainerImpl extends net.fabricmc.loader.ModContainer {
    private final IModInfo modInfo;
    private final LoaderModMetadata metadata;
    private final ModOrigin origin;

    public ModContainerImpl(IModInfo modInfo) {
        this(modInfo, readMetadata(modInfo));
    }

    ModContainerImpl(IModInfo modInfo, ModOrigin origin) {
        this(modInfo, readMetadata(modInfo), origin);
    }

    private static LoaderModMetadata readMetadata(IModInfo info) {
        var properties = info.getOwningFile().getFileProperties();
        // Older Connector jars used the unqualified key. Other mods can also use that name.
        Object value = properties.getOrDefault(Constants.METADATA, properties.get("metadata"));
        if (value instanceof LoaderModMetadata metadata) {
            return metadata;
        }

        return new FMLMetadataWrapper(new FMLModMetadata(info));
    }

    public ModContainerImpl(IModInfo modInfo, LoaderModMetadata metadata) {
        this(modInfo, metadata, null);
    }

    private ModContainerImpl(IModInfo modInfo, LoaderModMetadata metadata, ModOrigin origin) {
        this.modInfo = modInfo;
        this.metadata = metadata;
        this.origin = origin != null ? origin : readOrigin(modInfo);
    }

    private static ModOrigin readOrigin(IModInfo info) {
        var file = info.getOwningFile().getFile();
        var parent = file.getDiscoveryAttributes().parent();
        if (parent != null && !parent.getModInfos().isEmpty()) {
            return new ModOriginImpl(parent.getModInfos().getFirst().getModId(), file.getFilePath().toString());
        }

        return new ModOriginImpl(List.of(file.getFilePath()));
    }

    @Override
    public LoaderModMetadata getMetadata() {
        return this.metadata;
    }

    @Override
    public ModOrigin getOrigin() {
        return origin;
    }

    @Override
    public List<Path> getCodeSourcePaths() {
        return List.of(this.modInfo.getOwningFile().getFile().getFilePath());
    }

    @Override
    public Path getRootPath() {
        // SecureJar owns this filesystem, including any filtered or merged paths.
        return this.modInfo.getOwningFile().getFile().findResource("/");
    }

    @Override
    public List<Path> getRootPaths() {
        return List.of(getRootPath());
    }

    @Override
    public Path getPath(String file) {
        return this.modInfo.getOwningFile().getFile().findResource(file);
    }

    @Override
    public Optional<ModContainer> getContainingMod() {
        if (this.origin.getKind() != ModOrigin.Kind.NESTED) {
            return Optional.empty();
        }

        return FabricLoaderImpl.INSTANCE.getModContainer(this.origin.getParentModId());
    }

    @Override
    public Collection<ModContainer> getContainedMods() {
        return FabricLoaderImpl.INSTANCE.getAllMods().stream()
                .filter(mod -> mod.getOrigin().getKind() == ModOrigin.Kind.NESTED)
                .filter(mod -> mod.getOrigin().getParentModId().equals(this.modInfo.getModId()))
                .toList();
    }

    @Deprecated
    @Override
    public LoaderModMetadata getInfo() {
        return getMetadata();
    }

    @Override
    public String toString() {
        return String.format("%s %s", this.modInfo.getModId(), this.modInfo.getVersion());
    }
}
