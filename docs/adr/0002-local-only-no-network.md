# 0002. Local storage only, no backend or network

**Status:** Accepted
**Date:** 2026-12-08

## Context

The product is for one person on one device, used for a few seconds several times a day ([docs/01-product-spec.md](../01-product-spec.md)). Accounts, sync and multiple devices are non-goals for v1. The privacy policy promises that nothing leaves the device.

## Decision

All data stays on the device in Room and DataStore. There is no backend, no network stack and no `INTERNET` permission. Backup is left to the operating system's own device backup.

## Consequences

- No analytics, crash reporting or remote config.
- The privacy policy (`docs/privacy/index.html`) depends on this; any change that sends or asks for something new must update it.
- The architecture must not block sync later: models and repositories do not assume a single source forever, but nothing is built for it now.

## Related rules

ARCH-04, ARCH-18, ARCH-92, DEV-51, DEV-54
