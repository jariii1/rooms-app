package com.example.tabletapp.ui.employee;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.tabletapp.MainActivity;
import com.example.tabletapp.R;

import java.util.Calendar;
import java.util.Locale;

public class findAvailabilityFragment extends Fragment {

    private EditText etDate;
    private EditText etStartTime;
    private EditText etEndTime;
    private Spinner spRoomType;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_find_availability, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etDate = view.findViewById(R.id.etDate);
        etStartTime = view.findViewById(R.id.etStartTime);
        etEndTime = view.findViewById(R.id.etEndTime);
        spRoomType = view.findViewById(R.id.spRoomType);
        Button btnSearch = view.findViewById(R.id.btnSearchRooms);

        // The fields are filled by the pickers, so the keyboard should never open.
        etDate.setFocusable(false);
        etStartTime.setFocusable(false);
        etEndTime.setFocusable(false);

        spRoomType.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"All", "Meeting", "Seminar"}));

        etDate.setOnClickListener(v -> pickDate());
        etStartTime.setOnClickListener(v -> pickTime(etStartTime));
        etEndTime.setOnClickListener(v -> pickTime(etEndTime));

        btnSearch.setOnClickListener(v -> search());
    }

    // Opens a date picker. Dates in the past are disabled.
    private void pickDate() {
        Calendar now = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(requireContext(),
                (picker, year, month, day) ->
                        etDate.setText(String.format(Locale.UK, "%04d-%02d-%02d",
                                year, month + 1, day)),   // month is 0-based in Android
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH),
                now.get(Calendar.DAY_OF_MONTH));

        dialog.getDatePicker().setMinDate(System.currentTimeMillis());
        dialog.show();
    }

    // Opens a time picker and writes the result as HH:mm into the given field.
    private void pickTime(EditText target) {
        new TimePickerDialog(requireContext(),
                (picker, hour, minute) ->
                        target.setText(String.format(Locale.UK, "%02d:%02d", hour, minute)),
                9, 0, true).show();
    }

    // Checks the fields, then opens the Available Rooms screen with the search details.
    private void search() {
        String date = etDate.getText().toString().trim();
        String startTime = etStartTime.getText().toString().trim();
        String endTime = etEndTime.getText().toString().trim();

        if (date.isEmpty() || startTime.isEmpty() || endTime.isEmpty()) {
            Toast.makeText(requireContext(),
                    "Choose a date, start time and end time", Toast.LENGTH_SHORT).show();
            return;
        }

        // Times are zero-padded HH:mm, so text comparison gives the right order.
        if (endTime.compareTo(startTime) <= 0) {
            Toast.makeText(requireContext(),
                    "End time must be after start time", Toast.LENGTH_SHORT).show();
            return;
        }

        Bundle args = new Bundle();
        args.putString("date", date);
        args.putString("startTime", startTime);
        args.putString("endTime", endTime);
        args.putString("typeFilter", spRoomType.getSelectedItem().toString());

        availableRoomsFragment fragment = new availableRoomsFragment();
        fragment.setArguments(args);

        ((MainActivity) requireActivity()).openDetail(fragment, R.id.nav_rooms);
    }
}