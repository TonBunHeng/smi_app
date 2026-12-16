package com.smartintern.student;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.smartintern.student.data.Models.UserDto;
import com.smartintern.student.data.Session;
import com.smartintern.student.ui.LoginFragment;
import com.smartintern.student.ui.Locales;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.common.ContactsFragment;
import com.smartintern.student.ui.common.MoreFragment;
import com.smartintern.student.ui.student.InternshipHubFragment;
import com.smartintern.student.ui.student.StudentHomeFragment;
import com.smartintern.student.ui.student.StudentReportsFragment;
import com.smartintern.student.ui.supervisor.ReviewQueueFragment;
import com.smartintern.student.ui.supervisor.StudentsListFragment;
import com.smartintern.student.ui.supervisor.SupervisorHomeFragment;

/**
 * The only activity. Signed out it shows sign-in; signed in, the bottom tabs of the account's role. Other screens are pushed
 * on top of a tab and Back returns. A new account starts from a clean slate, so nothing of the last account's screens survives.
 */
public class MainActivity extends AppCompatActivity implements Session.Listener {
    private static final String STATE_ACCOUNT = "account", STATE_TAB = "tab";

    private BottomNavigationView nav;
    private View root;
    /** The account the screens are showing: "id:role", or "" when signed out. */
    private String shownAccount = "";
    private int currentTab;
    private int firstTab;
    private OnBackPressedCallback toFirstTab;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Locales.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        // White status-bar icons over the blue top bars (the sign-in screen switches to dark ones); dark navigation-bar icons.
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK));
        super.onCreate(saved);
        setContentView(R.layout.activity_main);
        root = findViewById(R.id.root);
        nav = findViewById(R.id.bottom_nav);

        // The keyboard, or the system navigation bar when the tabs are hidden, pushes the screen up.
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int bottom = ime.bottom > 0 ? ime.bottom : (nav.getVisibility() == View.VISIBLE ? 0 : bars.bottom);
            v.setPadding(bars.left, 0, bars.right, bottom);
            return insets;
        });

        nav.setOnItemSelectedListener(item -> { openTab(item.getItemId()); return true; });
        nav.setOnItemReselectedListener(item -> openTab(item.getItemId()));
        getSupportFragmentManager().addOnBackStackChangedListener(this::updateNav);

        // Back on a tab other than the first goes to the first tab, then leaves the app.
        toFirstTab = new OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() { nav.setSelectedItemId(firstTab); }
        };
        getOnBackPressedDispatcher().addCallback(this, toFirstTab);

        IisApp.session().addListener(this);
        if (saved != null && account().equals(saved.getString(STATE_ACCOUNT, ""))) {
            // Recreated (language switch, rotation): the fragment manager has restored the screens; set the tabs back up.
            shownAccount = account();
            UserDto u = IisApp.session().user();
            if (u != null) setUpTabs(u, saved.getInt(STATE_TAB));
            updateNav();
        } else {
            showForSession();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(STATE_ACCOUNT, shownAccount);
        out.putInt(STATE_TAB, currentTab);
    }

    @Override
    protected void onDestroy() {
        IisApp.session().removeListener(this);
        super.onDestroy();
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        // A sign-out that happened while the app was in the background (the server refused the token).
        if (!account().equals(shownAccount)) showForSession();
    }

    @Override
    public void onSessionChanged() {
        if (!account().equals(shownAccount)) showForSession();
    }

    private static String account() {
        UserDto u = IisApp.session().user();
        return u == null ? "" : u.id + ":" + u.role;
    }

    private void showForSession() {
        if (getSupportFragmentManager().isStateSaved()) return; // onCreate after a restart compares again
        shownAccount = account();
        FragmentManager fm = getSupportFragmentManager();
        fm.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        UserDto u = IisApp.session().user();
        if (u == null) {
            nav.setVisibility(View.GONE);
            toFirstTab.setEnabled(false);
            fm.beginTransaction().setReorderingAllowed(true).replace(R.id.screen, new LoginFragment()).commitNow();
            ViewCompat.requestApplyInsets(root);
        } else {
            setUpTabs(u, 0);
            openTab(firstTab);
        }
    }

    private void setUpTabs(UserDto u, int selected) {
        nav.getMenu().clear();
        nav.inflateMenu(u.isSupervisor() ? R.menu.supervisor_tabs : R.menu.student_tabs);
        firstTab = nav.getMenu().getItem(0).getItemId();
        currentTab = selected != 0 ? selected : firstTab;
        // Select without the listener, which would open the tab again.
        nav.setOnItemSelectedListener(null);
        nav.setSelectedItemId(currentTab);
        nav.setOnItemSelectedListener(item -> { openTab(item.getItemId()); return true; });
    }

    /** Shows a bottom tab, closing any screens opened on top of the current one. */
    private void openTab(int id) {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.isStateSaved()) return;
        fm.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        currentTab = id;
        fm.beginTransaction().setReorderingAllowed(true)
                .setCustomAnimations(R.anim.fade_in, R.anim.fade_out)
                .replace(R.id.screen, Screen.asTab(tabScreen(id)))
                .commit();
        updateNav();
    }

    private static Fragment tabScreen(int id) {
        if (id == R.id.tab_s_home) return new StudentHomeFragment();
        if (id == R.id.tab_s_internship) return new InternshipHubFragment();
        if (id == R.id.tab_s_reports) return new StudentReportsFragment();
        if (id == R.id.tab_v_home) return new SupervisorHomeFragment();
        if (id == R.id.tab_v_students) return new StudentsListFragment();
        if (id == R.id.tab_v_reviews) return ReviewQueueFragment.of(0);
        if (id == R.id.tab_messages) return new ContactsFragment();
        return new MoreFragment();
    }

    /** Opens [f] on top of the current screen; Back returns. */
    public void push(Fragment f) {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.isStateSaved()) return;
        fm.beginTransaction().setReorderingAllowed(true)
                .setCustomAnimations(R.anim.push_in, R.anim.fade_out, R.anim.fade_in, R.anim.push_out)
                .replace(R.id.screen, f)
                .addToBackStack(null)
                .commit();
    }

    /** Switches to a bottom tab, as if it were tapped. */
    public void selectTab(int id) { nav.setSelectedItemId(id); }

    private void updateNav() {
        boolean top = getSupportFragmentManager().getBackStackEntryCount() == 0;
        boolean signedIn = IisApp.session().user() != null;
        nav.setVisibility(signedIn && top ? View.VISIBLE : View.GONE);
        toFirstTab.setEnabled(signedIn && top && currentTab != firstTab);
        ViewCompat.requestApplyInsets(root);
    }
}
