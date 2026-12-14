package com.eventbooking.api_gateway;

import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PreflightCorsFilter extends OncePerRequestFilter {
	private static final String FRONTEND_ORIGIN = "http://localhost:5173";
	private static final Set<String> ALLOWED_METHODS = Set.of("GET", "POST", "PUT", "DELETE");
	private static final Set<String> ALLOWED_HEADERS = Set.of("authorization", "content-type");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String origin = request.getHeader("Origin");
		String requestedMethod = request.getHeader("Access-Control-Request-Method");
		if (!"OPTIONS".equals(request.getMethod()) || origin == null || requestedMethod == null) {
			chain.doFilter(request, response);
			return;
		}

		if (!FRONTEND_ORIGIN.equals(origin) || !ALLOWED_METHODS.contains(requestedMethod.toUpperCase(Locale.ROOT))
				|| !requestedHeadersAllowed(request.getHeader("Access-Control-Request-Headers"))) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			return;
		}

		response.setHeader("Access-Control-Allow-Origin", FRONTEND_ORIGIN);
		response.setHeader("Access-Control-Allow-Credentials", "true");
		response.setHeader("Access-Control-Allow-Methods", String.join(",", ALLOWED_METHODS));
		response.setHeader("Access-Control-Allow-Headers", "Authorization,Content-Type");
		response.setHeader("Vary", "Origin, Access-Control-Request-Method, Access-Control-Request-Headers");
		response.setStatus(HttpServletResponse.SC_NO_CONTENT);
	}

	private boolean requestedHeadersAllowed(String requestedHeaders) {
		if (requestedHeaders == null || requestedHeaders.isBlank()) {
			return true;
		}
		return Arrays.stream(requestedHeaders.split(","))
				.map(header -> header.trim().toLowerCase(Locale.ROOT))
				.allMatch(ALLOWED_HEADERS::contains);
	}
}
