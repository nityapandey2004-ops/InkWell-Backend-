package com.inkwell.auth.security;

import com.inkwell.auth.entity.User;
import com.inkwell.auth.entity.User.Provider;
import com.inkwell.auth.entity.User.Role;
import com.inkwell.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    @Lazy
    private PasswordEncoder passwordEncoder;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);

        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        Map<String, Object> attributes = oAuth2User.getAttributes();

        String email = "";
        String name = "";
        String avatarUrl = "";
        Provider provider = Provider.LOCAL;

        if ("google".equalsIgnoreCase(registrationId)) {
            email = (String) attributes.get("email");
            name = (String) attributes.get("name");
            avatarUrl = (String) attributes.get("picture");
            provider = Provider.GOOGLE;
        } else if ("github".equalsIgnoreCase(registrationId)) {
            // GitHub might not have email public, but usually it's in attributes or login
            email = attributes.containsKey("email") && attributes.get("email") != null 
                    ? (String) attributes.get("email") 
                    : attributes.get("login") + "@github.com";
            name = attributes.containsKey("name") && attributes.get("name") != null
                    ? (String) attributes.get("name")
                    : (String) attributes.get("login");
            avatarUrl = (String) attributes.get("avatar_url");
            provider = Provider.GITHUB;
        }

        // Check if user exists
        Optional<User> userOptional = userRepository.findByEmail(email);
        User user;

        if (userOptional.isPresent()) {
            user = userOptional.get();
            // Update provider if needed (e.g. they registered via email, now logging in with Google)
            if (user.getProvider() == Provider.LOCAL) {
                user.setProvider(provider);
                userRepository.save(user);
            }
        } else {
            try {
                // Create new user
                user = new User();
                user.setEmail(email);
                // Generate a username from email or name
                String baseUsername = "user";
                if (email != null && email.contains("@")) {
                    baseUsername = email.split("@")[0].replaceAll("[^a-zA-Z0-9]", "");
                }
                if (baseUsername.isEmpty()) baseUsername = "user";
                
                String username = baseUsername;
                int counter = 1;
                while (userRepository.existsByUsername(username)) {
                    username = baseUsername + counter;
                    counter++;
                }
                user.setUsername(username);
                
                if (name != null && name.length() > 255) name = name.substring(0, 255);
                user.setFullName(name);
                
                if (avatarUrl != null && avatarUrl.length() > 255) {
                    // Truncating avatar URL might break it, but prevents DB constraint violation
                    avatarUrl = avatarUrl.substring(0, 255);
                }
                user.setAvatarUrl(avatarUrl);
                
                user.setRole(Role.READER);
                user.setProvider(provider);
                user.setIsActive(true);
                user.setCreatedAt(LocalDateTime.now());
                user.setUpdatedAt(LocalDateTime.now());
                // Random password for OAuth2 users since they won't use it
                user.setPasswordHash(passwordEncoder.encode(java.util.UUID.randomUUID().toString()));
                
                userRepository.save(user);
                System.out.println("Successfully created new OAuth user: " + email);
            } catch (Exception e) {
                System.err.println("Error creating OAuth user: " + e.getMessage());
                e.printStackTrace();
                throw new OAuth2AuthenticationException("Failed to create user account: " + e.getMessage());
            }
        }

        return new DefaultOAuth2User(
                Collections.emptyList(),
                attributes,
                "google".equalsIgnoreCase(registrationId) ? "email" : "login" // Name attribute key
        );
    }
}
