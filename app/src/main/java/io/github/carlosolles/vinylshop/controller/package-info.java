/**
 * HTTP layer: REST controllers and request/response DTOs.
 *
 * <p>Controllers translate HTTP to service calls and back, and nothing else: no
 * business rules and no repository access, so business logic stays testable
 * without a web server. Every endpoint shows up in the springdoc OpenAPI spec.
 */
package io.github.carlosolles.vinylshop.controller;
