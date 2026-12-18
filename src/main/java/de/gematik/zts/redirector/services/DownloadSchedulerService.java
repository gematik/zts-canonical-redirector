/*
 * Copyright (Change Date see Readme), gematik GmbH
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
 *
 * ******
 *
 * For additional notes and disclaimer from gematik and in case of changes
 * by gematik, find details in the "Readme" file.
 */

package de.gematik.zts.redirector.services;

import de.gematik.zts.redirector.model.ApplicationConfig;
import de.gematik.zts.redirector.model.FeatureFlagConfig;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;


import java.io.IOException;

import java.math.BigInteger;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Slf4j
@Service
public class DownloadSchedulerService {
    public static final String ERROR_MSG_RESOURCELIST_DOWNLOAD = "Fehler beim Download der Resourceslist";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Pattern RELEASE_CANDIDATE_VERSION = Pattern.compile("^(.+)-rc\\.(\\d+)$");

    @Getter
    @Setter
    private boolean onceDownloadSuccessful = false;

    private final ApplicationConfig applicationConfig;
    private final FeatureFlagConfig featureFlagConfig;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public DownloadSchedulerService(ApplicationConfig applicationConfig, FeatureFlagConfig featureFlagConfig) {
        this.applicationConfig = applicationConfig;
        this.featureFlagConfig = featureFlagConfig;
    }


    /**
     * Download der Ressourcenliste
     */
    @Scheduled(initialDelayString = "60000", fixedRateString = "#{@applicationConfig.getTimeInterval()}")
    public void downloadResourcesList() {
        log.debug("Scheduler startet. Dynamische Ressourcenliste: {}", featureFlagConfig.isDynamicResourceList());
        try {
            if (downloadResourcesList(applicationConfig.getPathToResourcesFile())) {
                log.debug("Resourceslist erfolgreich heruntergeladen!");
            } else {
                log.error(ERROR_MSG_RESOURCELIST_DOWNLOAD);
            }
         } catch (Exception e) {
            log.error(ERROR_MSG_RESOURCELIST_DOWNLOAD, e);
        }
    }

    /**
     * Initialisierung des Downloads nach Applikationsstart
     */
    @PostConstruct
    public void initializeDownload() {
        log.debug("Initialdownload startet. Dynamische Ressourcenliste: {}", featureFlagConfig.isDynamicResourceList());
        try {
            if (downloadResourcesList(applicationConfig.getPathToResourcesFile())) {
                onceDownloadSuccessful = true;
                log.debug("Initialdownload Resourceslist erfolgreich heruntergeladen!");
            } else {
                log.error(ERROR_MSG_RESOURCELIST_DOWNLOAD);
            }
        } catch (Exception e) {
            log.error(ERROR_MSG_RESOURCELIST_DOWNLOAD, e);
        }
    }

