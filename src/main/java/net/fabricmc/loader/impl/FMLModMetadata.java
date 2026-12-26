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

import static cpw.mods.modlauncher.api.LambdaExceptionUtils.uncheck;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.mojang.logging.LogUtils;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ContactInformation;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;
import net.fabricmc.loader.impl.metadata.CustomValueImpl;
import net.fabricmc.loader.impl.metadata.SimplePerson;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import net.neoforged.neoforgespi.language.IModInfo;

public class FMLModMetadata implements ModMetadata {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final IModInfo modInfo;
    private final Version version;
    private final Collection<Person> authors;
    private final Map<String, CustomValue> customValues;

    public FMLModMetadata(IModInfo modInfo) {
        this.modInfo = modInfo;
        this.version = uncheck(() -> Version.parse(this.modInfo.getVersion().toString()));
        this.authors = modInfo.getConfig().getConfigElement("authors").stream()
                .flatMap(value -> value instanceof List<?> list
                        ? list.stream().map(Object::toString)
                        : Stream.of(value.toString().split(",")))
                .map(String::trim)
                .filter(name -> !name.isBlank())
                .<Person>map(SimplePerson::new)
                .toList();
        this.customValues = convertProperties(modInfo.getModProperties());
    }

    @Override
    public String getType() {
        return "fabric";
    }

    @Override
    public String getId() {
        return this.modInfo.getModId();
    }

    @Override
    public Collection<String> getProvides() {
        Set<String> aliases = getProviderAliases(this.modInfo);
        aliases.addAll(FabricLoaderImpl.INSTANCE.getModAliases(getId()));
        return aliases;
    }

    public static Set<String> getProviderAliases(IModInfo modInfo) {
        Set<String> aliases = new LinkedHashSet<>();
        // Existing 1.21.1 providers, including Forgified Fabric API, use the old [[mods]] key.
        modInfo.getConfig().getConfigElement("provides").ifPresent(value -> addAliases(aliases, value));
        addAliases(aliases, modInfo.getModProperties().get(Constants.PROVIDES));

        String id = modInfo.getModId();
        if (aliases.isEmpty() && id.contains("_")) {
            aliases.add(id.replace('_', '-'));
        }
        return aliases;
    }

    private static void addAliases(Set<String> aliases, Object value) {
        if (value instanceof List<?> names) {
            for (Object name : names) {
                if (name instanceof String id) {
                    aliases.add(id);
                }
            }
        }
    }

    @Override
    public Version getVersion() {
        return this.version;
    }

    @Override
    public ModEnvironment getEnvironment() {
        return ModEnvironment.UNIVERSAL;
    }

    @Override
    public Collection<ModDependency> getDependencies() {
        return Set.of();
    }

    @Override
    public String getName() {
        return this.modInfo.getDisplayName();
    }

    @Override
    public String getDescription() {
        return this.modInfo.getDescription();
    }

    @Override
    public Collection<Person> getAuthors() {
        return this.authors;
    }

    @Override
    public Collection<Person> getContributors() {
        return Set.of();
    }

    @Override
    public ContactInformation getContact() {
        return ContactInformation.EMPTY;
    }

    @Override
    public Collection<String> getLicense() {
        return List.of(this.modInfo.getOwningFile().getLicense());
    }

    @Override
    public Optional<String> getIconPath(int size) {
        return this.modInfo.getLogoFile();
    }

    @Override
    public boolean containsCustomValue(String key) {
        return this.customValues.containsKey(key);
    }

    @Override
    public CustomValue getCustomValue(String key) {
        return this.customValues.get(key);
    }

    @Override
    public Map<String, CustomValue> getCustomValues() {
        return this.customValues;
    }

    @Override
    public boolean containsCustomElement(String key) {
        return containsCustomValue(key);
    }

    private static Map<String, CustomValue> convertProperties(Map<?, ?> properties) {
        Map<String, CustomValue> result = new LinkedHashMap<>();
        properties.forEach((key, value) -> {
            if (key instanceof String name) {
                result.put(name, convertModProperty(value));
            }
        });
        return Map.copyOf(result);
    }

    private static CustomValue convertModProperty(@Nullable Object value) {
        return switch (value) {
            case null -> CustomValueImpl.NULL;
            case CustomValue custom -> custom;
            case UnmodifiableConfig config -> {
                Map<String, CustomValue> entries = new LinkedHashMap<>();
                for (var entry : config.entrySet()) {
                    entries.put(entry.getKey(), convertModProperty(entry.getValue()));
                }
                yield new CustomValueImpl.ObjectImpl(entries);
            }
            case Map<?, ?> map -> new CustomValueImpl.ObjectImpl(convertProperties(map));
            case List<?> list -> new CustomValueImpl.ArrayImpl(list.stream()
                    .map(FMLModMetadata::convertModProperty)
                    .toList());
            case Boolean flag -> flag ? CustomValueImpl.BOOLEAN_TRUE : CustomValueImpl.BOOLEAN_FALSE;
            case String text -> new CustomValueImpl.StringImpl(text);
            case Number number -> new CustomValueImpl.NumberImpl(number);
            default -> {
                LOGGER.debug("Unsupported NeoForge mod property type {}", value.getClass().getName());
                yield CustomValueImpl.NULL;
            }
        };
    }
}
