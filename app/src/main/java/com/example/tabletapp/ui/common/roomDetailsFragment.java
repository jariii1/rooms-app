package com.example.tabletapp.ui.common;

import android.content.Context;
import android.os.Bundle;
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
import com.example.tabletapp.session.SessionManager;

public class roomDetailsFragment extends Fragment {

    // Room and slot passed from Available Rooms
    private int roomId;
    private String roomName = "";
    private String roomType = "";
    private int capacity;
    private String date = "";
    private String startTime = "";
    private String endTime = "";

    // Managers book straight away. Employees send a request for approval.
    private boolean manager;

    private Button btnRequestRoom;
    private TextView tvNote;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_room_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvRoomName = view.findViewById(R.id.tvRoomName);
        TextView tvDate = view.findViewById(R.id.tvDate);
        TextView tvTime = view.findViewById(R.id.tvTime);
        TextView tvCapacity = view.findViewById(R.id.tvCapacity);
        btnRequestRoom = view.findViewById(R.id.btnRequestRoom);
        tvNote = view.findViewById(R.id.tvNote);

        Bundle args = getArguments();
        if (args != null) {
            roomId = args.getInt("roomId", 0);
            roomName = args.getString("roomName", "");
            roomType = args.getString("roomType", "");
            capacity = args.getInt("capacity", 0);
            date = args.getString("date", "");
            startTime = args.getString("startTime", "");
            endTime = args.getString("endTime", "");
        }

        manager = new SessionManager(requireContext()).isManager();

        String typeLabel = roomType.equals("MEETING") ? "Meeting room" : "Seminar room";

        tvRoomName.setText(roomName + " (" + typeLabel + ")");
        tvDate.setText("Date: " + date);
        tvTime.setText("Time: " + startTime + " – " + endTime);
        tvCapacity.setText("Capacity: " + capacity + " people");

        if (manager) {
            btnRequestRoom.setText("BOOK THIS ROOM");
            tvNote.setText("Your booking is confirmed straight away. Managers don't need approval.");
        } else {
            btnRequestRoom.setText("REQUEST THIS ROOM");
            tvNote.setText("Your request will be sent to a manager for approval.");
        }

        btnRequestRoom.setOnClickListener(v -> saveBooking());
    }

    // Saves the booking on a worker thread. Managers get APPROVED, employees get PENDING.
    private void saveBooking() {
        if (roomId <= 0 || date.isEmpty()) {
            showToast("No room selected. Search again.");
            return;
        }

        String username = new SessionManager(requireContext()).getUsername();
        if (username == null) {
            showToast("Sign in again to book a room.");
            return;
        }

        String status = manager ? "APPROVED" : "PENDING";

        // Stop a double tap saving two bookings.
        btnRequestRoom.setEnabled(false);

        Context appContext = requireContext().getApplicationContext();

        AppExecutors.getInstance().runOnWorker(() -> {
            BookingModel booking = new BookingModel(
                    -1, roomId, "", username, date, startTime, endTime, status);

            // The overlap check and the insert happen together inside createBooking().
            long result = new DataBaseHelper(appContext).createBooking(booking);

            AppExecutors.getInstance().runOnMain(() -> {
                if (!isAdded()) return;

                btnRequestRoom.setEnabled(true);

                if (result > 0) {
                    openConfirmation(status);
                } else if (result == DataBaseHelper.BOOKING_CLASH) {
                    showToast("This room was just booked for that time. Choose another room.");
                } else if (result == DataBaseHelper.BOOKING_INVALID) {
                    showToast("End time must be after start time.");
                } else {
                    showToast("Could not save your booking. Try again.");
                }
            });
        });
    }

    // Opens the confirmation screen with an empty back stack, so Back can't return to this form.
    private void openConfirmation(String status) {
        Bundle args = new Bundle();
        args.putString("roomName", roomName);
        args.putString("date", date);
        args.putString("startTime", startTime);
        args.putString("endTime", endTime);
        args.putString("status", status);

        requestSubmittedFragment fragment = new requestSubmittedFragment();
        fragment.setArguments(args);

        MainActivity activity = (MainActivity) requireActivity();
        activity.clearBackStack();
        activity.openScreen(fragment, false);
        activity.highlightTab(R.id.nav_bookings);
    }

    private void showToast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }
}