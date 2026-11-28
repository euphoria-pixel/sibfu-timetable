package ru.kraj.sibfu.timetable;

import ru.kraj.sibfu.exception.TimetableException;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;

final class TimetableClient {
    private static final String BASE_URL = "https://edu.sfu-kras.ru/api";
    private static final int MAX_ATTEMPTS = 3;
    private final SSLSocketFactory sslSocketFactory;

    TimetableClient() {
        sslSocketFactory = createSSLContext().getSocketFactory();
    }

    private static SSLContext createSSLContext() {
        try (InputStream input = TimetableClient.class.getResourceAsStream("/sibfu.pem")) {
            if (input == null) {
                throw new TimetableException("Certificate not found");
            }
            Certificate certificate = CertificateFactory.getInstance("X.509")
                    .generateCertificate(input);
            KeyStore keyStore = KeyStore.getInstance(KeyStore.getDefaultType());
            keyStore.load(null, null);
            keyStore.setCertificateEntry("sibfu", certificate);
            TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(
                    TrustManagerFactory.getDefaultAlgorithm());
            trustManagerFactory.init(keyStore);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, trustManagerFactory.getTrustManagers(), null);
            return context;
        } catch (GeneralSecurityException | IOException e) {
            throw new TimetableException("Failed to initialize SSL context", e);
        }
    }

    String get(URI uri) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) uri.toURL().openConnection();
                if (connection instanceof HttpsURLConnection) {
                    ((HttpsURLConnection) connection).setSSLSocketFactory(sslSocketFactory);
                }
                connection.setConnectTimeout(10_000);
                connection.setReadTimeout(20_000);
                connection.setRequestProperty("Accept", "application/json");
                int status = connection.getResponseCode();
                if (status == 200) {
                    try (InputStream input = connection.getInputStream()) {
                        return readUtf8(input);
                    }
                }
                if (attempt == MAX_ATTEMPTS || !retryableStatus(status)) {
                    throw new TimetableException("HTTP error: " + status);
                }
            } catch (SocketTimeoutException e) {
                if (attempt == MAX_ATTEMPTS) {
                    throw new TimetableException("Request timed out after " + MAX_ATTEMPTS + " attempts", e);
                }
            } catch (IOException e) {
                if (attempt == MAX_ATTEMPTS) {
                    throw new TimetableException("Request failed after " + MAX_ATTEMPTS + " attempts", e);
                }
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
            try {
                Thread.sleep(300L * attempt);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new TimetableException("Request interrupted", e);
            }
        }
        throw new IllegalStateException("No request attempts made");
    }

    private static String readUtf8(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }

    private static boolean retryableStatus(int status) {
        return status == 429 || status >= 500 && status <= 599;
    }

    String fetchGroups() {
        return get(URI.create(BASE_URL + "/timetable/get_insts"));
    }

    String fetchTimetable(String group) {
        String encodedGroup = URLEncoder.encode(group, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("%2F", "/");
        return get(URI.create(BASE_URL + "/timetable/get&target=" + encodedGroup));
    }
}
