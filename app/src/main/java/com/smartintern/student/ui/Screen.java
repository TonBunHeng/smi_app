package com.smartintern.student.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.smartintern.student.IisApp;
import com.smartintern.student.MainActivity;
import com.smartintern.student.R;
import com.smartintern.student.data.AppException;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.MessageRes;
import com.smartintern.student.data.Models.UserDto;

import java.util.function.Consumer;

/**
 * The base of every screen: the blue top bar (with a back arrow unless the screen is a bottom tab), pull-to-refresh content,
 * and the loading, error and busy states. A screen fetches its data in {@link #load} (off the main thread) and draws it in
 * {@link #render}. A failed load shows the server's message with a retry button; a failed action shows it as a toast.
 * Nothing falls back to stored or invented data.
 *
 * @param <T> what the screen loads
 */
public abstract class Screen<T> extends Fragment {
    /** Work for the server, run off the main thread. */
    public interface Job<R> { R run(IisApi api) throws Exception; }

    private static final String ARG_TAB = "tab";

    protected MaterialToolbar toolbar;
    protected LinearLayout header, content, footer;
    protected SwipeRefreshLayout refresh;
    protected ScrollView scroll;
    protected FloatingActionButton fab;
    private View loading, errorView, busyBar;

    /** The last data loaded. It outlives the view, so coming Back shows it at once while a fresh copy loads. */
    protected T data;
    private int generation;
    private boolean busy;

    /** The screen's name for UI tests; the content gets it as its tag. */
    protected abstract String name();
    protected abstract String title();
    /** Draws [d] into {@link #content}, which is empty. */
    protected abstract void render(T d);

    /** Fetches the data. Screens that load nothing return false from {@link #loads}. */
    protected T load(IisApi api) throws Exception { return null; }
    protected boolean loads() { return true; }
    /** Builds the parts outside the content (header, footer, actions, button) each time the view is made. */
    protected void setup() {}

    // ------------------------------------------------------------------ arguments

    protected static <F extends Fragment> F with(F f, Bundle args) { f.setArguments(args); return f; }

    /** Marks [f] as a bottom tab: no back arrow. */
    public static Fragment asTab(Fragment f) {
        Bundle b = f.getArguments() != null ? f.getArguments() : new Bundle();
        b.putBoolean(ARG_TAB, true);
        f.setArguments(b);
        return f;
    }

    protected int intArg(String key) { return getArguments() == null ? 0 : getArguments().getInt(key); }
    protected String strArg(String key) { return getArguments() == null ? null : getArguments().getString(key); }
    protected boolean boolArg(String key) { return getArguments() != null && getArguments().getBoolean(key); }
    private boolean isTab() { return boolArg(ARG_TAB); }

