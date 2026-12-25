package com.example.tabletapp.ui.employee;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.tabletapp.R;
import com.example.tabletapp.concurrency.AppExecutors;
import com.example.tabletapp.database.DataBaseHelper;
import com.example.tabletapp.session.SessionManager;

public class cancellationFragment extends Fragment {

    // Booking details passed from My Bookings
    private int bookingId;
    private String roomName = "";
    private String date = "";
    private String startTime = "";
    private String endTime = "";
    private String status = "";

    private TextView tvStatus;
    private TextView tvPendingNote;
    private TextView tvReasonLabel;
    private EditText etReason;
    private Button btnSubmitCancel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_cancellation_request, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvRoomName = view.findViewById(R.id.tvRoomName);
        TextView tvSlot = view.findViewById(R.id.tvSlot);
        tvStatus = view.findViewById(R.id.tvStatus);
        tvPendingNote = view.findViewById(R.id.tvPendingNote);
        tvReasonLabel = view.findViewById(R.id.tvReasonLabel);
        etReason = view.findViewById(R.id.etReason);
        btnSubmitCancel = view.findViewById(R.id.btnSubmitCancel);

        Bundle args = getArguments();
        if (args != null) {
            bookingId = args.getInt("bookingId", 0);
            roomName = args.getString("roomName", "");
            date = args.getString("date", "");
            startTime = args.getString("startTime", "");
            endTime = args.getString("endTime", "");
            status = args.getString("status", "");
        }

        tvRoomName.setText(roomName);
        tvSlot.setText(date + "  •  " + startTime + " – " + endTime);

        btnSubmitCancel.setOnClickListener(v -> submitCancellation());

        showStateFor(status);
    }

    // Shows the status line and chooses which controls appear for this booking.
    private void showStateFor(String bookingStatus) {
        tvStatus.setText("Current status: " + statusText(bookingStatus));

        if (bookingStatus.equals("PENDING") || bookingStatus.equals("APPROVED")) {
            // Active booking: the employee can ask for it to be cancelled.
            tvReasonLabel.setVisibility(View.VISIBLE);
            etReason.setVisibility(View.VISIBLE);
            btnSubmitCancel.setVisibility(View.VISIBLE);
            btnSubmitCancel.setEnabled(true);
            tvPendingNote.setVisibility(View.GONE);
        } else if (bookingStatus.equals("CANCEL_REQUESTED")) {
            // Already waiting for a manager, so a second request is not allowed.
            hideRequestControls();
            tvPendingNote.setText("CANCELLATION PENDING");
            tvPendingNote.setVisibility(View.VISIBLE);
        } else {
            // Rejected or cancelled bookings can't be cancelled again.
            hideRequestControls();
            tvPendingNote.setText("This booking can no longer be cancelled.");
            tvPendingNote.setVisibility(View.VISIBLE);
        }
    }

    private void hideRequestControls() {
        tvReasonLabel.setVisibility(View.GONE);
        etReason.setVisibility(View.GONE);
        btnSubmitCancel.setVisibility(View.GONE);
    }

    // Sends the cancellation request on a worker thread, then updates this screen.
    private void submitCancellation() {
        String username = new SessionManager(requireContext()).getUsername();
        if (username == null) {
            showToast("Sign in again to cancel a booking.");
            return;
        }

        String reason = etReason.getText().toString().trim();

        // Stop a double tap sending two requests.
        btnSubmitCancel.setEnabled(false);

        Context appContext = requireContext().getApplicationContext();

        AppExecutors.getInstance().runOnWorker(() -> {
            Boolean changed = sendCancellation(appContext, username, reason);

            AppExecutors.getInstance().runOnMain(() -> {
                if (!isAdded()) return;

                if (changed == null) {
                    btnSubmitCancel.setEnabled(true);
                    showToast("Could not send the request. Try again.");
                } else if (changed) {
                    status = "CANCEL_REQUESTED";
                    showStateFor(status);
                    showToast("Cancellation request sent.");
                } else {
                    // Nothing changed, so the booking was cancelled or decided while this screen was open.
                    showToast("This booking can no longer be cancelled.");
                }
            });
        });
    }

    // Runs on a worker thread. Returns null if the database fails.
    private Boolean sendCancellation(Context appContext, String username, String reason) {
        try {
            return new DataBaseHelper(appContext).requestCancellation(bookingId, username, reason);
        } catch (Exception e) {
            return null;
        }
    }

    // Converts the stored status into the wording the employee sees.
    private String statusText(String bookingStatus) {
        switch (bookingStatus) {
            case "PENDING":          return "PENDING APPROVAL";
            case "APPROVED":         return "APPROVED";
            case "CANCEL_REQUESTED": return "CANCELLATION PENDING";
            case "REJECTED":         return "REJECTED";
            case "CANCELLED":        return "CANCELLED";
            default:                 return bookingStatus;
        }
    }

    private void showToast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }
}