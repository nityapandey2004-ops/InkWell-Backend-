package com.inkwell.media.mapper;

import com.inkwell.media.dto.MediaResponseDTO;
import com.inkwell.media.entity.Media;

import java.util.List;
import java.util.stream.Collectors;

public class MediaMapper {

    private MediaMapper() {
        // Utility class, prevent instantiation
    }

    /**
     * Convert a Media entity to a MediaResponseDTO.
     */
    public static MediaResponseDTO toResponseDTO(Media media) {
        if (media == null) {
            return null;
        }
        return new MediaResponseDTO(
                media.getMediaId(),
                media.getUploaderId(),
                media.getFilename(),
                media.getOriginalName(),
                media.getUrl(),
                media.getMimeType(),
                media.getSizeKb(),
                media.getAltText(),
                media.getLinkedPostId(),
                media.getUploadedAt(),
                media.getIsDeleted()
        );
    }

    /**
     * Convert a list of Media entities to a list of MediaResponseDTOs.
     */
    public static List<MediaResponseDTO> toResponseDTOList(List<Media> mediaList) {
        if (mediaList == null) {
            return List.of();
        }
        return mediaList.stream()
                .map(MediaMapper::toResponseDTO)
                .collect(Collectors.toList());
    }
}
