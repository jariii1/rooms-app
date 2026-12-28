package com.example.tabletapp.ui.manager;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.tabletapp.MainActivity;
import com.example.tabletapp.R;
import com.example.tabletapp.concurrency.AppExecutors;
import com.example.tabletapp.database.BookingModel;
import com.example.tabletapp.database.DataBaseHelper;
import com.example.tabletapp.ui.common.myBookingsFragment;
import com.example.tabletapp.ui.common.findAvailabilityFragment;

public class managerDashboardFragment extends Fragment {

    private TextView tvSummary;
    private TextView tvBookingRequests;
    private TextView tvCancelRequests;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.man_dashboard_fragment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvSummary = view.findViewById(R.id.tvSummary);
        tvBookingRequests = view.findViewById(R.id.tvBookingRequests);
        tvCancelRequests = view.findViewById(R.id.tvCancelRequests);

        Button btnRooms = view.findViewById(R.id.btnRooms);
        Button btnCreateBooking = view.findViewById(R.id.btnCreateBooking);
        Button btnAllBookings = view.findViewById(R.id.btnAllBookings);
        Button btnReviewRequests = view.findViewById(R.id.btnReviewRequests);

        MainActivity activity = (MainActivity) requireActivity();

        btnReviewRequests.setOnClickListener(v ->
                activity.openDetail(new ManRequestInboxFragment(), R.id.nav_requests));

        // The same My Bookings screen as the employee, which shows every booking to a manager.
        btnAllBookings.setOnClickListener(v ->
                activity.openDetail(new myBookingsFragment(), R.id.nav_bookings));

        btnRooms.setOnClickListener(v ->
                activity.openDetail(new findAvailabilityFragment(), R.id.nav_rooms));

        btnCreateBooking.setOnClickListener(v ->
                activity.openDetail(new findAvailabilityFragment(), R.id.nav_rooms));
    }

    // Reloads the counts every time the screen appears.
    @Override
    public void onResume() {
        super.onResume();
        loadCounts();
    }

    private void loadCounts() {
        Context appContext = requireContext().getApplicationContext();

        AppExecutors.getInstance().runOnWorker(() -> {
            int[] counts = readCounts(appContext);

            AppExecutors.getInstance().runOnMain(() -> {
                if (!isAdded()) return;

                if (counts == null) {
                    tvSummary.setText("Could not load the overview. Try again.");
                    return;
                }

                tvSummary.setText(counts[0] + " spaces");
                tvBookingRequests.setText("BOOKING REQUESTS: " + counts[1] + " pending");
                tvCancelRequests.setText("CANCELLATION REQUESTS: " + counts[2] + " pending");
            });
        });
    }

    // Returns {rooms, new booking requests, cancellation requests}, or null if the database fails.
    private int[] readCounts(Context appContext) {
        try {
            DataBaseHelper db = new DataBaseHelper(appContext);
            int rooms = db.getAllRooms().size();

            int newRequests = 0;
            int cancellations = 0;
            for (BookingModel booking : db.getBookingsNeedingDecision()) {
                if (booking.getStatus().equals("CANCEL_REQUESTED")) {
                    cancellations++;
                } else {
                    newRequests++;
                }
            }
            return new int[]{rooms, newRequests, cancellations};
        } catch (Exception e) {
            Log.e("ManagerDashboard", "Loading counts failed", e);
            return null;
        }
    }

}