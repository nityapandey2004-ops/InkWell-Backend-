package com.inkwell.post.mapper;

import com.inkwell.post.dto.PostResponseDTO;
import com.inkwell.post.entity.Post;

import java.util.List;
import java.util.stream.Collectors;

public class PostMapper {

    private PostMapper() {}

    public static PostResponseDTO toResponseDTO(Post post) {
        if (post == null) {
            return null;
        }
        return new PostResponseDTO(
            post.getPostId(),
            post.getAuthorId(),
            post.getTitle(),
            post.getSlug(),
            post.getContent(),
            post.getExcerpt(),
            post.getFeaturedImageUrl(),
            post.getStatus(),
            post.getReadTimeMin(),
            post.getViewCount(),
            post.getLikesCount(),
            post.getCreatedAt(),
            post.getUpdatedAt(),
            post.getPublishedAt()
        );
    }

    public static List<PostResponseDTO> toResponseDTOList(List<Post> posts) {
        if (posts == null) {
            return List.of();
        }
        return posts.stream()
                .map(PostMapper::toResponseDTO)
                .collect(Collectors.toList());
    }
}
