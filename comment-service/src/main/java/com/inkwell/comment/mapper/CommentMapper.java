package com.inkwell.comment.mapper;

import com.inkwell.comment.dto.CommentResponseDTO;
import com.inkwell.comment.entity.Comment;

import java.util.List;
import java.util.stream.Collectors;

public class CommentMapper {

    private CommentMapper() {}

    public static CommentResponseDTO toResponseDTO(Comment comment) {
        if (comment == null) {
            return null;
        }
        return new CommentResponseDTO(
            comment.getCommentId(),
            comment.getPostId(),
            comment.getAuthorId(),
            comment.getParentCommentId(),
            comment.getContent(),
            comment.getLikesCount(),
            comment.getStatus(),
            comment.getCreatedAt(),
            comment.getUpdatedAt()
        );
    }

    public static List<CommentResponseDTO> toResponseDTOList(List<Comment> comments) {
        if (comments == null) {
            return List.of();
        }
        return comments.stream()
                .map(CommentMapper::toResponseDTO)
                .collect(Collectors.toList());
    }
}
