package com.inkwell.post.utils;

import org.springframework.stereotype.Component;
import java.text.Normalizer;
import java.util.regex.Pattern;

@Component
public class SlugGenerator {

    public String generateSlug(String title) {
        if (title == null || title.trim().isEmpty()) {
            return "untitled";
        }

        // Convert to lowercase
        String slug = title.toLowerCase();

        // Normalize and remove accents
        slug = Normalizer.normalize(slug, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        slug = pattern.matcher(slug).replaceAll("");

        // Replace spaces and special characters with hyphens
        slug = slug.replaceAll("[^a-z0-9\\s-]", "");
        slug = slug.replaceAll("\\s+", "-");
        slug = slug.replaceAll("-+", "-");

        // Remove leading/trailing hyphens
        slug = slug.replaceAll("^-+", "");
        slug = slug.replaceAll("-+$", "");

        return slug;
    }
}
