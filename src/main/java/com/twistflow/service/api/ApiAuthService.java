package com.twistflow.service.api;

import com.twistflow.model.AuthUser;
import com.twistflow.service.AuthService;
import java.util.Map;

public class ApiAuthService implements AuthService {

    @Override
    public AuthUser login(String username, String password) {
        String json = ApiClient.post("/api/auth/login", Map.of(
                "username", username,
                "password", password
        ));
        return ApiClient.gson().fromJson(json, AuthUser.class);
    }
}