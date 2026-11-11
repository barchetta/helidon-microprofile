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

import java.util.concurrent.atomic.AtomicInteger;

import io.helidon.security.SecurityContext;
import io.helidon.security.annotations.Authenticated;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Context;

/**
 * Subresource whose security depends on the matched endpoint configuration.
 */
@Path("/path-specific-sub")
public class PathSpecificSubResource {
    private static final AtomicInteger SECRET_ACCESSES = new AtomicInteger();

    static void resetSecretAccesses() {
        SECRET_ACCESSES.set(0);
    }

    static int secretAccesses() {
        return SECRET_ACCESSES.get();
    }

    /**
     * Locate the same subresource type for each configured endpoint.
     *
     * @return subresource
     */
    @Path("{entry}")
    public SubResource locate() {
        return new SubResource();
    }

    /**
     * Shared terminal method for public, private and unmatched paths.
     */
    public static class SubResource {
        /**
         * Return the selected path and record access to protected content.
         *
         * @param entry endpoint path segment
         * @param path remaining resource path
         * @param securityContext security context
         * @return user name and path
         */
        @GET
        @Authenticated
        @Path("{path: .*}")
        public String get(@PathParam("entry") String entry,
                          @PathParam("path") String path,
                          @Context SecurityContext securityContext) {
            if ("private".equals(entry) && "secret".equals(path)) {
                SECRET_ACCESSES.incrementAndGet();
            }
            String userName = securityContext.userName();
            return (userName == null ? "anonymous" : userName) + ":" + entry + "/" + path;
        }
    }
}
