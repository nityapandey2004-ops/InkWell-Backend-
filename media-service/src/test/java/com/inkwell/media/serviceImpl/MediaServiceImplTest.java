package com.inkwell.media.serviceImpl;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.inkwell.media.entity.Media;
import com.inkwell.media.exception.MediaUploadException;
import com.inkwell.media.exception.MediaNotFoundException;
import com.inkwell.media.repository.MediaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MediaServiceImplTest {

    @Mock
    private MediaRepository mediaRepository;

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    @InjectMocks
    private MediaServiceImpl mediaService;

    private Media media;

    @BeforeEach
    void setUp() {
        media = new Media();
        media.setMediaId(1L);
        media.setUploaderId(1L);
        media.setFilename("inkwell/test");
        media.setUrl("http://cloudinary.com/test.jpg");
        media.setIsDeleted(false);
    }

    @Test
    void uploadMedia_ValidFile_ShouldUploadAndSave() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(1024L);
        when(file.getContentType()).thenReturn("image/jpeg");
        when(file.getOriginalFilename()).thenReturn("test.jpg");
        when(file.getBytes()).thenReturn(new byte[]{1, 2, 3});

        Map<String, Object> uploadResult = new HashMap<>();
        uploadResult.put("secure_url", "http://cloudinary.com/test.jpg");
        uploadResult.put("public_id", "inkwell/test");

        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(uploadResult);
        when(mediaRepository.save(any(Media.class))).thenAnswer(i -> i.getArgument(0));

        Media result = mediaService.uploadMedia(file, 1L, "Alt Text");

        assertNotNull(result);
        assertEquals("http://cloudinary.com/test.jpg", result.getUrl());
        verify(mediaRepository).save(any());
    }

    @Test
    void uploadMedia_InvalidType_ShouldThrowException() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(1024L);
        when(file.getContentType()).thenReturn("application/exe");

        assertThrows(MediaUploadException.class, () -> mediaService.uploadMedia(file, 1L, "Alt"));
    }

    @Test
    void getMediaById_Found_ShouldReturnMedia() {
        when(mediaRepository.findByMediaId(1L)).thenReturn(Optional.of(media));
        Media result = mediaService.getMediaById(1L);
        assertEquals(1L, result.getMediaId());
    }

    @Test
    void deleteMedia_Found_ShouldMarkDeleted() {
        when(mediaRepository.findByMediaId(1L)).thenReturn(Optional.of(media));

        mediaService.deleteMedia(1L);

        assertTrue(media.getIsDeleted());
        verify(mediaRepository).save(media);
    }

    @Test
    void linkToPost_Found_ShouldSetPostId() {
        when(mediaRepository.findByMediaId(1L)).thenReturn(Optional.of(media));

        mediaService.linkToPost(1L, 100L);

        assertEquals(100L, media.getLinkedPostId());
        verify(mediaRepository).save(media);
    }

    @Test
    void cleanupDeleted_ShouldDeleteFromCloudinaryAndDB() throws IOException {
        media.setIsDeleted(true);
        when(mediaRepository.findByIsDeleted(true)).thenReturn(Arrays.asList(media));
        when(cloudinary.uploader()).thenReturn(uploader);

        mediaService.cleanupDeleted();

        verify(uploader).destroy(eq("inkwell/test"), anyMap());
        verify(mediaRepository).deleteByMediaId(1L);
    }

    @Test
    void simpleRepositoryOperations_ShouldDelegateAndUpdateEntities() {
        Media linked = new Media();
        linked.setMediaId(2L);
        linked.setLinkedPostId(100L);
        when(mediaRepository.findByUploaderId(1L)).thenReturn(List.of(media));
        when(mediaRepository.findByLinkedPostId(100L)).thenReturn(List.of(linked));
        when(mediaRepository.findByMediaId(1L)).thenReturn(Optional.of(media));
        when(mediaRepository.save(any(Media.class))).thenAnswer(i -> i.getArgument(0));
        when(mediaRepository.findByIsDeleted(false)).thenReturn(List.of(media));

        assertEquals(1, mediaService.getMediaByUploader(1L).size());
        assertEquals(1, mediaService.getMediaByPost(100L).size());
        assertEquals("Alt", mediaService.updateAltText(1L, "Alt").getAltText());
        mediaService.unlinkFromPost(1L);
        mediaService.unlinkAllFromPost(100L);
        assertEquals(1, mediaService.getAllMedia().size());
        assertNull(media.getLinkedPostId());
        assertNull(linked.getLinkedPostId());
        verify(mediaRepository).saveAll(List.of(linked));
    }

    @Test
    void missingMedia_ShouldThrowNotFound() {
        when(mediaRepository.findByMediaId(1L)).thenReturn(Optional.empty());

        assertThrows(MediaNotFoundException.class, () -> mediaService.getMediaById(1L));
        assertThrows(MediaNotFoundException.class, () -> mediaService.deleteMedia(1L));
        assertThrows(MediaNotFoundException.class, () -> mediaService.updateAltText(1L, "Alt"));
        assertThrows(MediaNotFoundException.class, () -> mediaService.linkToPost(1L, 2L));
        assertThrows(MediaNotFoundException.class, () -> mediaService.unlinkFromPost(1L));
    }

    @Test
    void uploadMedia_EmptyOrTooLargeFiles_ShouldThrowException() {
        MultipartFile empty = mock(MultipartFile.class);
        when(empty.isEmpty()).thenReturn(true);

        MultipartFile large = mock(MultipartFile.class);
        when(large.isEmpty()).thenReturn(false);
        when(large.getSize()).thenReturn(11L * 1024 * 1024);

        assertThrows(MediaUploadException.class, () -> mediaService.uploadMedia(empty, 1L, "Alt"));
        assertThrows(MediaUploadException.class, () -> mediaService.uploadMedia(large, 1L, "Alt"));
    }
}
