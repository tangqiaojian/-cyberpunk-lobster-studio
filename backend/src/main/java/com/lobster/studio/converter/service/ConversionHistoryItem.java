package com.lobster.studio.converter.service;

public record ConversionHistoryItem(
        Long id,
        String originalFilename,
        String outputZipName,
        String imageType,
        Long imageSize,
        String createdAt
) {
}
