package es.uclm.nester.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import es.uclm.nester.domain.Property;

class PropertyImageStorageServiceTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void shouldStoreSupportedImageAndReturnPublicPath() throws IOException {
        PropertyImageStorageService service =
                new PropertyImageStorageService(temporaryDirectory.toString());
        byte[] content = {1, 2, 3};
        MultipartFile image = new MockMultipartFile(
                "images",
                "casa.jpg",
                "image/jpeg",
                content);

        List<String> imagePaths = service.storeImages(List.of(image));

        assertEquals(1, imagePaths.size());
        assertEquals("/uploads/properties/", imagePaths.get(0).substring(0, 20));

        String fileName = imagePaths.get(0).substring(
                "/uploads/properties/".length());
        Path savedFile = temporaryDirectory
                .resolve("properties")
                .resolve(fileName);

        assertArrayEquals(content, Files.readAllBytes(savedFile));
    }

    @Test
    void shouldRejectMoreThanFiveImages() {
        PropertyImageStorageService service =
                new PropertyImageStorageService(temporaryDirectory.toString());

        List<MultipartFile> images = List.of(
                image("one.png"),
                image("two.png"),
                image("three.png"),
                image("four.png"),
                image("five.png"),
                image("six.png"));

        assertEquals(5, Property.MAX_IMAGES);
        assertThrows(
                IllegalArgumentException.class,
                () -> service.storeImages(images));
    }

    @Test
    void shouldDeleteEarlierFilesWhenAnotherImageHasUnsupportedType()
            throws IOException {
        PropertyImageStorageService service =
                new PropertyImageStorageService(temporaryDirectory.toString());

        MultipartFile validImage = image("casa.png");
        MultipartFile invalidImage = new MockMultipartFile(
                "images",
                "documento.txt",
                "text/plain",
                new byte[] {1});

        List<MultipartFile> images = List.of(validImage, invalidImage);
        assertThrows(
                IllegalArgumentException.class,
                () -> service.storeImages(images));

        try (var files = Files.list(temporaryDirectory.resolve("properties"))) {
            assertEquals(0, files.count());
        }
    }

    private static MultipartFile image(String fileName) {
        return new MockMultipartFile(
                "images",
                fileName,
                "image/png",
                new byte[] {1, 2, 3});
    }
}
