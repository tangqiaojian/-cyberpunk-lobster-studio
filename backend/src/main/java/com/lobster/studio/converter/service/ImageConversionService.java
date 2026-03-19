package com.lobster.studio.converter.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;

@Service
public class ImageConversionService {

    private static final Set<String> SUPPORTED_TYPES = Set.of(
            "image/png", "image/jpeg", "image/jpg", "image/webp"
    );
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public ConversionResult convert(MultipartFile file) throws IOException {
        validate(file);

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(file.getBytes()));
        if (image == null) {
            throw new IllegalArgumentException("无法识别图片内容，请上传 PNG、JPG 或 WEBP 图片。");
        }

        byte[] normalizedImageBytes = toPngBytes(image);
        String originalFilename = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();

        return new ConversionResult(
                createWord(normalizedImageBytes, image, originalFilename),
                createPdf(normalizedImageBytes, image, originalFilename),
                originalFilename
        );
    }

    private void validate(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空。");
        }

        String contentType = file.getContentType();
        if (contentType == null || !SUPPORTED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("当前仅支持 PNG、JPG、JPEG、WEBP 图片。");
        }
    }

    private byte[] createWord(byte[] imageBytes, BufferedImage image, String filename) throws IOException {
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            XWPFParagraph title = document.createParagraph();
            title.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = title.createRun();
            titleRun.setText("图片转 Word 预览稿");
            titleRun.setBold(true);
            titleRun.setFontSize(20);
            titleRun.setColor("0F172A");

            XWPFParagraph subtitle = document.createParagraph();
            subtitle.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun subtitleRun = subtitle.createRun();
            subtitleRun.setText("自动保留图片主体，并附带基础样式说明");
            subtitleRun.setItalic(true);
            subtitleRun.setColor("475569");

            XWPFParagraph meta = document.createParagraph();
            XWPFRun metaRun = meta.createRun();
            metaRun.setText("文件名：" + safeName(filename) + "\n");
            metaRun.setText("分辨率：" + image.getWidth() + " x " + image.getHeight() + " px\n");
            metaRun.setText("生成时间：" + LocalDateTime.now().format(DATE_TIME_FORMATTER));
            metaRun.setFontSize(11);
            metaRun.setColor("334155");

            int[] size = calculateRenderSize(image.getWidth(), image.getHeight(), 420, 560);
            XWPFParagraph imageParagraph = document.createParagraph();
            imageParagraph.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun imageRun = imageParagraph.createRun();
            imageRun.addPicture(
                    new ByteArrayInputStream(imageBytes),
                    XWPFDocument.PICTURE_TYPE_PNG,
                    safeName(filename) + ".png",
                    Units.toEMU(size[0]),
                    Units.toEMU(size[1])
            );

            XWPFParagraph note = document.createParagraph();
            note.setAlignment(ParagraphAlignment.LEFT);
            XWPFRun noteRun = note.createRun();
            noteRun.setText("样式说明：本版本提供封面标题、基础元信息和居中图片排版，便于后续继续扩展 OCR、段落识别、模板主题等能力。");
            noteRun.setFontSize(12);

            document.write(outputStream);
            return outputStream.toByteArray();
        } catch (Exception ex) {
            throw new IOException("生成 Word 失败", ex);
        }
    }

    private byte[] createPdf(byte[] imageBytes, BufferedImage image, String filename) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 48, 48, 48, 48);
            PdfWriter.getInstance(document, outputStream);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 20, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 11, Font.NORMAL);

            Paragraph title = new Paragraph("Image to PDF Preview", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(16);
            document.add(title);

            PdfPTable table = new PdfPTable(1);
            table.setWidthPercentage(100);
            PdfPCell cell = new PdfPCell();
            cell.setPadding(14f);
            cell.setBorderColor(new com.lowagie.text.Color(203, 213, 225));
            cell.addElement(new Phrase("文件名：" + safeName(filename), bodyFont));
            cell.addElement(new Phrase("分辨率：" + image.getWidth() + " x " + image.getHeight() + " px", bodyFont));
            cell.addElement(new Phrase("输出说明：当前版本保留图片原貌并提供基础版面样式。", bodyFont));
            table.addCell(cell);
            table.setSpacingAfter(18);
            document.add(table);

            Image pdfImage = Image.getInstance(imageBytes);
            pdfImage.scaleToFit(460, 620);
            pdfImage.setAlignment(Image.MIDDLE);
            document.add(pdfImage);

            Paragraph footer = new Paragraph("Generated by Cyberpunk Lobster Studio · Demo v1", bodyFont);
            footer.setSpacingBefore(14);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return outputStream.toByteArray();
        } catch (DocumentException ex) {
            throw new IOException("生成 PDF 失败", ex);
        }
    }

    private byte[] toPngBytes(BufferedImage image) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        boolean written = ImageIO.write(image, "png", outputStream);
        if (!written) {
            throw new IOException("图片标准化失败，无法输出为 PNG。");
        }
        return outputStream.toByteArray();
    }

    private int[] calculateRenderSize(int originalWidth, int originalHeight, int maxWidth, int maxHeight) {
        double ratio = Math.min((double) maxWidth / originalWidth, (double) maxHeight / originalHeight);
        ratio = Math.min(ratio, 1D);
        return new int[]{
                Math.max(1, (int) Math.round(originalWidth * ratio)),
                Math.max(1, (int) Math.round(originalHeight * ratio))
        };
    }

    private String safeName(String filename) {
        return filename == null || filename.isBlank() ? "uploaded-image" : filename;
    }
}
