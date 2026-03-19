package com.lobster.studio.converter.controller;

import com.lobster.studio.converter.service.ConversionHistoryItem;
import com.lobster.studio.converter.service.ConversionHistoryRepository;
import com.lobster.studio.converter.service.ConversionResult;
import com.lobster.studio.converter.service.ImageConversionService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/api/conversions")
public class ConversionController {

    private final ImageConversionService imageConversionService;
    private final ConversionHistoryRepository conversionHistoryRepository;

    public ConversionController(
            ImageConversionService imageConversionService,
            ConversionHistoryRepository conversionHistoryRepository
    ) {
        this.imageConversionService = imageConversionService;
        this.conversionHistoryRepository = conversionHistoryRepository;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("status", "ok");
        payload.put("service", "image-converter-backend");
        payload.put("formats", new String[]{"word", "pdf"});
        payload.put("historyEnabled", true);
        return payload;
    }

    @GetMapping("/history")
    public List<ConversionHistoryItem> history() {
        return conversionHistoryRepository.findRecent(10);
    }

    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ByteArrayResource> convert(@RequestParam("file") MultipartFile file) throws IOException {
        ConversionResult result = imageConversionService.convert(file);
        String baseName = StringUtils.stripFilenameExtension(result.originalFilename());
        if (baseName == null || baseName.isBlank()) {
            baseName = "converted-image";
        }

        String zipName = baseName + "-converted.zip";
        ByteArrayOutputStream zipBuffer = new ByteArrayOutputStream();
        try (ZipOutputStream zipOutputStream = new ZipOutputStream(zipBuffer)) {
            zipOutputStream.putNextEntry(new ZipEntry(baseName + ".docx"));
            zipOutputStream.write(result.wordBytes());
            zipOutputStream.closeEntry();

            zipOutputStream.putNextEntry(new ZipEntry(baseName + ".pdf"));
            zipOutputStream.write(result.pdfBytes());
            zipOutputStream.closeEntry();
        }

        conversionHistoryRepository.save(
                result.originalFilename(),
                zipName,
                file.getContentType() == null ? "unknown" : file.getContentType(),
                file.getSize()
        );

        ByteArrayResource resource = new ByteArrayResource(zipBuffer.toByteArray());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + zipName + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(resource.contentLength())
                .body(resource);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }
}
