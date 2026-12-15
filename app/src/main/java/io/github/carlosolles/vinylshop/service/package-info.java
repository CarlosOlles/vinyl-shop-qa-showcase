/**
 * Business layer: use cases and transaction boundaries.
 *
 * <p>Services hold the rules (stock checks, cart totals, filtering) and call
 * repositories. They are the main target of unit and mutation tests (see
 * docs/test-strategy.md), so they must not depend on the web layer.
 */
package io.github.carlosolles.vinylshop.service;
