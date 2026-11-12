<!--@frontmatter
description: "Helidon MicroProfile security"
-->
# Security

To add security, such as protecting resource methods with authentication, to a
MicroProfile application, add the Helidon security integration dependency to
your project.

## Maven Coordinates

To enable Security, add the following dependency to your project’s `pom.xml`
(see [Managing Dependencies](../dependency-management.md)).

```xml [pom.xml]
<dependency>
  <groupId>io.helidon.microprofile</groupId>
  <artifactId>helidon-microprofile-security</artifactId>
</dependency>
```

### Securing a JAX-RS Resource

For JAX-RS resources, declare security by adding annotations to a resource class
or method.

Protected resource method:

```java
@GET
@io.helidon.security.annotations.Authenticated
@io.helidon.security.annotations.Authorized
// you can also use io.helidon.security.abac.role.RoleValidator.Roles
@RolesAllowed("admin")
public String adminResource(@Context io.helidon.security.SecurityContext securityContext) {
    return "you are " + securityContext.userName();
}
```

Security in Helidon MicroProfile is built on top of Jersey’s and can be
enabled/disabled using the property `security.jersey.enabled=[true|false]`.

### Query-parameter tokens

Jersey query-parameter token extraction is opt-in through `security.jersey.defaults.query-params`
or `JerseySecurityFeature.Builder.addQueryParamHandler`. Mapped values are available as headers to security
providers only; they are not added to the request headers seen by application resources or other Jersey filters.

An incoming request header always takes precedence over a query parameter mapped to the same header name.
Header-name comparison is case-insensitive. The conflicting query parameter is ignored without parsing,
including when the incoming header value is empty or malformed; normal provider validation still applies.
This prevents a query token from overriding or rescuing an incoming credential header.

When the mapped header is absent from the incoming request, query-only extraction continues to work,
including the existing processing order for repeated values and multiple mappings. This behavior is the same
for pre-matching and post-matching authentication. It does not change token parsing or validation in the
security provider, or the shared `TokenHandler` behavior for other callers.

Prefer request headers for credentials when possible: URL query parameters can appear in access logs and
browser history.

### Auditing Requests

With the default post-matching security integration, request auditing can be
enabled through annotations or endpoint configuration.

For annotation-based configuration, `@Audited` on a JAX-RS application class,
resource class, or resource method enables request auditing. Unannotated child
resources and methods inherit the audit settings, including through subresource
locators. A more specific `@Audited` replaces all inherited audit metadata:
event type, message format, and success and error severities. Members omitted
from that annotation use the annotation defaults.

A matching `server.features.security.endpoints` entry with a `config` node
applies that configuration to the inherited settings instead of processing
method-level `@Audited`. The node can set `audit`, `audit-event-type`,
`audit-message-format`, `audit-ok-severity`, and `audit-error-severity`.
Configured values replace inherited values; omitted properties retain them.
When no audit metadata is inherited, setting `config.audit=true` also requires
explicit values for all four metadata properties. The configuration-only path
does not supply the annotation defaults. For example, auditing an entirely
unannotated resource requires a complete configuration such as:

```yaml [application.yaml]
server:
  features:
    security:
      endpoints:
        - path: "/audited"
          config:
            audit: true
            audit-event-type: "request"
            audit-message-format: "%1$s %2$s returned %3$s"
            audit-ok-severity: "SUCCESS"
            audit-error-severity: "FAILURE"
```

The message parameters above are the HTTP method, request path, and response
status, respectively. Setting `config.audit=false` disables inherited auditing.
Other security audit events are independent of these request audit settings.

### Protecting Helidon endpoints

There are several endpoints provided by Helidon services, such as:

- Health endpoint (`/health`)
- Metrics endpoint (`/metrics`)
- OpenAPI endpoint (`/openapi`)
- Configured static content (can use any path configured)

These endpoints are all implemented using Helidon WebServer and as such can be
protected only through Security integration with WebServer.

The following section describes configuration of such protection using
configuration files, in this case using a `yaml` file, as it provides a tree
structure.

#### Configuring endpoint protection

The configuration is usually placed under `security.web-server` (this can be
customized in Helidon SE).

The following shows an example we will explain in detail:

<!--@mdc ::code-callout -->
```yaml [application.yaml]
security:
  providers:
    - abac: # <1>
    - provider-key: # <2>
  web-server:
    defaults:
      authenticate: true # <3>
    paths:
      - path: "/metrics/*" # <4>
        roles-allowed: "admin"
      - path: "/health/*" # <5>
        roles-allowed: "monitor"
      - path: "/openapi/*" # <6>
        abac:
          scopes: ["openapi"]
      - path: "/static/*" # <7>
        roles-allowed: ["user", "monitor"]
```
1. Attribute based access control provider that checks roles and scopes
2. The provider(s) used in your application, such as `oidc`
3. Default configuration for paths configured below in `paths` section
4. Protection of `/metrics` and all nested paths with `admin` role required
5. Protection of `/health` and all nested paths with `monitor` role required
6. Protection of `/openapi` and all nested paths with `openapi` scope required
7. Protection of static content configured on `/static` path with either `user`
   or `monitor` role required
<!--@mdc :: -->

If you need to use a properties file, such as `microprofile-config.properties`,
you can convert the file by using index based numbers for arrays, such as:

```properties [microprofile-config.properties]
security.providers.0.abac=
security.providers.1.provider-key.optional=false
security.web-server.defaults.authenticate=true
security.web-server.paths.0.path=/metrics/*
security.web-server.paths.0.roles-allowed=admin
security.web-server.paths.3.path=/static/*
security.web-server.paths.3.roles-allowed=user,monitor
```
