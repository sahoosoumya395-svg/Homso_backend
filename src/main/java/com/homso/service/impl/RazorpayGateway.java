package com.homso.service.impl;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.nio.charset.StandardCharsets;

import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class RazorpayGateway {

    @Value("${homso.razorpay.key-id:}")
    private String keyId;

    @Value("${homso.razorpay.key-secret:}")
    private String secret;

    private final ObjectMapper mapper;

    private final HttpClient client =
            HttpClient.newHttpClient();

    public RazorpayGateway(ObjectMapper mapper) {

        this.mapper = mapper;
    }

    // ==========================================
    // 1. PUBLIC KEY
    // ==========================================

    public String publicKey() {

        requireKeys();

        return keyId;
    }

    // ==========================================
    // 2. VALIDATE CONFIGURATION
    // ==========================================

    private void requireKeys() {

        if (keyId.isBlank() || secret.isBlank()) {

            throw new IllegalStateException(
                    "Configure Razorpay key ID and secret"
            );
        }
    }

    // ==========================================
    // 3. SEND REQUEST TO RAZORPAY
    // ==========================================

    private Map<String, Object> request(
            String method,
            String path,
            Object body) {

        try {

            requireKeys();

            String credentials = keyId + ":" + secret;

            String basic = Base64.getEncoder()
                    .encodeToString(
                            credentials.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

            HttpRequest.Builder builder =
                    HttpRequest.newBuilder(
                            URI.create(
                                    "https://api.razorpay.com/v1/"
                                            + path
                            )
                    )
                    .header(
                            "Authorization",
                            "Basic " + basic
                    )
                    .header(
                            "Content-Type",
                            "application/json"
                    );

            HttpRequest httpRequest;

            if ("POST".equals(method)) {

                httpRequest = builder.POST(
                        HttpRequest.BodyPublishers.ofString(
                                mapper.writeValueAsString(body)
                        )
                ).build();

            } else {

                httpRequest = builder.GET().build();
            }

            HttpResponse<String> response =
                    client.send(
                            httpRequest,
                            HttpResponse.BodyHandlers.ofString()
                    );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Gateway rejected request. HTTP "
                                + response.statusCode()
                );
            }

            return mapper.readValue(
                    response.body(),
                    new TypeReference<Map<String, Object>>() {}
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Gateway request interrupted",
                    exception
            );

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Gateway communication failed: "
                            + exception.getMessage(),
                    exception
            );
        }
    }

    // ==========================================
    // 4. CREATE PAYMENT ORDER
    // ==========================================

    public String createOrder(
            long amountPaise,
            String receipt) {

        Map<String, Object> result = request(
                "POST",
                "orders",
                Map.of(
                        "amount", amountPaise,
                        "currency", "INR",
                        "receipt", receipt
                )
        );

        return (String) result.get("id");
    }

    // ==========================================
    // 5. VERIFY PAYMENT SIGNATURE
    // ==========================================

    public boolean verifySignature(
            String orderId,
            String paymentId,
            String signature) {

        try {

            requireKeys();

            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(
                    new SecretKeySpec(
                            secret.getBytes(
                                    StandardCharsets.UTF_8
                            ),
                            "HmacSHA256"
                    )
            );

            byte[] expected = mac.doFinal(
                    (orderId + "|" + paymentId)
                            .getBytes(StandardCharsets.UTF_8)
            );

            byte[] supplied =
                    HexFormat.of().parseHex(signature);

            return java.security.MessageDigest.isEqual(
                    expected,
                    supplied
            );

        } catch (Exception exception) {

            return false;
        }
    }

    // ==========================================
    // 6. VERIFY PAYMENT CAPTURE
    // ==========================================

    public boolean isCaptured(
            String paymentId,
            String orderId,
            long amountPaise) {

        String encodedPaymentId = URLEncoder.encode(
                paymentId,
                StandardCharsets.UTF_8
        );

        Map<String, Object> result = request(
                "GET",
                "payments/" + encodedPaymentId,
                null
        );

        return "captured".equals(result.get("status"))

                && orderId.equals(result.get("order_id"))

                && ((Number) result.get("amount"))
                        .longValue() == amountPaise

                && "INR".equals(result.get("currency"));
    }
}