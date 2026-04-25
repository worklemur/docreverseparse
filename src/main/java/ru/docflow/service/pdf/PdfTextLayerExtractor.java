package ru.docflow.service.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class PdfTextLayerExtractor {

    public List<PdfTextBlock> extract(PDDocument document) throws IOException {
        PositionStripper stripper = new PositionStripper();
        stripper.setSortByPosition(true);
        stripper.getText(document);
        return stripper.getTextBlocks();
    }

    private static class PositionStripper extends PDFTextStripper {

        private final List<PdfTextBlock> textBlocks = new ArrayList<>();

        PositionStripper() throws IOException {
            super();
        }

        @Override
        protected void writeString(String text, List<TextPosition> positions) {
            if (text == null || text.isBlank() || positions == null || positions.isEmpty()) {
                return;
            }

            TextPosition first = positions.get(0);
            PdfTextBlock block = new PdfTextBlock();
            // PDFBox отдает координаты в системе страницы; мы сохраняем их как есть,
            // чтобы HTML и обратная сборка PDF работали в одних единицах измерения.
            block.setPageIndex(getCurrentPageNo() - 1);
            block.setText(text);
            block.setX(first.getXDirAdj());
            block.setY(first.getYDirAdj());
            block.setFontSize(first.getFontSizeInPt());
            block.setHeight(first.getHeightDir());
            block.setWidth((float) positions.stream().mapToDouble(TextPosition::getWidthDirAdj).sum());
            textBlocks.add(block);
        }

        List<PdfTextBlock> getTextBlocks() {
            return textBlocks;
        }
    }
}
