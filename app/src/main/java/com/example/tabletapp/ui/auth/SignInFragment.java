// Lives in ui.auth, so it belongs with the other sign-in code.
package com.example.tabletapp.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.tabletapp.MainActivity;
import com.example.tabletapp.R;
import com.example.tabletapp.concurrency.AppExecutors;
import com.example.tabletapp.network.ApiClient;
import com.example.tabletapp.session.SessionManager;

import org.json.JSONObject;

import java.net.URLEncoder;

import android.util.Log;

public class SignInFragment extends Fragment {

    // Inflates the layout. The screen content is defined in the XML file.
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_employee_sign_in, container, false);
    }

    // Runs after the layout exists. This is where we find the views and set up the button.
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // The activity gives us access to showEmployeeHome().
        MainActivity activity = (MainActivity) requireActivity();

        // Find the two text fields and the button by their IDs in the layout.
        EditText etUsername = view.findViewById(R.id.etEmail);
        EditText etPassword = view.findViewById(R.id.etPassword);
        Button btnSignIn = view.findViewById(R.id.btnSignIn);

        // Runs when SIGN IN is tapped.
        btnSignIn.setOnClickListener(v -> {

            // Read the text. Trim spaces from the username only, not the password.
            String username = etUsername.getText().toString().trim();
            String password = etPassword.getText().toString();

            // Stop here if a field is empty. No network call is made.
            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(),
                        "Enter your username and password", Toast.LENGTH_SHORT).show();
                return;
            }

            // Disable the button so a double tap can't send two requests.
            btnSignIn.setEnabled(false);

            // Everything in this block runs on a background thread, not the UI thread.
            AppExecutors.getInstance().runOnWorker(() -> {

                // These hold the outcome. We set them below, then use them on the UI thread.
                String message;
                String usertype = null;
                boolean allowed = false;

                try {
                    // Encode the username so spaces or symbols don't break the URL.
                    String encoded = URLEncoder.encode(username, "UTF-8");

                    // Ask the API for this user in our student database.
                    ApiClient.ApiResponse response =
                            ApiClient.get("/read_user/" + ApiClient.STUDENT_ID + "/" + encoded);

                    if (response.code == 200) {
                        // The reply has the form {"user": {...}}. Pull out the inner object.
                        JSONObject user = new JSONObject(response.body).getJSONObject("user");
                        String storedPassword = user.getString("password");
                        usertype = user.getString("usertype");

                        if (!storedPassword.equals(password)) {
                            // Same message for a wrong password and an unknown user, so
                            // the screen doesn't reveal which usernames exist.
                            message = "Username or password incorrect";
                        } else if (!"employee".equalsIgnoreCase(usertype)) {
                            // Only employees may use this app. Manager screens come later.
                            message = "This account cannot sign in to the employee app";
                        } else {
                            allowed = true;
                            message = "Signed in";
                        }
                    } else if (response.code == 404) {
                        message = "Username or password incorrect";
                    } else {
                        message = "Server error (" + response.code + ")";
                    }
                } catch (Exception e) {
                    // Write the real error to Logcat so we can see what went wrong.
                    // "SignIn" is the tag we will filter for.
                    Log.e("SignIn", "Sign-in failed: " + e.getClass().getSimpleName() + " - " + e.getMessage(), e);
                    message = "Could not reach the server";
                }

                // Copy the results into final variables so the UI-thread block can use them.
                final String finalMessage = message;
                final boolean finalAllowed = allowed;
                final String finalUsertype = usertype;

                // Send the result back to the UI thread, because only it can change the screen.
                AppExecutors.getInstance().runOnMain(() -> {

                    // If the user left this screen while the request ran, stop here.
                    if (!isAdded()) return;

                    btnSignIn.setEnabled(true);
                    Toast.makeText(requireContext(), finalMessage, Toast.LENGTH_SHORT).show();

                    if (finalAllowed) {
                        // Save the username and role. The password is never saved.
                        new SessionManager(requireContext()).saveUser(username, finalUsertype);
                        // Move to the home screen and show the bottom bar.
                        activity.showEmployeeHome();
                    }
                });
            });
        });
    }
}