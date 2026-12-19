package com.fitloop.avatar.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
public class LocalStorageService {

    private final Path root;

    public LocalStorageService(@Value("${fitloop.storage.root:storage}") String root) {
        this.root = Paths.get(root).toAbsolutePath().normalize();
    }

    public String save(Long userId, Long avatarId, String view, MultipartFile file) {
        try {
            Path dir = root.resolve("avatars")
                    .resolve(String.valueOf(userId))
                    .resolve(String.valueOf(avatarId));
            Files.createDirectories(dir);
            Path target = dir.resolve(view.toLowerCase() + ".jpg");
            Files.deleteIfExists(target);
            file.transferTo(target.toFile());
            return root.relativize(target).toString().replace('\\', '/');
        } catch (IOException e) {
            throw new IllegalStateException("Could not store avatar photo", e);
        }
    }

    public byte[] read(String objectKey) {
        try {
            return Files.readAllBytes(root.resolve(objectKey).normalize());
        } catch (IOException e) {
            throw new IllegalStateException("Could not read avatar photo", e);
        }
    }

    public void delete(String objectKey) {
        try {
            Files.deleteIfExists(root.resolve(objectKey).normalize());
        } catch (IOException e) {
            throw new IllegalStateException("Could not delete avatar photo", e);
        }
    }
}
