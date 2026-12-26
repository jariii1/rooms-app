package com.example.tabletapp;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.tabletapp.session.SessionManager;
import com.example.tabletapp.ui.auth.SignInFragment;
import com.example.tabletapp.ui.common.myBookingsFragment;
import com.example.tabletapp.ui.employee.employeeHomeFragment;
import com.example.tabletapp.ui.employee.findAvailabilityFragment;
import com.example.tabletapp.ui.manager.ManRequestInboxFragment;
import com.example.tabletapp.ui.manager.managerDashboardFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private SessionManager session;
    private BottomNavigationView bottomNav;

    // True while the code is changing the highlighted tab itself,
    // so the listener doesn't open the screen a second time.
    private boolean suppressTabListener = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        bottomNav = findViewById(R.id.bottomNav);

        bottomNav.setOnItemSelectedListener(item -> {
            // A button already opened this screen, so only the highlight is changing.
            if (suppressTabListener) return true;

            int id = item.getItemId();

            if (id == R.id.nav_home) {
                openScreen(new employeeHomeFragment(), false);
                return true;
            }

            if (id == R.id.nav_rooms) {
                openScreen(new findAvailabilityFragment(), false);
                return true;
            }

            if (id == R.id.nav_dashboard) {
                openScreen(new managerDashboardFragment(), false);
                return true;
            }

            if (id == R.id.nav_requests) {
                openScreen(new ManRequestInboxFragment(), false);
                return true;
            }

            if (id == R.id.nav_bookings) {
                openScreen(new myBookingsFragment(), false);
                return true;
            }

            if (id == R.id.nav_logout) {
                logout();
                return true;
            }

            return false;
        });

        session = new SessionManager(this);

        // Send the user to the home screen for their role, or to sign-in.
        if (savedInstanceState == null) {
            if (session.isLoggedIn()) {
                if (session.isManager()) {
                    showManagerHome();
                } else {
                    showEmployeeHome();
                }
            } else {
                showSignIn();
            }
        }
    }

    // Puts a fragment into the container.
    // Pass true to let the Back button return to the previous screen.
    public void openScreen(Fragment fragment, boolean addToBackStack) {
        FragmentTransaction transaction = getSupportFragmentManager()
                .beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, fragment);

        if (addToBackStack) {
            transaction.addToBackStack(null);
        }

        transaction.commit();
    }

    // Removes every screen from the back stack, so Back can't return to an earlier form.
    public void clearBackStack() {
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
    }

    public void showSignIn() {
        bottomNav.setVisibility(View.GONE);
        openScreen(new SignInFragment(), false);
    }

    public void showEmployeeHome() {
        loadMenu(R.menu.menu_bar);
        bottomNav.setVisibility(View.VISIBLE);
        highlightTab(R.id.nav_home);
        openScreen(new employeeHomeFragment(), false);
    }

    public void showManagerHome() {
        loadMenu(R.menu.menu_manager);
        bottomNav.setVisibility(View.VISIBLE);
        highlightTab(R.id.nav_dashboard);
        openScreen(new managerDashboardFragment(), false);
    }

    // Replaces the bottom bar's items with the ones for this role.
    private void loadMenu(int menuResId) {
        bottomNav.getMenu().clear();
        bottomNav.inflateMenu(menuResId);
    }

    // Opens a screen reached from a button and highlights the matching tab.
    public void openDetail(Fragment fragment, int tabId) {
        openScreen(fragment, true);
        highlightTab(tabId);
    }

    // Changes which tab is highlighted without opening its screen.
    public void highlightTab(int tabId) {
        suppressTabListener = true;
        bottomNav.setSelectedItemId(tabId);
        suppressTabListener = false;
    }

    // Clears the saved login and returns to the sign-in screen.
    public void logout() {
        session.clear();
        showSignIn();
    }
}