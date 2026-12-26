package com.example.tabletapp.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.tabletapp.MainActivity;
import com.example.tabletapp.R;
import com.example.tabletapp.concurrency.AppExecutors;
import com.example.tabletapp.database.BookingModel;
import com.example.tabletapp.database.DataBaseHelper;
import com.example.tabletapp.session.SessionManager;
import com.example.tabletapp.ui.employee.cancellationFragment;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class myBookingsFragment extends Fragment {

    private LinearLayout layoutBookingList;
    private TextView tvEmpty;
    private Button btnToggle;

    // Bookings split into the two lists the toggle switches between
    private final List<BookingModel> upcoming = new ArrayList<>();
    private final List<BookingModel> past = new ArrayList<>();
    private boolean showingPast = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_my_bookings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        layoutBookingList = view.findViewById(R.id.layoutBookingList);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        btnToggle = view.findViewById(R.id.btnToggleBookings);

        btnToggle.setOnClickListener(v -> {
            showingPast = !showingPast;
            showList();
        });
    }

    // Runs every time the screen appears, so a new request or cancellation shows straight away.
    @Override
    public void onResume() {
        super.onResume();
        loadBookings();
    }

    // Reads the signed-in user's bookings on a worker thread, then shows them on the UI thread.
    // Reads the bookings on a worker thread, then shows them on the UI thread.
// Managers see everyone's bookings. Employees see only their own.
    private void loadBookings() {
        SessionManager session = new SessionManager(requireContext());
        String username = session.getUsername();
        manager = session.isManager();

        if (username == null) {
            showMessage("Sign in again to see your bookings.");
            return;
        }

        showMessage("Loading bookings...");

        Context appContext = requireContext().getApplicationContext();

        AppExecutors.getInstance().runOnWorker(() -> {
            List<BookingModel> all = readBookings(appContext, username, manager);

            AppExecutors.getInstance().runOnMain(() -> {
                if (!isAdded()) return;

                if (all == null) {
                    showMessage("Could not load bookings. Try again.");
                    return;
                }

                splitBookings(all);
                showList();
            });
        });
    }

    // Runs on a worker thread. Returns null if the database fails.
    private List<BookingModel> readBookings(Context appContext, String username, boolean isManager) {
        try {
            DataBaseHelper db = new DataBaseHelper(appContext);
            return isManager ? db.getAllBookings() : db.getBookingsForUser(username);
        } catch (Exception e) {
            Log.e("MyBookings", "Loading bookings failed", e);
            return null;
        }
    }

    // Puts each booking in UPCOMING or PAST.
    // Rejected and cancelled bookings always go to PAST, so they stay in the history.
    private void splitBookings(List<BookingModel> all) {
        upcoming.clear();
        past.clear();

        Date now = new Date();

        for (BookingModel booking : all) {
            String status = booking.getStatus();

            if (status.equals("REJECTED") || status.equals("CANCELLED") || hasEnded(booking, now)) {
                past.add(booking);
            } else {
                upcoming.add(booking);
            }
        }
    }

    // True if the booking's end time has already passed.
    private boolean hasEnded(BookingModel booking, Date now) {
        try {
            Date end = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.UK)
                    .parse(booking.getDate() + " " + booking.getEndTime());
            return end != null && end.before(now);
        } catch (ParseException e) {
            // A date that can't be read is treated as past, so it never blocks the upcoming list.
            return true;
        }
    }

    // Shows the list for the current tab, or a message if it is empty.
    private void showList() {
        btnToggle.setText(showingPast ? "PAST  (tap for upcoming)" : "UPCOMING  (tap for past)");

        List<BookingModel> shown = showingPast ? past : upcoming;
        layoutBookingList.removeAllViews();

        if (shown.isEmpty()) {
            showMessage(showingPast
                    ? "No past bookings."
                    : "No upcoming bookings. Find a room to make a request.");
            return;
        }

        tvEmpty.setVisibility(View.GONE);

        for (BookingModel booking : shown) {
            layoutBookingList.addView(buildBookingCard(booking));
        }
    }

    private void showMessage(String text) {
        tvEmpty.setText(text);
        tvEmpty.setVisibility(View.VISIBLE);
    }


// Builds one card with the room, the slot and the status.
// Managers see who made the booking, and employees get the cancel button on active bookings.
    private View buildBookingCard(BookingModel booking) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(backgroundFor(booking.getStatus()));
        card.setPadding(dp(12), dp(12), dp(12), dp(12));

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(8);
        card.setLayoutParams(cardParams);

        card.addView(makeText(booking.getRoomName()));

        if (manager) {
            card.addView(makeText("Employee: " + booking.getUsername()));
        }

        card.addView(makeText(booking.getDate() + "  •  "
                + booking.getStartTime() + " – " + booking.getEndTime()));
        card.addView(makeText(statusLabel(booking.getStatus())));

        // Managers decide cancellations on the Requests screen, so they get no button here.
        boolean canRequestCancellation = !manager && !showingPast && isActive(booking.getStatus());

        if (canRequestCancellation) {
            Button action = new Button(requireContext());
            action.setText("VIEW DETAILS / REQUEST CANCELLATION");
            action.setTextColor(0xFFFFFFFF);
            action.setBackgroundTintList(ColorStateList.valueOf(0xFF4D8CCB));

            LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
            buttonParams.topMargin = dp(10);
            action.setLayoutParams(buttonParams);

            action.setOnClickListener(v -> openBookingDetails(booking));
            card.addView(action);
        }

        return card;
    }

    // Opens the cancellation screen with the booking's details.
    private void openBookingDetails(BookingModel booking) {
        Bundle args = new Bundle();
        args.putInt("bookingId", booking.getId());
        args.putString("roomName", booking.getRoomName());
        args.putString("date", booking.getDate());
        args.putString("startTime", booking.getStartTime());
        args.putString("endTime", booking.getEndTime());
        args.putString("status", booking.getStatus());

        cancellationFragment fragment = new cancellationFragment();
        fragment.setArguments(args);

        ((MainActivity) requireActivity()).openDetail(fragment, R.id.nav_bookings);
    }

    private boolean isActive(String status) {
        return status.equals("PENDING") || status.equals("APPROVED");
    }

    private String statusLabel(String status) {
        switch (status) {
            case "PENDING":          return "Status: PENDING APPROVAL";
            case "APPROVED":         return "Status: APPROVED";
            case "CANCEL_REQUESTED": return "Status: CANCELLATION PENDING";
            case "REJECTED":         return "Status: REJECTED";
            case "CANCELLED":        return "Status: CANCELLED";
            default:                 return "Status: " + status;
        }
    }

    // Pending and cancellation-pending are yellow, approved is green, and everything else is grey.
    private int backgroundFor(String status) {
        switch (status) {
            case "PENDING":
            case "CANCEL_REQUESTED": return 0xFFFFF0CE;
            case "APPROVED":         return 0xFFDDF2E2;
            default:                 return 0xFFF1F4F7;
        }
    }

    private TextView makeText(String value) {
        TextView tv = new TextView(requireContext());
        tv.setText(value);
        tv.setTextColor(0xFF263746);
        tv.setTextSize(13);
        return tv;
    }

    // Converts dp to pixels so the layout looks the same on every screen size.
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // True when the signed-in user is a manager. Managers see every booking, with no cancel button.
    private boolean manager = false;
}