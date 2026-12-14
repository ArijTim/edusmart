package com.edusmart.storage;

import com.edusmart.common.Exceptions.BadRequestException;
import com.edusmart.common.Exceptions.NotFoundException;
import com.edusmart.config.AppProperties;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Stores uploads on the local file system (a Docker volume in production).
 * Files get random UUID names; the type is verified from the file's magic bytes, not the client's claim.
 */
@Service
public class FileStorageService {
    private static final Pattern SAFE_NAME = Pattern.compile("^[a-f0-9-]{36}\\.(png|jpg|webp|pdf)$");

    public enum Kind {
        THUMBNAIL("thumbnails", 2L * 1024 * 1024),
        PDF("resources", 20L * 1024 * 1024);

        final String dir;
        final long maxBytes;

        Kind(String dir, long maxBytes) {
            this.dir = dir;
            this.maxBytes = maxBytes;
        }
    }

    public record StoredFile(String name, long size) {}

    private final Path root;

    public FileStorageService(AppProperties props) {
        this.root = Path.of(props.storage().uploadDir()).toAbsolutePath().normalize();
    }

    public StoredFile store(MultipartFile file, Kind kind) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("The file is empty");
        }
        if (file.getSize() > kind.maxBytes) {
            throw new BadRequestException("The file exceeds " + (kind.maxBytes / 1024 / 1024) + " MB");
        }
        String extension = detectExtension(file, kind);
        String name = UUID.randomUUID() + "." + extension;
        try (InputStream in = file.getInputStream()) {
            Path dir = Files.createDirectories(root.resolve(kind.dir));
            Files.copy(in, dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store file", e);
        }
        return new StoredFile(name, file.getSize());
    }

    public Resource load(Kind kind, String name) {
        if (name == null || !SAFE_NAME.matcher(name).matches()) {
            throw new NotFoundException("File not found");   // also blocks path traversal attempts
        }
        Path path = root.resolve(kind.dir).resolve(name);
        if (!Files.isRegularFile(path)) {
            throw new NotFoundException("File not found");
        }
        return new PathResource(path);
    }

    public void delete(Kind kind, String name) {
        if (name == null || !SAFE_NAME.matcher(name).matches()) {
            return;
        }
        try {
            Files.deleteIfExists(root.resolve(kind.dir).resolve(name));
        } catch (IOException ignored) {
            // Best effort: an orphan file is harmless.
        }
    }

    private static String detectExtension(MultipartFile file, Kind kind) {
        byte[] head = new byte[12];
        try (InputStream in = file.getInputStream()) {
            int read = in.readNBytes(head, 0, head.length);
            head = Arrays.copyOf(head, read);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (kind == Kind.PDF) {
            if (startsWith(head, "%PDF".getBytes())) return "pdf";
            throw new BadRequestException("Only PDF files are accepted");
        }
        if (startsWith(head, new byte[]{(byte) 0x89, 'P', 'N', 'G'})) return "png";
        if (startsWith(head, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) return "jpg";
        if (head.length >= 12 && startsWith(head, "RIFF".getBytes())
                && new String(head, 8, 4).equals("WEBP")) return "webp";
        throw new BadRequestException("Only PNG, JPEG or WebP images are accepted");
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) return false;
        }
        return true;
    }
}
