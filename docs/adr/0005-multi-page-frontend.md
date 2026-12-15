# ADR 0005: Multi-page frontend instead of an SPA router

- **Status:** Accepted
- **Date:** 2026-12-15
- **Related:** D1, D10, [ADR 0003](0003-single-deployable.md), Tasks 06, 24–27

## Context

The frontend has three screens in v1: the catalogue (with filters, search and pagination), the record detail and the cart. It is framework-free TypeScript built with Vite (D1) and served as static files by Spring Boot ([ADR 0003](0003-single-deployable.md)).

A single-page application with a client-side router would need either a hand-written router or a library, plus a server fallback that returns `index.html` for unknown paths so that reloads and deep links work. That fallback must not swallow API 404s or static-file 404s, which is a common source of subtle bugs.

## Decision

Build a multi-page application: one HTML file per screen (`index.html` for the catalogue, `record.html?id=…` for the detail, `cart.html` for the cart), configured as Vite multi-page inputs. Page state (filters, search term, page number, record id) lives in the query string. Shared code (the API client, the header with the cart count) is a TypeScript module imported by each page. There is no client-side router and no server fallback.

## Alternatives considered

- **SPA with a hand-written router.** More code to write and test, and needs the server fallback. Rejected.
- **SPA framework with its router.** Contradicts D1 (framework-free) and adds dependencies with no testing benefit. Rejected.

## Consequences

- Every URL is a real static file; reloads, deep links and the browser's back button work without extra code.
- Playwright navigates to real URLs, and tests can open any screen directly with its query string.
- Shared state across pages (the cart id) has to be stored explicitly (for example in `localStorage`); cross-page state bugs are a UI E2E risk covered by the regression suite.
- Each navigation reloads the page. For a small catalogue shop this cost is acceptable.
