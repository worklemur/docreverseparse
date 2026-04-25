package ru.docflow.service;

import org.apache.pdfbox.io.IOUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.SignatureInterface;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.CMSTypedData;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.docflow.exception.ProcessingException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Security;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;

@Service
public class SignService {

    private static final Logger log = LoggerFactory.getLogger(SignService.class);
    private static final String PROVIDER = "BC";

    private final KeyPair keyPair;
    private final X509Certificate certificate;

    public SignService() {
        try {
            if (Security.getProvider(PROVIDER) == null) {
                Security.addProvider(new BouncyCastleProvider());
            }
            // Для демо не требуем внешний keystore: ключ и сертификат живут только в памяти процесса.
            this.keyPair = generateKeyPair();
            this.certificate = generateCertificate(keyPair);
            log.info("Самоподписанный сертификат DocFlow создан в памяти");
        } catch (Exception exception) {
            throw new ProcessingException("Не удалось создать самоподписанный сертификат", exception);
        }
    }

    public byte[] signPdf(byte[] pdfBytes, byte[] signatureImage, char[] password) {
        if (signatureImage == null || signatureImage.length == 0) {
            throw new ProcessingException("Изображение подписи пустое");
        }

        try {
            byte[] stampedPdf = stampVisibleSignature(pdfBytes, signatureImage);
            return addDigitalSignature(stampedPdf);
        } catch (Exception exception) {
            throw new ProcessingException("Не удалось подписать PDF", exception);
        } finally {
            if (password != null) {
                java.util.Arrays.fill(password, '\0');
            }
        }
    }

    private byte[] stampVisibleSignature(byte[] pdfBytes, byte[] signatureImage) throws IOException {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(pdfBytes));
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            int lastPageIndex = document.getNumberOfPages() - 1;
            if (lastPageIndex < 0) {
                throw new IOException("PDF не содержит страниц");
            }

            PDPage page = document.getPage(lastPageIndex);
            PDRectangle mediaBox = page.getMediaBox();
            PDImageXObject image = PDImageXObject.createFromByteArray(document, signatureImage, "signature");

            float width = 170;
            float height = width * image.getHeight() / Math.max(1f, image.getWidth());
            float x = mediaBox.getLowerLeftX() + 40;
            float y = mediaBox.getLowerLeftY() + 40;

            // Видимый штамп наносится отдельно, затем PDF подписывается инкрементально.
            try (PDPageContentStream contentStream = new PDPageContentStream(
                    document,
                    page,
                    PDPageContentStream.AppendMode.APPEND,
                    true,
                    true
            )) {
                contentStream.drawImage(image, x, y, width, height);
            }

            document.save(output);
            return output.toByteArray();
        }
    }

    private byte[] addDigitalSignature(byte[] pdfBytes) throws IOException {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(pdfBytes));
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDSignature signature = new PDSignature();
            signature.setFilter(PDSignature.FILTER_ADOBE_PPKLITE);
            signature.setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED);
            signature.setName("DocFlow Demo Certificate");
            signature.setLocation("DocFlow");
            signature.setReason("Подписание документа в демо-системе DocFlow");
            signature.setSignDate(Calendar.getInstance());

            // saveIncremental сохраняет уже нанесенный штамп и добавляет цифровую подпись
            // отдельным инкрементальным обновлением, как это ожидают PDF-просмотрщики.
            document.addSignature(signature, new CmsSignature(keyPair.getPrivate(), certificate));
            document.saveIncremental(output);
            return output.toByteArray();
        }
    }

    private KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    private X509Certificate generateCertificate(KeyPair generatedKeyPair) throws Exception {
        Instant now = Instant.now();
        Date notBefore = Date.from(now.minus(1, ChronoUnit.DAYS));
        Date notAfter = Date.from(now.plus(3650, ChronoUnit.DAYS));
        X500Name subject = new X500Name("CN=DocFlow Demo,O=DocFlow,L=Demo,C=RU");

        JcaX509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                subject,
                BigInteger.valueOf(System.currentTimeMillis()),
                notBefore,
                notAfter,
                subject,
                generatedKeyPair.getPublic()
        );

        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider(PROVIDER)
                .build(generatedKeyPair.getPrivate());
        X509CertificateHolder holder = builder.build(signer);
        return new JcaX509CertificateConverter()
                .setProvider(PROVIDER)
                .getCertificate(holder);
    }

    private static class CmsSignature implements SignatureInterface {

        private final PrivateKey privateKey;
        private final X509Certificate certificate;

        CmsSignature(PrivateKey privateKey, X509Certificate certificate) {
            this.privateKey = privateKey;
            this.certificate = certificate;
        }

        @Override
        public byte[] sign(InputStream content) throws IOException {
            try {
                byte[] signedContent = IOUtils.toByteArray(content);
                CMSTypedData cmsData = new CMSProcessableByteArray(signedContent);
                CMSSignedDataGenerator generator = new CMSSignedDataGenerator();
                ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                        .setProvider(PROVIDER)
                        .build(privateKey);

                generator.addSignerInfoGenerator(new JcaSignerInfoGeneratorBuilder(
                        new JcaDigestCalculatorProviderBuilder()
                                .setProvider(PROVIDER)
                                .build()
                ).build(signer, certificate));
                generator.addCertificates(new JcaCertStore(Collections.singletonList(certificate)));

                CMSSignedData signedData = generator.generate(cmsData, false);
                return signedData.getEncoded();
            } catch (Exception exception) {
                throw new IOException("Ошибка CMS-подписи PDF", exception);
            }
        }
    }
}
