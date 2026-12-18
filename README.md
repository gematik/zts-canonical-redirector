<img align="right" width="250" height="47" src="https://raw.githubusercontent.com/gematik/gematik.github.io/master/Gematik_Logo_Flag_With_Background.png" /> <br />

# canonical-redirector

<details>
  <summary>Table of Contents</summary>
  <ol>
    <li>
      <a href="#about-the-project">About The Project</a>
       <ul>
        <li><a href="#release-notes">Release Notes</a></li>
        <li><a href="#contributions-and-acknowledgements">Contributions and Acknowledgements</a></li>
      </ul>
	</li>
    <li>
      <a href="#getting-started">Getting Started</a>
      <ul>
        <li><a href="#endpoints">Endpoints</a></li>
        <li><a href="#build project">Build Project</a></li>
      </ul>
    </li>
    <li><a href="#contributing">Contributing</a></li>
    <li><a href="#license">License</a></li>
    <li><a href="#additional-notes">Additional Notes and Disclaimer from gematik GmbH</a></li>
    <li><a href="#contact">Contact</a></li>
  </ol>
</details>

## About The Project
The **ZTS Canonical Redirector API** is a service that **resolves FHIR resources** based on their **canonical URLs** or **FHIR resource type & identifier** and redirects clients to the appropriate **ZTS (Zentraler Terminologieserver)** page.

### Release Notes

See [ReleaseNotes.md](./ReleaseNotes.md) for all information regarding the (newest) releases.

### Contributions and Acknowledgements

This open source project was developed in cooperation with the German Federal Institute for Drugs and Medical Devices (BfArM) on the basis of Section 355 (12-14) of the German Social Code Book V (SGB V).
As part of the projects implementation, the fbeta GmbH and Fraunhofer FOKUS were commissioned to provide software development services.

We would like to thank all parties involved for their constructive and trusted collaboration.

## Getting Started

### Endpoints

#### 1. Resolve Endpoint

 - **Endpoint**: `GET /resolve`  
 - **Description**: Resolves a **FHIR resource** using its **canonical URL** and **version** (optional), then redirects to the correct **ZTS page**.

##### Request Parameters

| Parameter | Required | Type | Description | Example |
|-----------|----|------|-------------|---------|
| `url`  | yes | `string` | The canonical URL of the FHIR resource | `http://fhir.de/ValueSet/bfarm/icd-10-gm` |
| `version` | no | `string` | (Optional) The version of the FHIR resource | `2025` |

##### Response

| HTTP Status | Description | Headers |
|------------|-------------|---------|
| `302 Found` | Redirects to the resolved resource in ZTS | `Location` → `https://terminologien.bfarm.de/ValueSet-icd10gm-2025.html` |

##### Example Request

```http
GET https://terminologien.bfarm.de/resolve?url=http://fhir.de/ValueSet/bfarm/icd-10-gm&version=2025
```
**Example Redirected URL**:
```
https://terminologien.bfarm.de/ValueSet-icd10gm-2025.html
```

---

#### 2. Resolve a FHIR Resource by FHIR Resource Type & Identifier

 - **Endpoint**: `GET /fhir/{resourceType}/{resourceId}`  
 - **Description**: Resolves a **FHIR resource** based on its **type** (`CodeSystem`, `ValueSet`, or `ConceptMap`) and **resource identifier**, then redirects to the correct **ZTS page**.

##### Request Parameters

| Parameter | Required | Type | Description | Example |
|-----------|-----|------|-------------|---------|
| `resourceType` | Yes | `string` | Type of the FHIR resource (`CodeSystem`, `ValueSet`, `ConceptMap`) | `CodeSystem` |
| `resourceId`  | Yes | `string` | Identifier of the FHIR resource | `icd10gm` |

##### Response

| HTTP Status | Description | Headers |
|------------|-------------|---------|
| `302 Found` | Redirects to the resolved FHIR resource | `Location` → `https://terminologien.bfarm.de/CodeSystem-icd10gm-2025.html` |
| `404 Not Found` | FHIR resource could not be found | — |


##### Example Request

