<img align="right" width="250" height="47" src="https://raw.githubusercontent.com/gematik/gematik.github.io/master/Gematik_Logo_Flag_With_Background.png" /> <br />

# Release Notes 

## Version 2.1.0 (2026-12)

### added

- Added feature-flagged dynamic resource-list generation from the package catalog and extended-content APIs.
- Added optional prerelease handling that selects the newest release candidate for each package version line.
- Added fallback page IDs for dynamic resources whose API response omits an ID.

### changed

- Kept the existing `RESOURCES_LIST` download as the default; dynamic package requests use `application.contentBaseURL` and do not require an access token.
- Migrated Jackson core and databind usage to Jackson 3; Jackson 2 annotations remain as required by Jackson 3.
- Documented application configuration and defaults in the README.

## Version 2.0.19 (2026-12)

### changed

- Updated dependencies
- Updated base image

## Version 2.0.18 (2026-11)

### fixed

- Issue with Netty

## Version 2.0.17 (2026-11)

### changed

- Updated dependencies
- Updated base image

## Version 2.0.16 (2026-11)

### changed

- Updated dependencies

## Version 2.0.15 (2026-09)

### changed

- Upgraded Java 21 -> 25

## Version 2.0.14 (2026-08)

### changed

- Extended Project with OSPO resources

## Version 2.0.11 (2026-08)

### changed

- Updated dependencies
- Updated Docker base image

## Version 2.0.10 (2026-06)

### changed

- Updated dependencies

## Version 2.0.9 (2026-05)

### changed

- Updated dependencies
- Updated Docker base image

## Version 2.0.8 (2026-04)

### changed

- Updated dependencies

## Version 2.0.7 (2026-04)

### changed

- Updated dependencies
- Updated Docker base image

## Version 2.0.6 (2026-03)

### added

- Actuator configuration
- SBOM generation

### changed

- Updated dependencies
- Updated Docker base image
- Updated Copyright Header

## Version 2.0.5 (2026-02)

### changed

- Updated dependencies