    // ------------------------------------------------------------------ the view

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle saved) {
        return inflater.inflate(R.layout.fragment_screen, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle saved) {
        toolbar = v.findViewById(R.id.toolbar);
        header = v.findViewById(R.id.header);
        content = v.findViewById(R.id.content);
        footer = v.findViewById(R.id.footer);
        refresh = v.findViewById(R.id.refresh);
        scroll = v.findViewById(R.id.scroll);
        fab = v.findViewById(R.id.fab);
        loading = v.findViewById(R.id.loading);
        errorView = v.findViewById(R.id.error);
        busyBar = v.findViewById(R.id.busy);
        content.setTag(name());

        toolbar.setTitle(title());
        if (!isTab()) {
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
            toolbar.setNavigationContentDescription(R.string.back);
            toolbar.setNavigationOnClickListener(x -> back());
        }
        // The blue bar reaches under the status bar; its content starts below it.
        View top = v.findViewById(R.id.top_bar);
        ViewCompat.setOnApplyWindowInsetsListener(top, (bar, insets) -> {
            Insets s = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            bar.setPadding(0, s.top, 0, 0);
            return insets;
        });
        v.findViewById(R.id.retry).setOnClickListener(x -> reload(false));
        refresh.setColorSchemeResources(R.color.blue);
        refresh.setOnRefreshListener(() -> reload(true));
        busyBar.setVisibility(busy ? View.VISIBLE : View.GONE);

        setup();
        if (!loads()) {
            refresh.setEnabled(false);
            show(null);
        } else if (data != null) {
            show(data);
            reload(true);
        } else {
            reload(false);
        }
    }

    @Override
    public void onDestroyView() {
        generation++; // results of work started for the old view are dropped
        super.onDestroyView();
    }

    private boolean alive(int gen) { return gen == generation && getView() != null; }

    // ------------------------------------------------------------------ loading

    /** Fetches the data again. [silent] keeps what is shown until the new data arrives. */
    protected void reload(boolean silent) {
        if (!loads()) return;
        int gen = generation;
        if (!silent || data == null) {
            loading.setVisibility(View.VISIBLE);
            errorView.setVisibility(View.GONE);
            refresh.setVisibility(View.INVISIBLE);
        }
        Tasks.run(() -> load(IisApp.api()), result -> {
            if (!alive(gen)) return;
            refresh.setRefreshing(false);
            data = result;
            show(result);
        }, e -> {
            if (!alive(gen)) return;
            refresh.setRefreshing(false);
            showError(e);
        });
    }

    /** Redraws the content from [d], keeping the scroll position. */
    protected void show(T d) {
        loading.setVisibility(View.GONE);
        errorView.setVisibility(View.GONE);
        refresh.setVisibility(View.VISIBLE);
        int y = scroll.getScrollY();
        content.removeAllViews();
        render(d);
        if (keepScroll()) scroll.post(() -> scroll.scrollTo(0, y));
    }

    /** Whether a redraw keeps the scroll position; the chat scrolls itself. */
    protected boolean keepScroll() { return true; }

    /** Redraws from the data already loaded. */
    protected void redraw() {
        if (data != null || !loads()) show(data);
    }

    private void showError(AppException e) {
        View v = requireView();
        loading.setVisibility(View.GONE);
        refresh.setVisibility(View.INVISIBLE);
        errorView.setVisibility(View.VISIBLE);
        ((android.widget.ImageView) v.findViewById(R.id.error_icon)).setImageResource(e.isNetwork() ? R.drawable.ic_cloud_off : R.drawable.ic_error_outline);
        ((TextView) v.findViewById(R.id.error_text)).setText(e.detail());
        TextView code = v.findViewById(R.id.error_code);
        code.setText(e.status > 0 ? "HTTP " + e.status + " · " + e.code : "");
        code.setVisibility(e.status > 0 ? View.VISIBLE : View.GONE);
    }

    // ------------------------------------------------------------------ actions

    protected boolean isBusy() { return busy; }

    /**
     * Runs [job]; on success shows [success] (or the server's message), reloads when [reload], and calls [then].
     * A failure shows the server's message. One action at a time.
     */
    protected <R> void act(@Nullable String success, boolean reload, Job<R> job, @Nullable Consumer<R> then) {
        if (busy) return;
        busy = true;
        int gen = generation;
        if (busyBar != null) busyBar.setVisibility(View.VISIBLE);
        Tasks.run(() -> job.run(IisApp.api()), r -> {
            busy = false;
            String msg = success;
            if (msg == null && r instanceof MessageRes) msg = ((MessageRes) r).message;
            if (msg != null && !"ok".equals(msg)) Ui.toast(msg);
            if (!alive(gen)) return;
            busyBar.setVisibility(View.GONE);
            if (reload) reload(true);
            if (then != null) then.accept(r);
        }, e -> {
            busy = false;
            Ui.toast(e.detail());
            if (alive(gen)) busyBar.setVisibility(View.GONE);
        });
    }

    protected <R> void act(@Nullable String success, Job<R> job) { act(success, true, job, null); }

    // ------------------------------------------------------------------ parts and navigation

    /** An icon in the top bar. */
    protected MenuItem action(@DrawableRes int icon, String description, Runnable onClick) {
        MenuItem item = toolbar.getMenu().add(Menu.NONE, View.generateViewId(), Menu.NONE, description);
        item.setIcon(icon);
        item.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        item.setOnMenuItemClickListener(x -> { onClick.run(); return true; });
        return item;
    }

    protected void showFab(@DrawableRes int icon, String description, String tag, Runnable onClick) {
        fab.setImageResource(icon);
        fab.setContentDescription(description);
        fab.setTag(tag);
        fab.setVisibility(View.VISIBLE);
        fab.setOnClickListener(x -> onClick.run());
        // Room under the last item so the button never hides it.
        content.setPadding(content.getPaddingLeft(), content.getPaddingTop(), content.getPaddingRight(), Ui.dp(requireContext(), 88));
    }

    protected MainActivity main() { return (MainActivity) requireActivity(); }
    protected void push(Fragment f) { main().push(f); }
    protected void back() { requireActivity().getOnBackPressedDispatcher().onBackPressed(); }
    protected UserDto user() { return IisApp.session().user(); }
    protected boolean supervisor() { UserDto u = user(); return u != null && u.isSupervisor(); }
}