```http
GET https://terminologien.bfarm.de/fhir/CodeSystem/icd10gm
```
🔹 **Example Redirected URL**:
```
https://terminologien.bfarm.de/CodeSystem-icd10gm-2025.html
```

---

#### 3. Health Check Endpoint

 - **Endpoint**: `GET /resolve/health`  
 - **Description**: Checks the health of the service.
 - **Response OK**: `{"status":"UP","reason":"healthy"}`

#### 4. OpenAPI Document Endpoint

 - **Endpoint**: `GET /docs/v3/api-docs`  
 - **Description**: Returns the OpenAPI document for the service in JSON and YAML formats.

### Configuration

The table lists the application properties and environment variables used to configure the service. Values shown as Spring properties can also be overridden through Spring Boot configuration.

| Setting | Default | Description |
|---|---|---|
| `server.port` (`SERVER_PORT`) | `8080` | HTTP server port. |
| `management.server.port` (`MANAGEMENT_PORT`) | `8080` | Actuator port; uses the application port by default. |
| `spring.application.name` | `canonical-redirector` | Spring application name. |
| `spring.web.error.whitelabel.enabled` | `false` | Disable Spring's whitelabel error page. |
| `application.title` | `ZTS Canonical Redirector` | Application title. |
| `application.accessToken` (`ACCESS_TOKEN`) | Empty | Optional `PRIVATE-TOKEN` header for legacy `RESOURCES_LIST` downloads; dynamic package requests do not use a token. |
| `application.resourcesList` (`RESOURCES_LIST`) | `https://terminologien.bfarm.de/terminologies/resourceslist.json` | Legacy resource-list source; used when dynamic resource lists are disabled. |
| `application.pathToResourcesFile` (`PATH_TO_RESOURCES_FILE`) | `target/files/resources_list.json` | File for the downloaded or dynamically generated resource list. |
| `application.timeInterval` (`TIME_INTERVAL`) | `600000` ms | Scheduled resource-list refresh interval. |
| `application.contentBaseURL` (`CONTENT_BASE_URL`) | `https://dev.terminologien.bfarm.de` | Base URL for resolved resource pages and dynamic package requests. |
| `feature.flag.dynamic-resource-list` (`FEATURE_FLAG_DYNAMIC_RESOURCE_LIST`) | `false` | Fetch package data dynamically instead of using `RESOURCES_LIST`. |
| `feature.flag.show-prereleases` (`FEATURE_FLAG_SHOW_PRERELEASES`) | `false` | Include prereleases in dynamic mode; selects the newest timestamped RC for each release line. |
| `application.api-docs.serverUrls` | `application.contentBaseURL` | Server URL advertised in the generated API docs. |
| `application.api-docs.title` | `ZTS Canonical Redirector API` | API documentation title. |
| `application.api-docs.version` | Maven project version | API version shown in the generated docs. |
| `logging.level.root` (`LOGGING_ROOT_LEVEL`) | `INFO` | Root logging level. |
| `logging.level.org.springframework.boot` (`LOGGING_SPRINGBOOT_LEVEL`) | `WARN` | Spring Boot logging level. |
| `logging.level.org.springframework.web.reactive` (`LOGGING_WEB_REACTIVE_LEVEL`) | `WARN` | Reactive web logging level. |
| `logging.level.org.springframework.webflux` (`LOGGING_WEBFLUX_LEVEL`) | `WARN` | WebFlux logging level. |
| `logging.level.de.gematik.zts.redirector` (`LOGGING_REDIRECTOR_LEVEL`) | `INFO` | Redirector logging level. |
| `springdoc.api-docs.enabled` | `true` | Enable API document generation. |
| `springdoc.api-docs.path` | `/docs/v3/api-docs` | API document path. |
| `springdoc.api-docs.version` | `openapi_3_0` | OpenAPI specification version. |
| `springdoc.paths-to-exclude` | `/api/health` | Paths excluded from API documentation; accepts a comma-separated list. |
| `springdoc.auto-tag-classes` | `true` | Generate tags from controller classes. |
| `springdoc.swagger-ui.enabled` | `false` | Enable or disable Swagger UI. |
| `cache.cpublic` (`CACHE_IS_PUBLIC`) | `true` | Add the public cache directive. |
| `cache.noCache` (`CACHE_NO_CACHE`) | `false` | Add the `no-cache` directive. |
| `cache.noStore` (`CACHE_NO_STORE`) | `false` | Add the `no-store` directive. |
| `cache.maxAge` (`CACHE_MAX_AGE`) | `600` seconds | Cache `max-age`. |
| `management.endpoints.web.exposure.include` | `health,info,metrics,prometheus,sbom` | Actuator endpoints exposed over HTTP. |
| `management.endpoints.access.max-permitted` | `read-only` | Maximum access permitted for Actuator endpoints. |
| `management.endpoints.access.default` | `read-only` | Default Actuator endpoint access. |
| `management.endpoints.info.access` | `read-only` | Access level for the info endpoint. |
| `management.endpoints.info.env.enabled` | `false` | Do not expose environment details through the info endpoint. |
| `management.endpoints.prometheus.access` | `read-only` | Access level for the Prometheus endpoint. |
| `management.endpoints.health.access` | `read-only` | Access level for the health endpoint. |
| `management.endpoints.health.probes.access` | `read-only` | Access level for health probes. |
| `management.endpoints.health.livenessstate.enabled` | `true` | Enable the liveness state indicator. |
| `management.endpoints.health.readinessstate.enabled` | `true` | Enable the readiness state indicator. |
| `management.endpoints.metrics.access` | `read-only` | Access level for the metrics endpoint. |
| `management.endpoints.metrics.export.prometheus.enabled` | `true` | Enable Prometheus metrics export. |
| `management.endpoints.sbom.access` | `read-only` | Access level for the SBOM endpoint. |
| `REDIRECTOR_LOG_FILE` | `files/logs/application.json` | Declared Logback property; no file appender currently uses it. |

