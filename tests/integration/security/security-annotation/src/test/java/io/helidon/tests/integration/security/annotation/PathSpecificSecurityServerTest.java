/*
 * Copyright (c) 2026 Oracle and/or its affiliates.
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

package io.helidon.tests.integration.security.annotation;

import java.util.ArrayList;
import java.util.List;

import io.helidon.microprofile.server.Server;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

class PathSpecificSecurityServerTest {
    @Test
    void publicPathDoesNotExposePrivatePath() {
        assertPolicies("/path-specific", List.of("unmatched/prime", "public/prime", "private/secret"),
                       List.of(401, 200, 401));
    }

    @Test
    void publicFirstRetainsPrivateAuthentication() {
        assertPolicies("/path-specific", List.of("public/prime", "private/secret", "public/again"),
                       List.of(200, 401, 200));
    }

    @Test
    void privateFirstRetainsPublicAccess() {
        assertPolicies("/path-specific", List.of("private/secret", "public/prime", "private/secret"),
                       List.of(401, 200, 401));
    }

    @Test
    void unmatchedSubresourceDoesNotOverrideConfiguredPaths() {
        assertPolicies("/path-specific-sub", List.of("unmatched/prime", "public/prime", "private/secret"),
                       List.of(401, 200, 401));
    }

    @Test
    void publicSubresourceRetainsPrivateAuthentication() {
        assertPolicies("/path-specific-sub", List.of("public/prime", "private/secret", "public/again"),
                       List.of(200, 401, 200));
    }

    @Test
    void privateSubresourceRetainsPublicAccess() {
        assertPolicies("/path-specific-sub", List.of("private/secret", "public/prime", "private/secret"),
                       List.of(401, 200, 401));
    }

    private static void assertPolicies(String root, List<String> paths, List<Integer> expectedStatuses) {
        Server server = Server.create().start();
        try (Client client = ClientBuilder.newClient()) {
            PathSpecificSecurityResource.resetSecretAccesses();
            PathSpecificSubResource.resetSecretAccesses();
            WebTarget target = client.target("http://127.0.0.1:" + server.port()).path(root);
            List<Integer> statuses = new ArrayList<>();
            for (String path : paths) {
                statuses.add(getStatus(target, path));
            }

            assertAll(() -> assertThat(statuses, is(expectedStatuses)),
                      () -> assertThat(PathSpecificSecurityResource.secretAccesses(), is(0)),
                      () -> assertThat(PathSpecificSubResource.secretAccesses(), is(0)));
        } finally {
            server.stop();
        }
    }

    private static int getStatus(WebTarget target, String path) {
        try (Response response = target.path(path).request().get()) {
            return response.getStatus();
        }
    }
}
