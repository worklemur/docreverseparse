package ru.docflow.service;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;

@Component
public class Tess4jTesseractClient implements TesseractClient {

    private static final Logger log = LoggerFactory.getLogger(Tess4jTesseractClient.class);

    private final ITesseract tesseract;

    public Tess4jTesseractClient() {
        Tesseract configuredTesseract = new Tesseract();
        configuredTesseract.setLanguage("rus+eng");

        String tessDataPrefix = System.getenv("TESSDATA_PREFIX");
        if (tessDataPrefix != null && !tessDataPrefix.isBlank()) {
            configuredTesseract.setDatapath(tessDataPrefix);
            log.info("Tesseract datapath установлен из TESSDATA_PREFIX: {}", tessDataPrefix);
        } else {
            log.warn("TESSDATA_PREFIX не задан. tess4j попробует найти tessdata стандартным способом");
        }

        this.tesseract = configuredTesseract;
    }

    @Override
    public String doOcr(BufferedImage image) throws Exception {
        return tesseract.doOCR(image);
    }
}
