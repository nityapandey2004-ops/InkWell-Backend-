package com.inkwell.media.controller;

import com.inkwell.media.client.AuditClient;
import com.inkwell.media.dto.MediaAltTextUpdateDTO;
import com.inkwell.media.dto.MediaLinkDTO;
import com.inkwell.media.dto.MediaResponseDTO;
import com.inkwell.media.entity.Media;
import com.inkwell.media.security.JwtUtil;
import com.inkwell.media.service.MediaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MediaControllerTest {

    @Mock
    private MediaService mediaService;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuditClient auditClient;

    @InjectMocks
    private MediaController mediaController;

    @Test
    void uploadMedia_Success_ShouldReturnCreated() {
        String authHeader = "Bearer token";
        MultipartFile file = mock(MultipartFile.class);
        Media media = new Media();
        media.setMediaId(1L);
        media.setUploaderId(10L);
        
        when(jwtUtil.extractUserId(anyString())).thenReturn(10L);
        when(mediaService.uploadMedia(any(), anyLong(), any())).thenReturn(media);

        ResponseEntity<?> response = mediaController.uploadMedia(file, authHeader, "Alt");

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void getMediaById_ShouldReturnResponse() {
        Media media = new Media();
        media.setMediaId(1L);
        media.setUploaderId(10L);
        when(mediaService.getMediaById(1L)).thenReturn(media);

        ResponseEntity<?> response = mediaController.getMediaById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getAllMedia_Admin_ShouldReturnList() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(mediaService.getAllMedia()).thenReturn(Arrays.asList(new Media()));

        ResponseEntity<?> response = mediaController.getAllMedia(authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> body = (List<?>) response.getBody();
        assertEquals(1, body.size());
    }

    @Test
    void updateAltText_Owner_ShouldReturnOk() {
        String authHeader = "Bearer token";
        MediaAltTextUpdateDTO request = new MediaAltTextUpdateDTO();
        request.setAltText("New Alt");
        
        Media media = new Media();
        media.setUploaderId(10L);
        
        when(mediaService.getMediaById(1L)).thenReturn(media);
        when(jwtUtil.extractUserId(anyString())).thenReturn(10L);
        when(mediaService.updateAltText(anyLong(), anyString())).thenReturn(media);

        ResponseEntity<?> response = mediaController.updateAltText(1L, authHeader, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void deleteMedia_Owner_ShouldReturnOk() {
        String authHeader = "Bearer token";
        Media media = new Media();
        media.setUploaderId(10L);
        
        when(mediaService.getMediaById(1L)).thenReturn(media);
        when(jwtUtil.extractUserId(anyString())).thenReturn(10L);

        ResponseEntity<?> response = mediaController.deleteMedia(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(mediaService).deleteMedia(1L);
    }

    @Test
    void cleanupDeleted_Admin_ShouldReturnOk() {
        String authHeader = "Bearer adminToken";
        when(jwtUtil.extractRole("adminToken")).thenReturn("ADMIN");
        when(jwtUtil.extractUserId("adminToken")).thenReturn(10L);

        ResponseEntity<?> response = mediaController.cleanupDeleted(authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(mediaService).cleanupDeleted();
        verify(auditClient).createAuditLog(any());
    }

    @Test
    void uploadMedia_InvalidToken_ShouldReturnBadRequest() {
        MultipartFile file = mock(MultipartFile.class);

        ResponseEntity<?> response = mediaController.uploadMedia(file, null, "Alt");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void mediaListingEndpoints_ShouldEnforceOwnerOrAdmin() {
        Media media = new Media();
        media.setUploaderId(20L);
        when(jwtUtil.extractUserId("reader")).thenReturn(10L);
        when(jwtUtil.extractRole("reader")).thenReturn("READER");
        when(jwtUtil.extractUserId("admin")).thenReturn(99L);
        when(jwtUtil.extractRole("admin")).thenReturn("ADMIN");
        when(mediaService.getMediaByUploader(20L)).thenReturn(List.of(media));
        when(mediaService.getMediaByPost(5L)).thenReturn(List.of(media));

        assertEquals(HttpStatus.FORBIDDEN, mediaController.getMediaByUploader(20L, "Bearer reader").getStatusCode());
        assertEquals(HttpStatus.OK, mediaController.getMediaByUploader(20L, "Bearer admin").getStatusCode());
        assertEquals(HttpStatus.OK, mediaController.getMediaByPost(5L).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, mediaController.getAllMedia("Bearer reader").getStatusCode());
    }

    @Test
    void mediaMutations_ShouldAllowAdminAndRejectOtherUsers() {
        Media media = new Media();
        media.setUploaderId(20L);
        MediaAltTextUpdateDTO alt = new MediaAltTextUpdateDTO();
        alt.setAltText("New");
        MediaLinkDTO link = new MediaLinkDTO();
        link.setPostId(5L);

        when(mediaService.getMediaById(1L)).thenReturn(media);
        when(jwtUtil.extractUserId("reader")).thenReturn(10L);
        when(jwtUtil.extractRole("reader")).thenReturn("READER");
        when(jwtUtil.extractUserId("admin")).thenReturn(99L);
        when(jwtUtil.extractRole("admin")).thenReturn("ADMIN");
        when(mediaService.updateAltText(1L, "New")).thenReturn(media);

        assertEquals(HttpStatus.FORBIDDEN, mediaController.updateAltText(1L, "Bearer reader", alt).getStatusCode());
        assertEquals(HttpStatus.OK, mediaController.updateAltText(1L, "Bearer admin", alt).getStatusCode());
        assertEquals(HttpStatus.OK, mediaController.linkToPost(1L, "Bearer admin", link).getStatusCode());
        assertEquals(HttpStatus.OK, mediaController.unlinkFromPost(1L, "Bearer admin").getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, mediaController.deleteMedia(1L, "Bearer reader").getStatusCode());
        verify(mediaService).linkToPost(1L, 5L);
        verify(mediaService).unlinkFromPost(1L);
    }

    @Test
    void internalAndCleanupEndpoints_ShouldEnforceAccess() {
        org.springframework.test.util.ReflectionTestUtils.setField(mediaController, "internalServiceToken", "service-token");
        when(jwtUtil.extractRole("reader")).thenReturn("READER");

        assertEquals(HttpStatus.FORBIDDEN, mediaController.unlinkAllFromPost(5L, "bad").getStatusCode());
        assertEquals(HttpStatus.OK, mediaController.unlinkAllFromPost(5L, "service-token").getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, mediaController.cleanupDeleted("Bearer reader").getStatusCode());
        verify(mediaService).unlinkAllFromPost(5L);
    }
}
