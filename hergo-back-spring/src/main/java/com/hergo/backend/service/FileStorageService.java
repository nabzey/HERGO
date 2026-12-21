package com.hergo.backend.service;

import com.hergo.backend.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

/**
 * Stockage local des images (avatars, photos de logements).
 * Les fichiers sont servis sous /api/uploads/**. Un stockage objet (Cloudinary, S3)
 * peut remplacer cette implémentation en production.
 */
@Service
public class FileStorageService {

    private static final long MAX_SIZE = 5 * 1024 * 1024;
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
        "image/jpeg", ".jpg",
        "image/png", ".png",
        "image/webp", ".webp"
    );

    private final Path root;
    private final String publicBaseUrl;

    public FileStorageService(@Value("${app.upload-dir:uploads}") String uploadDir,
                              @Value("${app.public-base-url:http://localhost:5000/api}") String publicBaseUrl) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    public Path getRoot() {
        return root;
    }

    /** Enregistre l'image et renvoie son URL publique. */
    public String storeImage(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Aucun fichier reçu.");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("Le fichier est trop volumineux (max 5 Mo).");
        }
        String extension = ALLOWED_TYPES.get(file.getContentType());
        if (extension == null) {
            throw new BusinessException("Format non accepté : utilisez JPEG, PNG ou WebP.");
        }
        // Le nom est généré côté serveur : le nom d'origine n'est jamais utilisé dans le chemin
        String filename = UUID.randomUUID() + extension;
        try {
            Path dir = root.resolve(folder).normalize();
            Files.createDirectories(dir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, dir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new BusinessException("Impossible d'enregistrer le fichier.");
        }
        return publicBaseUrl + "/uploads/" + folder + "/" + filename;
    }
}
