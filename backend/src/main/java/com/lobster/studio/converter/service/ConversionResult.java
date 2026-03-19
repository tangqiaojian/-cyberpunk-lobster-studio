package com.lobster.studio.converter.service;

public record ConversionResult(byte[] wordBytes, byte[] pdfBytes, String originalFilename) {
}
