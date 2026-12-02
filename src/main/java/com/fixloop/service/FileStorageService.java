package com.fixloop.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Saves invoice files to disk with a random name. Only PDF, PNG and JPG, checked by extension and file header. */
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED = Set.of("pdf", "png", "jpg", "jpeg");

    private final Path root;

    public FileStorageService(@Value("${app.upload-dir}") String dir) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create upload folder " + root, e);
        }
    }

    public record ValidatedUpload(byte[] bytes, String extension, String contentType) {
    }

    public String store(MultipartFile file) {
        ValidatedUpload upload = readAndValidate(file);
        try {
            String name = UUID.randomUUID() + "." + upload.extension();
            Files.write(root.resolve(name), upload.bytes());
            return name;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the file.");
        }
    }

    public ValidatedUpload readAndValidate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a file to upload.");
        }
        String ext = extension(file.getOriginalFilename());
        try {
            byte[] bytes = file.getBytes();
            if (!ALLOWED.contains(ext) || !headerMatches(ext, bytes)) {
                throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Only PDF, PNG and JPG files are allowed.");
            }
            return new ValidatedUpload(bytes, ext, contentType(file.getOriginalFilename()));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read the file.");
        }
    }

    public Resource load(String name) {
        try {
            Path p = root.resolve(name).normalize();
            if (!p.startsWith(root) || !Files.exists(p)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found.");
            }
            return new UrlResource(p.toUri());
        } catch (MalformedURLException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found.");
        }
    }

    public void delete(String name) {
        if (name == null) return;
        try {
            Path p = root.resolve(name).normalize();
            if (p.startsWith(root)) Files.deleteIfExists(p);
        } catch (IOException ignored) {
            // an orphan file is better than a failed request
        }
    }

    public String contentType(String name) {
        String ext = extension(name);
        return switch (ext) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            default -> "image/jpeg";
        };
    }

    private static String extension(String name) {
        if (name == null || !name.contains(".")) return "";
        return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private static boolean headerMatches(String ext, byte[] h) {
        return switch (ext) {
            case "pdf" -> h.length >= 4 && h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F';
            case "png" -> h.length >= 4 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            default -> h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
        };
    }
}
