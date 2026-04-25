package ru.docflow.service;

import java.awt.image.BufferedImage;

public interface TesseractClient {

    String doOcr(BufferedImage image) throws Exception;
}
