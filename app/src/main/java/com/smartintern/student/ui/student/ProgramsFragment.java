package com.smartintern.student.ui.student;

import android.view.View;
import android.view.inputmethod.EditorInfo;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartintern.student.R;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.ProgramItem;
import com.smartintern.student.data.Models.ProgramsRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

import java.util.Arrays;

/** Internship programs open for applications, with search and a full-time / part-time filter. */
public class ProgramsFragment extends Screen<ProgramsRes> {
    private String q = "", type;

    @Override protected String name() { return "programs"; }
    @Override protected String title() { return getString(R.string.programs); }
    @Override protected ProgramsRes load(IisApi api) throws Exception { return Net.exec(api.programs(Ui.blank(q) ? null : q, type)); }

    @Override
    protected void setup() {
        header.setVisibility(View.VISIBLE);
        TextInputLayout box = Ui.inflate(header, R.layout.item_search);
        box.setHint(getString(R.string.search_hint));
        TextInputEditText input = box.findViewById(R.id.search_input);
        input.setTag("program_search");
        input.setText(q);
        Runnable go = () -> { q = input.getText() == null ? "" : input.getText().toString(); reload(false); };
        box.setEndIconOnClickListener(x -> go.run());
        box.setEndIconContentDescription(getString(R.string.search));
        input.setOnEditorActionListener((v, id, e) -> { if (id == EditorInfo.IME_ACTION_SEARCH) { go.run(); return true; } return false; });
        Ui.chips(header, Arrays.asList(new String[]{null, getString(R.string.all)}, new String[]{"full_time", getString(R.string.full_time)},
                new String[]{"part_time", getString(R.string.part_time)}), type, "ptype_", k -> { type = k; reload(false); });
    }

    @Override
    protected void render(ProgramsRes res) {
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_programs));
        for (ProgramItem p : res.items) {
            var c = Ui.card(content, "program_" + p.id, x -> push(ProgramDetailFragment.of(p.id)));
            var row = Ui.row(c);
            Ui.avatarStart(row, p.company, 44);
            var col = Ui.column(row);
            Ui.text(col, p.title, R.style.Text_Title);
            Ui.text(col, p.company, R.style.Text_Muted);
            Ui.text(col, p.type_label + " · " + p.location, R.style.Text_Small);
            if (p.has_applied) Ui.pill(row, getString(R.string.applied), R.color.pill_green, R.color.green);
        }
    }
}
