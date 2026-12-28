package com.example.tabletapp.ui.common;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.tabletapp.MainActivity;
import com.example.tabletapp.R;
import com.example.tabletapp.session.SessionManager;

public class requestSubmittedFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_request_submitted, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvTitle = view.findViewById(R.id.tvTitle);
        TextView tvHeadline = view.findViewById(R.id.tvHeadline);
        TextView tvSubtitle = view.findViewById(R.id.tvSubtitle);
        TextView tvRoomName = view.findViewById(R.id.tvRoomName);
        TextView tvSlot = view.findViewById(R.id.tvSlot);
        TextView tvStatus = view.findViewById(R.id.tvStatus);
        TextView tvNote = view.findViewById(R.id.tvNote);
        Button btnGoToBookings = view.findViewById(R.id.btnGoToBookings);
        Button btnBackHome = view.findViewById(R.id.btnBackHome);

        Bundle args = getArguments();
        String status = "PENDING";

        if (args != null) {
            status = args.getString("status", "PENDING");
            tvRoomName.setText(args.getString("roomName", ""));
            tvSlot.setText(args.getString("date", "") + "  •  "
                    + args.getString("startTime", "") + " – "
                    + args.getString("endTime", ""));
        }

        // Managers see a confirmed booking. Employees see a request waiting for approval.
        if (status.equals("APPROVED")) {
            tvTitle.setText("Booking confirmed");
            tvHeadline.setText("BOOKING CONFIRMED");
            tvSubtitle.setText("The room is reserved for you");
            tvStatus.setText("Status: APPROVED");
            tvNote.setText("You can see it in My Bookings.");
        } else {
            tvTitle.setText("Request submitted");
            tvHeadline.setText("REQUEST SENT");
            tvSubtitle.setText("Your booking request has been recorded");
            tvStatus.setText("Status: PENDING APPROVAL");
            tvNote.setText("You will see the decision in My Bookings.");
        }

        MainActivity activity = (MainActivity) requireActivity();
        boolean manager = new SessionManager(requireContext()).isManager();

        btnGoToBookings.setOnClickListener(v -> {
            activity.openScreen(new myBookingsFragment(), false);
            activity.highlightTab(R.id.nav_bookings);
        });

        // Return to the home screen for the role that is signed in.
        btnBackHome.setOnClickListener(v -> {
            if (manager) {
                activity.showManagerHome();
            } else {
                activity.showEmployeeHome();
            }
        });
    }
}