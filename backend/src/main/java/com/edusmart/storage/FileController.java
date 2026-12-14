package com.edusmart.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/** Public course thumbnails (the catalog is public). PDFs go through access-checked endpoints instead. */
@RestController
@RequiredArgsConstructor
public class FileController {
    private final FileStorageService storage;

    @GetMapping("/api/files/thumbnails/{name}")
    public ResponseEntity<Resource> thumbnail(@PathVariable String name) {
        Resource file = storage.load(FileStorageService.Kind.THUMBNAIL, name);
        MediaType type = MediaTypeFactory.getMediaType(name).orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok().contentType(type)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .body(file);
    }
}
