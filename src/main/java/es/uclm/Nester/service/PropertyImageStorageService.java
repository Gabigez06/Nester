package es.uclm.nester.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import es.uclm.nester.domain.Property;

@Service
public class PropertyImageStorageService {

    private final Path propertyImageDirectory;

    public PropertyImageStorageService(
            @Value("${nester.uploads.directory:uploads}") String uploadsDirectory) {
        this.propertyImageDirectory = Path.of(uploadsDirectory)
                .toAbsolutePath()
                .normalize()
                .resolve("properties");
    }

    public List<String> storeImages(List<MultipartFile> images) {
        List<MultipartFile> selectedImages = images == null
                ? List.of()
                : images.stream()
                        .filter(image -> image != null && !image.isEmpty())
                        .toList();

        if (selectedImages.size() > Property.MAX_IMAGES) {
            throw new IllegalArgumentException(
                    "Un inmueble puede tener como máximo 5 imágenes.");
        }

        if (selectedImages.isEmpty()) {
            return List.of();
        }

        List<Path> storedFiles = new ArrayList<>();
        List<String> imagePaths = new ArrayList<>();

        try {
            Files.createDirectories(propertyImageDirectory);

            for (MultipartFile image : selectedImages) {
                String extension = extensionFor(image.getContentType());
                String fileName = UUID.randomUUID() + extension;
                Path destination = propertyImageDirectory.resolve(fileName);
                storedFiles.add(destination);

                try (InputStream inputStream = image.getInputStream()) {
                    Files.copy(inputStream, destination);
                }

                imagePaths.add("/uploads/properties/" + fileName);
            }

            return imagePaths;
        } catch (IOException exception) {
            deleteStoredFiles(storedFiles);
            throw new IllegalArgumentException(
                    "No se pudieron guardar las imágenes del inmueble.",
                    exception);
        } catch (RuntimeException exception) {
            deleteStoredFiles(storedFiles);
            throw exception;
        }
    }

    public void deleteImages(List<String> imagePaths) {
        if (imagePaths == null || imagePaths.isEmpty()) {
            return;
        }

        List<Path> storedFiles = new ArrayList<>();
        String expectedPrefix = "/uploads/properties/";

        for (String imagePath : imagePaths) {
            if (!isValidStoredImagePath(imagePath, expectedPrefix)) {
                continue;
            }

            String fileName = imagePath.substring(expectedPrefix.length());
            Path storedFile = propertyImageDirectory.resolve(fileName).normalize();
            if (storedFile.startsWith(propertyImageDirectory)) {
                storedFiles.add(storedFile);
            }
        }

        deleteStoredFiles(storedFiles);
    }

    private static boolean isValidStoredImagePath(String imagePath, String expectedPrefix) {
        if (imagePath == null || !imagePath.startsWith(expectedPrefix)) {
            return false;
        }
        String fileName = imagePath.substring(expectedPrefix.length());
        return !fileName.isBlank()
                && !fileName.contains("/")
                && !fileName.contains("\\");
    }

    private static String extensionFor(String contentType) {
        if (contentType == null) {
            throw new IllegalArgumentException(
                    "El archivo debe ser una imagen JPG, PNG o WebP.");
        }

        return switch (contentType.toLowerCase()) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new IllegalArgumentException(
                    "El archivo debe ser una imagen JPG, PNG o WebP.");
        };
    }

    private static void deleteStoredFiles(List<Path> storedFiles) {
        for (Path storedFile : storedFiles) {
            try {
                Files.deleteIfExists(storedFile);
            } catch (IOException ignored) {
                // Se conserva el error original que provocó la limpieza.
            }
        }
    }
}