The application currently configures console appenders only. Setting `SPRING_PROFILES_ACTIVE=file-logging` does not enable file logging.

### Build Project

Run `mvn clean package` from the project root.

#### Start SonarQube Locally
`mvn clean verify sonar:sonar -Dsonar.projectKey=$Your_ProjectKey -Dsonar.projectName=$Your_ProjectName -Dsonar.host.url=http://localhost:9000 -Dsonar.token=$Your_Token -Pcoverage`

## Contributing
If you want to contribute, please check our [CONTRIBUTING.md](./CONTRIBUTING.md).

## License

Copyright 2026 gematik GmbH

Apache License, Version 2.0

See the [LICENSE](./LICENSE) for the specific language governing permissions and limitations under the License

## Additional Notes and Disclaimer from gematik GmbH

1. Copyright notice: Each published work result is accompanied by an explicit statement of the license conditions for use. These are regularly typical conditions in connection with open source or free software. Programs described/provided/linked here are free software, unless otherwise stated.
2. Permission notice: Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
1. The copyright notice (Item 1) and the permission notice (Item 2) shall be included in all copies or substantial portions of the Software.
2. The software is provided "as is" without warranty of any kind, either express or implied, including, but not limited to, the warranties of fitness for a particular purpose, merchantability, and/or non-infringement. The authors or copyright holders shall not be liable in any manner whatsoever for any damages or other claims arising from, out of or in connection with the software or the use or other dealings with the software, whether in an action of contract, tort, or otherwise.
3. We take open source license compliance very seriously. We are always striving to achieve compliance at all times and to improve our processes. If you find any issues or have any suggestions or comments, or if you see any other ways in which we can improve, please reach out to: ospo@gematik.de
3. Parts of this software and - in isolated cases - content such as text or images may have been developed using the support of AI tools. They are subject to the same reviews, tests, and security checks as any other contribution. The functionality of the software itself is not based on AI decisions.

## Contact
We take open source license compliance very seriously. We are always striving to achieve compliance at all times and to improve our processes.
This software is currently being tested to ensure its technical quality and legal compliance. Your feedback is highly valued.
If you find any issues or have any suggestions or comments, or if you see any other ways in which we can improve, please reach out to: OSPO@gematk.de.