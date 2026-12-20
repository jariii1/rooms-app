// Stores who is signed in, never the password.
package com.example.tabletapp.session;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    // The name of the settings file stored on the phone.
    private static final String PREF_NAME = "app_session";
    // Keys for each value we store.
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_USERTYPE = "usertype";

    private final SharedPreferences pref;

    public SessionManager(Context context) {
        // context so the helper doesn't keep an Activity in memory.
        pref = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // True if someone has signed in and not logged out.
    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public void setLoggedIn(boolean isLoggedIn) {
        pref.edit().putBoolean(KEY_IS_LOGGED_IN, isLoggedIn).apply();
    }

    // Saves who signed in. Called after the API confirms the password.
    public void saveUser(String username, String usertype) {
        pref.edit()
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .putString(KEY_USERNAME, username)
                .putString(KEY_USERTYPE, usertype)
                .apply();
    }

    // The username of the signed-in user, or null if nobody is signed in.
    public String getUsername() {
        return pref.getString(KEY_USERNAME, null);
    }

    // The role from the API, such as "employee" or "manager".
    public String getUsertype() {
        return pref.getString(KEY_USERTYPE, null);
    }

    // True if the signed-in user is a manager. The API uses lowercase, so ignore case.
    public boolean isManager() {
        return "manager".equalsIgnoreCase(getUsertype());
    }

    // Deletes everything, so the next launch shows sign-in.
    public void clear() {
        pref.edit().clear().apply();
    }
}