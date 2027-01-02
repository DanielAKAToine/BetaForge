package com.betaforge.project;

import com.betaforge.config.Guard;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

@RestController
public class ImageController {
    private final ProjectImageRepository images;

    public ImageController(ProjectImageRepository images) {
        this.images = images;
    }

    @GetMapping("/api/images/{id}")
    ResponseEntity<byte[]> image(@PathVariable UUID id) {
        ProjectImage image = images.findById(id).orElseThrow(Guard::notFound);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getContentType()))
                // An image never changes: a new upload gets a new id.
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)))
                .body(image.getData());
    }
}
