package io.github.carlosolles.vinylshop.controller;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.web.servlet.FilterRegistration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

/**
 * Sends {@code Cache-Control: no-store} with every answer under {@code /api/carts}
 * (Task 45). Without it the browser may keep a cart and, when Back reloads a page,
 * show it again with the quantities and total from before the last change.
 *
 * <p>{@code no-store} and not {@code no-cache}: with {@code no-cache} the browser may
 * still reuse a stored answer, without asking the server, on a history navigation.
 * https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Cache-Control#no-cache
 *
 * <p>A filter and not code in {@link CartController}: Spring MVC answers an unknown
 * path, a wrong method or a wrong content type before it reaches the controller,
 * and those answers need the header too. See docs/api-conventions.md, section 9.
 */
@Component
// "/api/carts/*" also matches "/api/carts" itself (Jakarta Servlet, "Specification of Mappings").
// https://docs.spring.io/spring-boot/api/java/org/springframework/boot/web/servlet/FilterRegistration.html
@FilterRegistration(urlPatterns = "/api/carts/*")
class CartNoStoreFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // Before the rest of the chain: once the body is on its way, headers are ignored.
        response.setHeader(HttpHeaders.CACHE_CONTROL, CacheControl.noStore().getHeaderValue());
        chain.doFilter(request, response);
    }
}
