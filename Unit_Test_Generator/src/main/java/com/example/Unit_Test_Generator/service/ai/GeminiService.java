package com.example.Unit_Test_Generator.service.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class GeminiService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiService.class);
    private final RestTemplate restTemplate;

    @Value("${gemini.api.key}")
    private String apiKey;

    // Bỏ ?key= khỏi URL, truyền khóa AQ. qua header x-goog-api-key theo chuẩn mới của Google
    private static final String API_URL_TEMPLATE = "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";

    // Khóa cố định duy nhất mô hình gemini-3.5-flash-lite để đảm bảo tính nhất quán thực nghiệm
    private static final String MODEL_NAME = "gemini-3.5-flash-lite";

    // Tự động kiên trì thử lại ngầm tối đa 6 lần nếu Google báo quá tải 503/429
    private static final int MAX_RETRIES = 6;
    private static final long[] BACKOFF_DELAYS_MS = {3000, 5000, 7000, 9000, 12000};

    public GeminiService() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(20));
        factory.setReadTimeout(Duration.ofSeconds(120));
        this.restTemplate = new RestTemplate(factory);
    }

    public String executeApiCall(String requestBody) throws Exception {
        // Làm sạch khoảng trắng hoặc dấu ngoặc kép vô tình dính từ biến môi trường Windows
        String cleanApiKey = apiKey != null ? apiKey.trim().replaceAll("^\"|\"$", "") : "";
        if (cleanApiKey.isEmpty()) {
            throw new RuntimeException("Biến môi trường GEMINI_API_KEY đang trống. Hãy kiểm tra lại biến môi trường Windows và khởi động lại IntelliJ IDEA.");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8));
        headers.setAcceptCharset(List.of(StandardCharsets.UTF_8));
        headers.set("x-goog-api-key", cleanApiKey);

        HttpEntity<String> request = new HttpEntity<>(requestBody, headers);
        String url = String.format(API_URL_TEMPLATE, MODEL_NAME);

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                logger.info("Đang gọi API Gemini (Lần {}/{}). Mô hình cố định: {} | Key prefix: {}...",
                        attempt, MAX_RETRIES, MODEL_NAME,
                        cleanApiKey.length() >= 8 ? cleanApiKey.substring(0, 8) : "***");

                String response = restTemplate.postForObject(url, request, String.class);
                logger.info("Gọi API Gemini thành công ở lần thử {}/{}.", attempt, MAX_RETRIES);
                return response;

            } catch (RestClientResponseException e) {
                int statusCode = e.getStatusCode().value();
                logger.warn("API Gemini trả về mã HTTP {} ở lần thử {}/{}. Nội dung: {}",
                        statusCode, attempt, MAX_RETRIES, e.getResponseBodyAsString());

                // Nếu lỗi xác thực 401 thì dừng ngay để báo người dùng kiểm tra khóa
                if (statusCode == 401) {
                    throw new RuntimeException("Lỗi xác thực 401 với khóa AQ. (Kiểm tra lại quyền Generative Language API hoặc tạo khóa mới không đổi tên): " + e.getMessage(), e);
                }

                // Nếu lỗi quá tải tạm thời từ phía Google (503, 429, 500, 502, 504), tự động chờ và thử lại ngầm
                boolean isGoogleOverloaded = (statusCode == 503 || statusCode == 429 || statusCode == 500 || statusCode == 502 || statusCode == 504);
                if (isGoogleOverloaded && attempt < MAX_RETRIES) {
                    long waitTime = getWaitTimeMs(attempt);
                    logger.warn("Server Google ({}) đang bận (Mã {}). Hệ thống tự động đợi {}ms rồi gọi lại ngầm (Lần kế: {}/{})...",
                            MODEL_NAME, statusCode, waitTime, attempt + 1, MAX_RETRIES);
                    sleepQuietly(waitTime);
                } else {
                    throw new RuntimeException("Lỗi kết nối tới Gemini API: " + e.getMessage(), e);
                }

            } catch (ResourceAccessException timeoutEx) {
                logger.warn("Kết nối tới Gemini quá thời gian chờ ở lần thử {}/{}: {}", attempt, MAX_RETRIES, timeoutEx.getMessage());
                if (attempt < MAX_RETRIES) {
                    long waitTime = getWaitTimeMs(attempt);
                    logger.warn("Đợi {}ms trước khi thử lại lần {}/{}...", waitTime, attempt + 1, MAX_RETRIES);
                    sleepQuietly(waitTime);
                } else {
                    throw new RuntimeException("Quá thời gian chờ phản hồi từ Gemini API sau " + MAX_RETRIES + " lần thử.", timeoutEx);
                }

            } catch (Exception ex) {
                logger.error("Lỗi không xác định khi gọi Gemini API lần {}/{}", attempt, MAX_RETRIES, ex);
                if (attempt < MAX_RETRIES) {
                    sleepQuietly(3000);
                } else {
                    throw new RuntimeException("Lỗi hệ thống khi kết nối tới Gemini: " + ex.getMessage(), ex);
                }
            }
        }

        throw new RuntimeException("Máy chủ Google (" + MODEL_NAME + ") hiện đang quá tải kéo dài sau " + MAX_RETRIES + " lần tự động thử lại.");
    }

    private long getWaitTimeMs(int attempt) {
        int index = Math.min(attempt - 1, BACKOFF_DELAYS_MS.length - 1);
        long jitter = ThreadLocalRandom.current().nextLong(100, 500);
        return BACKOFF_DELAYS_MS[index] + jitter;
    }

    private void sleepQuietly(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}