package com.smartintern.student.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartintern.student.BuildConfig;
import com.smartintern.student.IisApp;
import com.smartintern.student.MainActivity;
import com.smartintern.student.R;
import com.smartintern.student.data.Models.LoginReq;
import com.smartintern.student.data.Net;

/** Sign-in for students and supervisors, by email or student ID. */
public class LoginFragment extends Fragment {
    private TextInputEditText login, password;
    private MaterialButton signIn;
    private TextView error;
    private TextInputLayout loginField;
    private boolean busy;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle saved) {
        return inflater.inflate(R.layout.fragment_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle saved) {
        login = v.findViewById(R.id.login);
        password = v.findViewById(R.id.password);
        signIn = v.findViewById(R.id.sign_in);
        error = v.findViewById(R.id.login_error);
        loginField = v.findViewById(R.id.login_field);

        // The content stays clear of the status bar.
        ViewCompat.setOnApplyWindowInsetsListener(v, (view, insets) -> {
            Insets s = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            view.setPadding(0, s.top, 0, 0);
            return insets;
        });
        v.findViewById(R.id.language).setOnClickListener(x -> Locales.toggle(requireActivity()));
        v.findViewById(R.id.expired).setVisibility(IisApp.session().expired() ? View.VISIBLE : View.GONE);
        ((TextView) v.findViewById(R.id.version)).setText("v" + BuildConfig.VERSION_NAME);
        v.findViewById(R.id.go_register).setOnClickListener(x -> ((MainActivity) requireActivity()).push(new RegisterFragment()));
        if (saved == null) login.setText(IisApp.session().lastLogin());

        TextWatcher enable = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { updateButton(); }
        };
        login.addTextChangedListener(enable);
        password.addTextChangedListener(enable);
        signIn.setOnClickListener(x -> signIn());
        updateButton();
    }

    @Override
    public void onResume() {
        super.onResume();
        statusIcons(true); // dark icons on the light background
    }

    @Override
    public void onPause() {
        statusIcons(false);
        super.onPause();
    }

    private void statusIcons(boolean dark) {
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(requireActivity().getWindow(), requireView());
        c.setAppearanceLightStatusBars(dark);
    }

    private String text(TextInputEditText e) { return e.getText() == null ? "" : e.getText().toString(); }

    private void updateButton() {
        signIn.setEnabled(!busy && !text(login).trim().isEmpty() && !text(password).isEmpty());
        signIn.setText(busy ? R.string.signing_in : R.string.sign_in);
    }

    private void signIn() {
        String l = text(login).trim(), p = text(password);
        busy = true;
        error.setVisibility(View.GONE);
        loginField.setError(null);
        updateButton();
        Tasks.run(() -> Net.exec(IisApp.api().login(new LoginReq(l, p))), res -> {
            busy = false;
            IisApp.session().signIn(res, l); // the activity hears it and opens the account
        }, e -> {
            busy = false;
            if (getView() == null) return;
            loginField.setError(e.field("login"));
            error.setText(e.getMessage());
            error.setVisibility(View.VISIBLE);
            updateButton();
        });
    }
}