    /**
     * Download der Ressourcenliste.
     *
     * @param outputFilePath   Ausgabepfad
     * @return
     */
    private boolean downloadResourcesList(String outputFilePath) {

        try {
            String resourcesListContent = featureFlagConfig.isDynamicResourceList()
                    ? downloadDynamicResourceList()
                    : downloadStaticResourceList(applicationConfig.getResourcesList(), applicationConfig.getAccessToken());
            if (resourcesListContent == null) {
                return false;
            }
            if (!isValidJsonResponse(resourcesListContent)) {
                log.error("Fehler beim Download, ungültiges JSON-Objekt");
                return false;
            }

            Path outputPath = Path.of(outputFilePath);
            Files.createDirectories(outputPath.getParent()); // Verzeichnis sicherstellen

            Files.writeString(outputPath, resourcesListContent, StandardCharsets.UTF_8);
            onceDownloadSuccessful = true;
            log.debug("Download erfolgreich: {}", outputPath);
            return true;
        } catch (IOException e) {
            log.error(ERROR_MSG_RESOURCELIST_DOWNLOAD, e);
            return false;
        } catch (URISyntaxException e) {
            log.error("Syntaxfehler beim Parsen der URL zum Download der Resourceslist", e);
            return false;
        } catch (InterruptedException e) {
            log.error(ERROR_MSG_RESOURCELIST_DOWNLOAD, e);
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private String downloadStaticResourceList(String resourcesListUrl, String accessToken)
            throws URISyntaxException, IOException, InterruptedException {
        log.debug("Download Resourceslist.json gestartet...");
        HttpResponse<String> response = sendGet(resourcesListUrl, accessToken);
        if (response.statusCode() != HttpStatus.OK.value()) {
            log.error("Fehler beim Download, HTTP Status: {}", response.statusCode());
            return null;
        }
        return response.body();
    }

    private String downloadDynamicResourceList()
            throws URISyntaxException, IOException, InterruptedException {
        String baseUrl = applicationConfig.getContentBaseURL().replaceAll("/+$", "");
        String prereleaseParameter = Boolean.toString(featureFlagConfig.isShowPrereleases());
        JsonNode catalog = fetchJson(baseUrl + "/packages/catalog?prerelease=" + prereleaseParameter);
        if (!catalog.isArray()) {
            throw new IllegalArgumentException("The package catalog response must be a JSON array");
        }

        var resources = OBJECT_MAPPER.createArrayNode();
        for (JsonNode packageEntry : catalog) {
            String packageName = requiredText(packageEntry, "name");
            Set<String> packageVersions = selectPackageVersions(
                    packageEntry.get("packageVersions"), featureFlagConfig.isShowPrereleases());
            if (packageVersions.isEmpty()) {
                continue;
            }

            String encodedPackageName = UriUtils.encodePathSegment(packageName, StandardCharsets.UTF_8);
            String extendedContentUrl = baseUrl + "/packages/" + encodedPackageName
                    + "/extendedContent?prerelease=" + prereleaseParameter;
            JsonNode extendedContent = fetchJson(extendedContentUrl);
            JsonNode versions = extendedContent.get("versions");
            if (versions == null || !versions.isObject()) {
                throw new IllegalArgumentException("The extended content response must contain a versions object");
            }

            for (String packageVersion : packageVersions) {
                JsonNode versionContent = versions.get(packageVersion);
                if (versionContent == null) {
                    throw new IllegalArgumentException(
                            "Extended content is missing package version " + packageVersion + " for " + packageName);
                }
                JsonNode packageResources = versionContent.get("resources");
                if (packageResources == null || !packageResources.isArray()) {
                    throw new IllegalArgumentException(
                            "Extended content resources must be an array for " + packageName + "@" + packageVersion);
                }
                for (JsonNode resource : packageResources) {
                    if (isTerminologyResource(resource)) {
                        resources.add(normalizeResource(resource));
                    }
                }
            }
        }

        var resourceList = OBJECT_MAPPER.createObjectNode();
        resourceList.set("resources", resources);
        return OBJECT_MAPPER.writeValueAsString(resourceList);
    }

    private JsonNode fetchJson(String url) throws URISyntaxException, IOException, InterruptedException {
        HttpResponse<String> response = sendGet(url);
        if (response.statusCode() != HttpStatus.OK.value()) {
            throw new IOException("HTTP status " + response.statusCode() + " fetching " + url);
        }
        return OBJECT_MAPPER.readTree(response.body());
    }

    private HttpResponse<String> sendGet(String url, String accessToken)
            throws URISyntaxException, IOException, InterruptedException {
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(new URI(url))
                .GET();
        if (accessToken != null && !accessToken.isEmpty()) {
            requestBuilder.header("PRIVATE-TOKEN", accessToken);
        }
        return httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> sendGet(String url) throws URISyntaxException, IOException, InterruptedException {
        return sendGet(url, null);
    }

    private Set<String> selectPackageVersions(JsonNode packageVersions, boolean showPrereleases) {
        if (packageVersions == null || !packageVersions.isArray()) {
            throw new IllegalArgumentException("Package catalog entries must contain a packageVersions array");
        }

        Set<String> selectedVersions = new LinkedHashSet<>();
        Map<String, String> latestReleaseCandidates = new LinkedHashMap<>();
        for (JsonNode versionNode : packageVersions) {
            if (!versionNode.isTextual()) {
                throw new IllegalArgumentException("Package versions must be strings");
            }
            String version = versionNode.asText();
            Matcher candidate = RELEASE_CANDIDATE_VERSION.matcher(version);
            if (candidate.matches()) {
                if (showPrereleases) {
                    String releaseLine = candidate.group(1);
                    String currentLatest = latestReleaseCandidates.get(releaseLine);
                    Matcher currentCandidate = currentLatest == null
                            ? null
                            : RELEASE_CANDIDATE_VERSION.matcher(currentLatest);
                    if (currentCandidate == null
                            || !currentCandidate.matches()
                            || new BigInteger(candidate.group(2))
                                    .compareTo(new BigInteger(currentCandidate.group(2))) > 0) {
                        latestReleaseCandidates.put(releaseLine, version);
                    }
                }
            } else if (showPrereleases || !version.contains("-")) {
                selectedVersions.add(version);
            }
        }
        selectedVersions.addAll(latestReleaseCandidates.values());
        return selectedVersions;
    }

    private boolean isTerminologyResource(JsonNode resource) {
        String resourceType = requiredText(resource, "resourceType");
        return "ValueSet".equals(resourceType)
                || "CodeSystem".equals(resourceType)
                || "ConceptMap".equals(resourceType);
    }

    private JsonNode normalizeResource(JsonNode resource) {
        if (!resource.isObject()) {
            throw new IllegalArgumentException("Package resources must be JSON objects");
        }
        String url = requiredText(resource, "url");
        String version = requiredText(resource, "version");
        JsonNode idNode = resource.get("id");
        String id = idNode != null && idNode.isTextual() ? idNode.asText() : "";
        int separator = id.lastIndexOf('/');
        String resourceId = separator >= 0 ? id.substring(separator + 1) : id;
        if (resourceId.isBlank()) {
            String path = URI.create(url).getPath();
            int pathSeparator = path == null ? -1 : path.lastIndexOf('/');
            String canonicalId = path == null ? "" : path.substring(pathSeparator + 1);
            if (canonicalId.isBlank()) {
                throw new IllegalArgumentException("Cannot derive a resource id from canonical URL " + url);
            }
            // Legacy page ids use the canonical URL tail followed by the resource version.
            resourceId = canonicalId + "-" + version;
            log.warn("Resource id missing in dynamic package data; derived id from canonical URL and version: {}", url);
        }

        // Extended-content ids are type/id paths; existing page routing uses just the id segment.
        ObjectNode normalizedResource = (ObjectNode) resource.deepCopy();
        normalizedResource.put("id", resourceId);
        return normalizedResource;
    }

    private String requiredText(JsonNode object, String fieldName) {
        JsonNode value = object.get(fieldName);
        if (value == null || !value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Missing or invalid " + fieldName + " in package response");
        }
        return value.asText();
    }

    private boolean isValidJsonResponse(String jsonResponse) {

        // Prüfen wenn die Antwort ein gültiges JSON-Objekt ist
        JsonNode rootNode = OBJECT_MAPPER.readTree(jsonResponse);

        // Prüfen wenn "resources" existiert und ist ein Array
        return rootNode.has("resources") && rootNode.get("resources").isArray();

    }

}
