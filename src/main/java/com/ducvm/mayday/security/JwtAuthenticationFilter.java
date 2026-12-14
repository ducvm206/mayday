package com.ducvm.mayday.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import com.ducvm.mayday.service.LoginSessionService;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private final JwtService jwtService;
	private final LoginSessionService loginSessionService;
	private final CustomUserDetailsService userDetailsService;

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain
	) throws ServletException, IOException {

		String header = request.getHeader("Authorization");

		if (header == null || !header.startsWith("Bearer ")) {
			filterChain.doFilter(request, response);
			return;
		}

		try {
			String token = header.substring(7);

			String username = jwtService.extractUsername(token);
			Long sessionId = jwtService.extractSessionId(token);
			if (!loginSessionService.touch(sessionId, username)) {
				throw new JwtException("Login session is expired or revoked");
			}

			UserDetails user =
					userDetailsService.loadUserByUsername(username);

			if (!jwtService.isTokenValid(token, user)) {
				throw new JwtException("Invalid token");
			}

			UsernamePasswordAuthenticationToken authentication =
					new UsernamePasswordAuthenticationToken(
							user,
							null,
							user.getAuthorities()
					);

			authentication.setDetails(
					new WebAuthenticationDetailsSource()
							.buildDetails(request)
			);

			SecurityContextHolder.getContext()
					.setAuthentication(authentication);

		} catch (DisabledException ex) {
			writeError(response, HttpServletResponse.SC_FORBIDDEN, "1009", "Account is inactive");
			return;
		} catch (UsernameNotFoundException ex) {
			writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "9998", "Token is invalid");
			return;
		} catch (JwtException | AuthenticationException ex) {
			SecurityContextHolder.clearContext();
		}

		filterChain.doFilter(request, response);
	}

	private void rejectToken(HttpServletResponse response)
			throws IOException {

		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");

		response.getWriter().write("""
        {
            "code": "9998",
            "message": "Invalid or expired token",
            "data": null
        }
        """);
	}

	private void writeError(HttpServletResponse response, int status, String code, String message)
			throws IOException {
		response.setStatus(status);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + message + "\",\"data\":null}");
	}
}

