package com.inkwell.newsletter.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserSummaryDTO {
    private Long userId;
    private String username;
    private String email;
    private String fullName;
    private String avatarUrl;
    private String role;
}
