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

package net.fabricmc.loader.impl.discovery;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.impl.Constants;
import net.fabricmc.loader.impl.metadata.EntrypointMetadata;

/**
 * NeoForge mods can expose Fabric entrypoints in their mod properties.
 */
public final class FMLMetadataWrapper extends BuiltinMetadataWrapper {
    private final Map<String, List<EntrypointMetadata>> entrypoints;

    public FMLMetadataWrapper(ModMetadata parent) {
        super(parent);
        this.entrypoints = readEntrypoints(parent);
    }

    @Override
    public List<EntrypointMetadata> getEntrypoints(String type) {
        return type == null ? List.of() : this.entrypoints.getOrDefault(type, List.of());
    }

    @Override
    public Collection<String> getEntrypointKeys() {
        return this.entrypoints.keySet();
    }

    private static Map<String, List<EntrypointMetadata>> readEntrypoints(ModMetadata metadata) {
        CustomValue property = metadata.getCustomValue(Constants.ENTRYPOINTS);
        if (property == null) {
            return Map.of();
        }

        var result = new LinkedHashMap<String, List<EntrypointMetadata>>();
        for (var group : property.getAsObject()) {
            var entries = new ArrayList<EntrypointMetadata>();
            for (CustomValue value : group.getValue().getAsArray()) {
                switch (value.getType()) {
                    case STRING -> entries.add(new Entrypoint("default", value.getAsString()));
                    case OBJECT -> {
                        var object = value.getAsObject();
                        var adapter = object.get("adapter");
                        var target = object.get("value");
                        if (target == null) {
                            throw invalidEntrypoint(metadata, group.getKey());
                        }

                        entries.add(new Entrypoint(adapter == null ? "default" : adapter.getAsString(),
                                target.getAsString()));
                    }
                    default -> throw invalidEntrypoint(metadata, group.getKey());
                }
            }

            result.put(group.getKey(), List.copyOf(entries));
        }
        return Map.copyOf(result);
    }

    private static IllegalArgumentException invalidEntrypoint(ModMetadata metadata, String key) {
        return new IllegalArgumentException("Invalid " + Constants.ENTRYPOINTS + " entry for " + key
                + " in mod " + metadata.getId());
    }

    private record Entrypoint(String adapter, String value) implements EntrypointMetadata {
        @Override
        public String getAdapter() {
            return this.adapter;
        }

        @Override
        public String getValue() {
            return this.value;
        }
    }
}
