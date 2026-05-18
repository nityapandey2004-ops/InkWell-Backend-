package com.inkwell.auth.security;

import com.inkwell.auth.entity.User;
import com.inkwell.auth.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.Optional;

@Component
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        
        // Extract email based on provider
        String email = "";
        if (oAuth2User.getAttributes().containsKey("email") && oAuth2User.getAttributes().get("email") != null) {
            email = (String) oAuth2User.getAttributes().get("email");
        } else if (oAuth2User.getAttributes().containsKey("login")) {
            email = oAuth2User.getAttributes().get("login") + "@github.com";
        }

        Optional<User> userOptional = userRepository.findByEmail(email);
        
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            // Generate JWT Token
            String token = jwtUtil.generateToken(user.getUsername(), user.getRole().name(), user.getUserId());
            
            // Redirect to frontend with token
            String targetUrl = UriComponentsBuilder.fromUriString(frontendUrl + "/oauth2/redirect")
                    .queryParam("token", token)
                    .build().toUriString();
                    
            getRedirectStrategy().sendRedirect(request, response, targetUrl);
        } else {
            // Fallback if user creation failed in CustomOAuth2UserService
            getRedirectStrategy().sendRedirect(request, response, frontendUrl + "/login?error=oauth2_failed");
        }
    }
}
