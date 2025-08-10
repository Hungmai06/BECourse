package com.example.khoahocdrive.service;


import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.GenericUrl;
import com.google.api.client.http.HttpContent;
import com.google.api.client.http.HttpRequest;
import com.google.api.client.http.HttpRequestFactory;
import com.google.api.client.http.HttpResponse;
import com.google.api.client.http.json.JsonHttpContent;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class GoogleDriveService {

    private static final String SERVICE_ACCOUNT_JSON_PATH = "src/main/resources/myapp-466505-a57795bb334c.json";
    private static final String DRIVE_SCOPE = "https://www.googleapis.com/auth/drive";

    public void grantPermissionViaHttp(String fileUrl, String userEmail) {
        try {
            String fileId = extractFileIdFromUrl(fileUrl);

            GoogleCredentials credentials = GoogleCredentials
                    .fromStream(new FileInputStream(SERVICE_ACCOUNT_JSON_PATH))
                    .createScoped(Collections.singleton(DRIVE_SCOPE));

            credentials.refreshIfExpired();

            HttpRequestFactory requestFactory = GoogleNetHttpTransport.newTrustedTransport()
                    .createRequestFactory(new HttpCredentialsAdapter(credentials));

            // Tạo body của request
            Map<String, String> permission = new HashMap<>();
            permission.put("type", "user");
            permission.put("role", "reader");
            permission.put("emailAddress", userEmail);

            GenericUrl url = new GenericUrl("https://www.googleapis.com/drive/v3/files/" + fileId + "/permissions");

            JsonFactory jsonFactory = GsonFactory.getDefaultInstance();
            HttpContent content = new JsonHttpContent(jsonFactory, permission);

            HttpRequest request = requestFactory.buildPostRequest(url, content);
            request.getHeaders().setContentType("application/json");

            HttpResponse response = request.execute();

            if (response.getStatusCode() == 200 || response.getStatusCode() == 201) {
                System.out.println("Đã cấp quyền xem thành công cho " + userEmail);
            } else {
                System.out.println("Lỗi khi cấp quyền: " + response.getStatusCode());
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Tách fileId từ URL
    private String extractFileIdFromUrl(String url) {
        if (url == null) return null;
        String regex = "(?<=/d/|id=)([a-zA-Z0-9_-]{10,})";
        var matcher = java.util.regex.Pattern.compile(regex).matcher(url);
        if (matcher.find()) {
            return matcher.group(1);
        }
        throw new IllegalArgumentException("Không thể tách fileId từ URL: " + url);
    }
}