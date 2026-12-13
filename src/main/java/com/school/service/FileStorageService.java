package com.school.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Validates uploads (type, size, content) and stores them. Images are resized and recompressed. */
@Service
public class FileStorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int MAX_WIDTH = 1600;
    private static final long MAX_PIXELS = 40_000_000L;
    private static final Set<String> IMAGE_EXT = Set.of("jpg", "jpeg", "png");

    private final Path root;

    public FileStorageService(@Value("${app.upload-dir}") String dir) throws IOException {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
        Files.createDirectories(root.resolve("images"));
        Files.createDirectories(root.resolve("docs"));
    }

    /** @return relative path such as images/uuid.jpg */
    public String saveImage(MultipartFile file) throws IOException {
        validate(file, IMAGE_EXT, "Only JPG and PNG images are allowed");
        BufferedImage src;
        try (InputStream in = file.getInputStream()) {
            src = ImageIO.read(in);
        }
        if (src == null) throw new IllegalArgumentException("File is not a valid image");
        if ((long) src.getWidth() * src.getHeight() > MAX_PIXELS)
            throw new IllegalArgumentException("Image dimensions are too large");

        double scale = Math.min(1.0, (double) MAX_WIDTH / src.getWidth());
        int w = Math.max(1, (int) (src.getWidth() * scale));
        int h = Math.max(1, (int) (src.getHeight() * scale));

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();

        String name = "images/" + UUID.randomUUID() + ".jpg";
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(root.resolve(name).toFile())) {
            ImageWriteParam p = writer.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality(0.8f);
            writer.setOutput(ios);
            writer.write(null, new IIOImage(out, null, null), p);
        } finally {
            writer.dispose();
        }
        return name;
    }

    /** @return relative path such as docs/uuid.pdf */
    public String savePdf(MultipartFile file) throws IOException {
        validate(file, Set.of("pdf"), "Only PDF files are allowed");
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(5);
            if (!"%PDF-".equals(new String(head, StandardCharsets.US_ASCII)))
                throw new IllegalArgumentException("File is not a valid PDF");
        }
        String name = "docs/" + UUID.randomUUID() + ".pdf";
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, root.resolve(name));
        }
        return name;
    }

    /** Safe display name for an uploaded file. */
    public static String displayName(MultipartFile file) {
        String n = file.getOriginalFilename();
        if (n == null || n.isBlank()) return "attachment.pdf";
        n = n.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1);
        return n.length() > 150 ? n.substring(n.length() - 150) : n;
    }

    private void validate(MultipartFile file, Set<String> allowedExt, String extMessage) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("No file selected");
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("File is larger than 5 MB");
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1) : "";
        if (!allowedExt.contains(ext)) throw new IllegalArgumentException(extMessage);
    }
}
