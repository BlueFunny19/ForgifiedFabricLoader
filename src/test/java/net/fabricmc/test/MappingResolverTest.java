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

package net.fabricmc.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import net.fabricmc.loader.impl.MappingResolverImpl;
import org.junit.jupiter.api.Test;

class MappingResolverTest {
    @Test
    void matchesReleasedMappings() throws Exception {
        // Both fingerprints come from Sinytra's 2.5.70+0.19.3+1.21.1 jar.
        assertEquals("b4f0963e90d433f03d3597252da42ff1e38ce9928777c4ce65c779aae71ecdfa",
                fingerprint("/mappings.tsrg"));
        assertEquals("e67166ff4c4f6380d4d04c06545d7d9548806a325a92e77b2435612a80646692",
                fingerprint("/mappings/mappings.tiny"));
    }

    @Test
    void resolvesClassesMembersAndDescriptorsAcrossNamespaces() {
        var resolver = new MappingResolverImpl();
        String stack = "net.minecraft.world.item.ItemStack";
        String intermediary = "net.minecraft.class_1799";

        assertEquals(stack, resolver.mapClassName("intermediary", intermediary));
        assertEquals(intermediary, resolver.unmapClassName("intermediary", stack));
        assertEquals("cuq", resolver.unmapClassName("official", stack));
        assertEquals("isEmpty", resolver.mapMethodName("intermediary", intermediary, "method_7960", "()Z"));
        assertEquals("EMPTY",
                resolver.mapFieldName("intermediary", intermediary, "field_8037", "Lnet/minecraft/class_1799;"));
        assertEquals("([Lnet/minecraft/world/item/ItemStack;)V",
                resolver.mapDescriptor("intermediary", "([Lnet/minecraft/class_1799;)V"));
        assertEquals("example.Foreign", resolver.mapClassName("intermediary", "example.Foreign"));
    }

    private static String fingerprint(String resource) throws IOException, NoSuchAlgorithmException {
        try (var input = MappingResolverTest.class.getResourceAsStream(resource)) {
            assertNotNull(input, resource);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.readAllBytes());
            return HexFormat.of().formatHex(digest);
        }
    }
}
