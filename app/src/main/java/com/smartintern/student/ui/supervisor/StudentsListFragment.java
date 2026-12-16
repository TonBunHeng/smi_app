package com.smartintern.student.ui.supervisor;

import android.view.View;
import android.view.inputmethod.EditorInfo;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartintern.student.R;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.PlacementsRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Cards;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.common.PlacementFragment;

import java.util.Arrays;

/** The supervisor's "Students" tab: assigned students by status, with search by name or student ID. */
public class StudentsListFragment extends Screen<PlacementsRes> {
    private String status = "active", search = "";

    @Override protected String name() { return "students"; }
    @Override protected String title() { return getString(R.string.my_students); }
    @Override protected PlacementsRes load(IisApi api) throws Exception { return Net.exec(api.placements(status, Ui.blank(search) ? null : search)); }

    @Override
    protected void setup() {
        header.setVisibility(View.VISIBLE);
        TextInputLayout box = Ui.inflate(header, R.layout.item_search);
        box.setHint(getString(R.string.name_or_student_id));
        TextInputEditText input = box.findViewById(R.id.search_input);
        input.setTag("student_search");
        input.setText(search);
        Runnable go = () -> { search = input.getText() == null ? "" : input.getText().toString(); reload(false); };
        box.setEndIconOnClickListener(x -> go.run());
        box.setEndIconContentDescription(getString(R.string.search));
        input.setOnEditorActionListener((v, id, e) -> { if (id == EditorInfo.IME_ACTION_SEARCH) { go.run(); return true; } return false; });
        Ui.chips(header, Arrays.asList(new String[]{"active", getString(R.string.active)}, new String[]{"completed", getString(R.string.completed)},
                new String[]{"cancelled", getString(R.string.cancelled)}), status, "filter_", k -> { status = k; reload(false); });
    }

    @Override
    protected void render(PlacementsRes res) {
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_students_in_list));
        for (Placement p : res.items) Cards.placement(content, p, x -> push(PlacementFragment.of(p.id)));
    }
}
