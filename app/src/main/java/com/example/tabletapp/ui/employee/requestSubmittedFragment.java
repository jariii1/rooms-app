package com.example.tabletapp.ui.employee;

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
import com.example.tabletapp.ui.common.myBookingsFragment;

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

        TextView tvRoomName = view.findViewById(R.id.tvRoomName);
        TextView tvSlot = view.findViewById(R.id.tvSlot);
        Button btnGoToBookings = view.findViewById(R.id.btnGoToBookings);
        Button btnBackHome = view.findViewById(R.id.btnBackHome);

        // Show the room and slot that were requested.
        Bundle args = getArguments();
        if (args != null) {
            tvRoomName.setText(args.getString("roomName", ""));
            tvSlot.setText(args.getString("date", "") + "  •  "
                    + args.getString("startTime", "") + " – "
                    + args.getString("endTime", ""));
        }

        MainActivity activity = (MainActivity) requireActivity();

        // Open My Bookings and highlight its tab. The back stack is already empty here.
        btnGoToBookings.setOnClickListener(v -> {
            activity.openScreen(new myBookingsFragment(), false);
            activity.highlightTab(R.id.nav_bookings);
        });

        // Return to the home screen, which resets the bottom bar to Home.
        btnBackHome.setOnClickListener(v -> activity.showEmployeeHome());
    }
}