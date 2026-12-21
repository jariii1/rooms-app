package com.example.tabletapp.ui.employee;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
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
import com.example.tabletapp.database.DataBaseHelper;
import com.example.tabletapp.database.RoomModel;

import java.util.ArrayList;
import java.util.List;

public class availableRoomsFragment extends Fragment {

    // Search details passed from Find Availability
    private String date = "";
    private String startTime = "";
    private String endTime = "";
    private String typeFilter = "All";

    // Views
    private TextView tvSlotSummary;
    private LinearLayout layoutRoomList;
    private TextView tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_available_rooms, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvSlotSummary = view.findViewById(R.id.tvSlotSummary);
        layoutRoomList = view.findViewById(R.id.layoutRoomList);
        tvEmpty = view.findViewById(R.id.tvEmpty);

        // Read the search details. If the screen was opened without them, use empty values.
        Bundle args = getArguments();
        if (args != null) {
            date = args.getString("date", "");
            startTime = args.getString("startTime", "");
            endTime = args.getString("endTime", "");
            typeFilter = args.getString("typeFilter", "All");
        }

        tvSlotSummary.setText(date + "  •  " + startTime + " – " + endTime);

        loadRooms();
    }

    // Loads the free rooms on a worker thread, then shows them on the UI thread.
    private void loadRooms() {
        if (date.isEmpty()) {
            showMessage("No search details. Go back and search again.");
            return;
        }

        layoutRoomList.removeAllViews();
        showMessage("Checking rooms...");

        // Read what we need from the fragment on the UI thread, before the background work starts.
        Context appContext = requireContext().getApplicationContext();

        AppExecutors.getInstance().runOnWorker(() -> {
            List<RoomModel> free = findFreeRooms(appContext);

            AppExecutors.getInstance().runOnMain(() -> {
                if (!isAdded()) return;

                if (free == null) {
                    showMessage("Could not load rooms. Go back and try again.");
                    return;
                }

                showRooms(filterByType(free));
            });
        });
    }

    // Runs on a worker thread. Returns null if the database fails.
    private List<RoomModel> findFreeRooms(Context appContext) {
        try {
            return new DataBaseHelper(appContext).getAvailableRooms(date, startTime, endTime);
        } catch (Exception e) {
            return null;
        }
    }

    // Keeps only the rooms of the chosen type. "All" keeps everything.
    private List<RoomModel> filterByType(List<RoomModel> rooms) {
        if (typeFilter.equals("All")) {
            return rooms;
        }

        String wanted = typeFilter.equalsIgnoreCase("Meeting") ? "MEETING" : "SEMINAR";

        List<RoomModel> filtered = new ArrayList<>();
        for (RoomModel room : rooms) {
            if (room.getType().equals(wanted)) {
                filtered.add(room);
            }
        }
        return filtered;
    }

    // Replaces the list with one card per room, or shows the no-rooms message.
    private void showRooms(List<RoomModel> rooms) {
        layoutRoomList.removeAllViews();

        if (rooms.isEmpty()) {
            showMessage("No rooms are free for this time. Change the date or time and search again.");
            return;
        }

        tvEmpty.setVisibility(View.GONE);

        for (RoomModel room : rooms) {
            layoutRoomList.addView(buildRoomCard(room));
        }
    }

    private void showMessage(String text) {
        tvEmpty.setText(text);
        tvEmpty.setVisibility(View.VISIBLE);
    }

    // Builds one green card with the room name and a SELECT ROOM button.
    private View buildRoomCard(RoomModel room) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(0xFFDDF2E2);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(8);
        card.setLayoutParams(cardParams);

        TextView name = new TextView(requireContext());
        name.setText(room.getName() + "  (" + room.getType() + ", capacity " + room.getCapacity() + ")");
        name.setTextColor(0xFF263746);
        name.setTextSize(13);
        card.addView(name);

        Button select = new Button(requireContext());
        select.setText("SELECT ROOM");
        select.setTextColor(0xFFFFFFFF);
        select.setBackgroundTintList(ColorStateList.valueOf(0xFF173650));

        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        buttonParams.topMargin = dp(10);
        select.setLayoutParams(buttonParams);

        select.setOnClickListener(v -> openRoomDetails(room));
        card.addView(select);

        return card;
    }

    // Opens Room Details with the room and the slot the employee picked.
    private void openRoomDetails(RoomModel room) {
        Bundle args = new Bundle();
        args.putInt("roomId", room.getId());
        args.putString("roomName", room.getName());
        args.putString("roomType", room.getType());
        args.putInt("capacity", room.getCapacity());
        args.putString("date", date);
        args.putString("startTime", startTime);
        args.putString("endTime", endTime);

        roomDetailsFragment fragment = new roomDetailsFragment();
        fragment.setArguments(args);

        ((MainActivity) requireActivity()).openDetail(fragment, R.id.nav_rooms);
    }

    // Converts dp to pixels so the cards look the same on every screen size.
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}