package com.smartintern.student.ui.common;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;
import com.smartintern.student.R;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.ChatMessage;
import com.smartintern.student.data.Models.ChatRes;
import com.smartintern.student.data.Models.SendMessageReq;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Tasks;
import com.smartintern.student.ui.Ui;

/** A conversation with one person. New messages arrive by checking every few seconds while it is open. */
public class ChatFragment extends Screen<ChatRes> {
    private static final long POLL_MS = 5000;

    public static ChatFragment of(int contact, String name) {
        Bundle b = new Bundle();
        b.putInt("contact", contact);
        b.putString("contact_name", name);
        return with(new ChatFragment(), b);
    }

    private TextInputEditText input;
    private ImageButton send;
    private int shown = -1;
    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (getView() != null) reload(true);
            Tasks.later(this, POLL_MS);
        }
    };

    private int contact() { return intArg("contact"); }

    @Override protected String name() { return "chat"; }
    @Override protected String title() { return Ui.or(strArg("contact_name"), ""); }
    @Override protected ChatRes load(IisApi api) throws Exception { return Net.exec(api.messages(contact(), null)); }

    @Override
    protected void setup() {
        View bar = Ui.inflate(footer, R.layout.item_chat_input);
        footer.setVisibility(View.VISIBLE);
        input = bar.findViewById(R.id.chat_input);
        send = bar.findViewById(R.id.chat_send);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { send.setEnabled(!s.toString().trim().isEmpty()); }
        });
        send.setOnClickListener(x -> {
            String body = input.getText() == null ? "" : input.getText().toString().trim();
            if (body.isEmpty()) return;
            act(null, true, api -> Net.exec(api.sendMessage(new SendMessageReq(body, contact()))), r -> input.setText(""));
        });
        shown = -1;
    }

    @Override protected boolean keepScroll() { return false; }

    @Override public void onResume() { super.onResume(); Tasks.later(poll, POLL_MS); }
    @Override public void onPause() { Tasks.cancel(poll); super.onPause(); }

    @Override
    protected void render(ChatRes res) {
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_messages));
        for (ChatMessage m : res.items) {
            View v = Ui.inflate(content, R.layout.item_bubble);
            LinearLayout bubble = v.findViewById(R.id.bubble);
            ((LinearLayout) v).setGravity(m.mine ? Gravity.END : Gravity.START);
            bubble.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.color(requireContext(), m.mine ? R.color.blue : R.color.white)));
            TextView text = v.findViewById(R.id.bubble_text), time = v.findViewById(R.id.bubble_time);
            text.setText(m.body);
            time.setText(m.time);
            text.setTextColor(Ui.color(requireContext(), m.mine ? R.color.white : R.color.ink));
            time.setTextColor(Ui.color(requireContext(), m.mine ? R.color.white_70 : R.color.muted));
        }
        // Scroll to the newest message when there is a new one.
        if (res.items.size() != shown) {
            shown = res.items.size();
            scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        }
    }
}
