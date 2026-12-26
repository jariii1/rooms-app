package com.example.tabletapp.ui.manager;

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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.tabletapp.R;
import com.example.tabletapp.concurrency.AppExecutors;
import com.example.tabletapp.database.BookingModel;
import com.example.tabletapp.database.DataBaseHelper;

import java.util.List;

public class ManRequestInboxFragment extends Fragment {

    // One decision the manager can make. It returns a DataBaseHelper.DECIDE_* code.
    private interface Decision {
        int run(DataBaseHelper db, int bookingId);
    }

    private LinearLayout layoutRequestList;
    private TextView tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.man_request_fragment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        layoutRequestList = view.findViewById(R.id.layoutRequestList);
        tvEmpty = view.findViewById(R.id.tvEmpty);
    }

    // Reloads the list every time the screen appears, so decisions show straight away.
    @Override
    public void onResume() {
        super.onResume();
        loadRequests();
    }

    private void loadRequests() {
        showMessage("Loading requests...");

        Context appContext = requireContext().getApplicationContext();

        AppExecutors.getInstance().runOnWorker(() -> {
            List<BookingModel> requests = readRequests(appContext);

            AppExecutors.getInstance().runOnMain(() -> {
                if (!isAdded()) return;

                if (requests == null) {
                    showMessage("Could not load requests. Try again.");
                    return;
                }
                showRequests(requests);
            });
        });
    }

    // Runs on a worker thread. Returns null if the database fails.
    private List<BookingModel> readRequests(Context appContext) {
        try {
            return new DataBaseHelper(appContext).getBookingsNeedingDecision();
        } catch (Exception e) {
            Log.e("ManagerRequests", "Loading requests failed", e);
            return null;
        }
    }

    private void showRequests(List<BookingModel> requests) {
        layoutRequestList.removeAllViews();

        if (requests.isEmpty()) {
            showMessage("No requests are waiting for a decision.");
            return;
        }

        tvEmpty.setVisibility(View.GONE);

        for (BookingModel booking : requests) {
            layoutRequestList.addView(buildRequestCard(booking));
        }
    }

    // A new booking gets Approve and Reject.
    // A cancellation gets Approve Cancel (frees the room) and Keep Booking (room stays blocked).
    private View buildRequestCard(BookingModel booking) {
        boolean cancellation = booking.getStatus().equals("CANCEL_REQUESTED");

        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(cancellation ? 0xFFFFF0CE : 0xFFF1F4F7);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(8);
        card.setLayoutParams(cardParams);

        card.addView(makeText(cancellation ? "CANCELLATION REQUEST" : "NEW BOOKING REQUEST"));
        card.addView(makeText(booking.getRoomName()));
        card.addView(makeText("Employee: " + booking.getUsername()));
        card.addView(makeText(booking.getDate() + "  •  "
                + booking.getStartTime() + " – " + booking.getEndTime()));

        LinearLayout buttons = new LinearLayout(requireContext());
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        if (cancellation) {
            buttons.addView(actionButton("APPROVE CANCEL", 0xFFB94B4B, booking,
                    "Cancellation approved.",
                    (db, id) -> db.approveCancellation(id)
                            ? DataBaseHelper.DECIDE_OK : DataBaseHelper.DECIDE_NOT_FOUND));
            buttons.addView(actionButton("KEEP BOOKING", 0xFF173650, booking,
                    "Booking kept active.",
                    (db, id) -> db.rejectCancellation(id)
                            ? DataBaseHelper.DECIDE_OK : DataBaseHelper.DECIDE_NOT_FOUND));
        } else {
            buttons.addView(actionButton("APPROVE", 0xFF173650, booking,
                    "Booking approved.",
                    (db, id) -> db.approveBooking(id)));
            buttons.addView(actionButton("REJECT", 0xFFB94B4B, booking,
                    "Booking rejected.",
                    (db, id) -> db.rejectBooking(id)
                            ? DataBaseHelper.DECIDE_OK : DataBaseHelper.DECIDE_NOT_FOUND));
        }

        card.addView(buttons);
        return card;
    }

    private Button actionButton(String text, int color, BookingModel booking,
                                String successMessage, Decision decision) {
        Button button = new Button(requireContext());
        button.setText(text);
        button.setTextColor(0xFFFFFFFF);
        button.setTextSize(12);
        button.setBackgroundTintList(ColorStateList.valueOf(color));

        // Weight 1 makes the two buttons share the row equally.
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(48), 1f);
        params.topMargin = dp(10);
        button.setLayoutParams(params);

        button.setOnClickListener(v -> decide(booking, successMessage, decision));
        return button;
    }

    // Makes the decision on a worker thread, then tells the manager what happened and reloads.
    private void decide(BookingModel booking, String successMessage, Decision decision) {
        Context appContext = requireContext().getApplicationContext();

        AppExecutors.getInstance().runOnWorker(() -> {
            Integer outcome;
            try {
                outcome = decision.run(new DataBaseHelper(appContext), booking.getId());
            } catch (Exception e) {
                Log.e("ManagerRequests", "Decision failed", e);
                outcome = null;
            }

            final Integer result = outcome;

            AppExecutors.getInstance().runOnMain(() -> {
                if (!isAdded()) return;

                if (result == null) {
                    showToast("Could not save the decision. Try again.");
                } else if (result == DataBaseHelper.DECIDE_OK) {
                    showToast(successMessage);
                } else if (result == DataBaseHelper.DECIDE_CLASH) {
                    showToast("This clashes with an approved booking. Reject it instead.");
                } else {
                    showToast("This request has already been decided.");
                }

                loadRequests();
            });
        });
    }

    private void showMessage(String text) {
        tvEmpty.setText(text);
        tvEmpty.setVisibility(View.VISIBLE);
    }

    private void showToast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    private TextView makeText(String value) {
        TextView tv = new TextView(requireContext());
        tv.setText(value);
        tv.setTextColor(0xFF263746);
        tv.setTextSize(13);
        return tv;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}