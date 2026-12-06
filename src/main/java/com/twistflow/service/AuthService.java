package com.twistflow.service;

import com.twistflow.model.AuthUser;

/** Kontrak layanan autentikasi pengguna TwistFlow. */
public interface AuthService {

    AuthUser login(String username, String password);
}