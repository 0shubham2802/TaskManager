package com.taskmanager.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filter that intercepts incoming HTTP requests to check for a valid JWT token.
 * It extends {@link OncePerRequestFilter} to guarantee a single execution per request.
 * If a valid token is found, it extracts the user details and sets the authentication
 * in the Spring {@link org.springframework.security.core.context.SecurityContext}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService userDetailsService;

    /**
     * Performs the actual filtering logic. Checks for the presence of a JWT, validates it,
     * and populates the SecurityContext if valid.
     *
     * @param request  the incoming HTTP request
     * @param response the HTTP response
     * @param chain    the filter chain
     * @throws ServletException if a servlet error occurs
     * @throws IOException      if an I/O error occurs
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        try {
            // Extract the JWT token from the Authorization header
            String token = extractToken(request);
            
            // Validate the token and check if it's not empty
            if (StringUtils.hasText(token) && jwtTokenProvider.validateToken(token)) {
                // Retrieve the username (subject) from the token
                String username = jwtTokenProvider.getUsernameFromToken(token);
                
                // Load the user details associated with this username
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                // Create an authentication token containing the user details and authorities
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                
                // Attach the request details (like IP address, session ID) to the authentication object
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                // Set the authentication in the SecurityContext, making the user "authenticated" for this request
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        } catch (Exception e) {
            log.error("Could not set user authentication: {}", e.getMessage());
        }
        
        // Continue the filter chain
        chain.doFilter(request, response);
    }

    /**
     * Extracts the JWT token from the 'Authorization' header of the request.
     * The header should start with "Bearer ".
     *
     * @param request the HTTP request containing the headers
     * @return the extracted JWT token, or null if not found or malformed
     */
    private String extractToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        // Check if the header has text and starts with the "Bearer " prefix
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            return bearer.substring(7); // Return the token part after "Bearer "
        }
        return null;
    }
}
