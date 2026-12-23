package com.kineticassist.app.auth;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.kineticassist.app.models.LoginResponse;

/**
 * Stores the JWT in EncryptedSharedPreferences (Android Keystore backed).
 * Passwords are never stored. If the device keystore is unavailable we fall back
 * to private SharedPreferences so the app still works; the token is still never logged.
 */
public class TokenManager {

    private static final String FILE = "kinetic_assist_secure";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_ROLE = "role";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_NAME = "full_name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_PHONE = "phone";

    private static TokenManager instance;
    private final SharedPreferences prefs;

    public TokenManager(Context context) {
        SharedPreferences preferences;
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            preferences = EncryptedSharedPreferences.create(
                    context,
                    FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (Exception e) {
            Log.e("TokenManager", "Encrypted storage unavailable; using private preferences", e);
            preferences = context.getSharedPreferences("kinetic_assist_private", Context.MODE_PRIVATE);
        }
        this.prefs = preferences;
    }

    public static synchronized TokenManager get(Context context) {
        if (instance == null) {
            instance = new TokenManager(context.getApplicationContext());
        }
        return instance;
    }

    public void saveSession(LoginResponse response) {
        prefs.edit()
                .putString(KEY_TOKEN, response.token)
                .putString(KEY_ROLE, response.role)
                .putLong(KEY_USER_ID, response.user == null ? 0 : response.user.id)
                .putString(KEY_NAME, response.user == null ? "" : response.user.fullName)
                .putString(KEY_EMAIL, response.user == null ? "" : response.user.email)
                .putString(KEY_PHONE, response.user == null ? "" : response.user.phone)
                .apply();
        if (response.user != null) {
            saveName(response.user.fullName);
        }
    }

    public void saveName(String name) {
        prefs.edit().putString(KEY_NAME, name).apply();
    }

    public void saveEmail(String email) {
        prefs.edit().putString(KEY_EMAIL, email).apply();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public String getRole() {
        return prefs.getString(KEY_ROLE, "");
    }

    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, 0);
    }

    public String getName() {
        return prefs.getString(KEY_NAME, "Driver");
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getPhone() {
        return prefs.getString(KEY_PHONE, "");
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.isEmpty();
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
