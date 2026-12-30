package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.Map;

/**
 * Home, which is the list, and the counter, which is where counting happens.
 *
 * Home carries the sections of Chants, and the grouped list for the open section: the japa
 * mantras by deity, the daily recitations under the four parts of the day. Tapping a counted entry
 * switches to the counter with the name, the count, the round button and its mala ring, Save
 * and Reset; Back returns to the list, on the same tab and the same scroll position. A recited
 * entry opens the reading screen, and nothing in the Sandhya tab ever counts.
 */
public class MainActivity extends Activity implements CircleCountView.Listener {

    private static final int REQUEST_SAVE = 1;
    /** Set by the reading screen's Start japa, so the counter opens on the entry just chosen. */
    public static final String EXTRA_OPEN_COUNTER = "open_counter";

    private static final int TAB_MANTRAS = 0;
    private static final int TAB_SANDHYA = 1;
    private static final int TAB_PARAYANAM = 2;
    /** Scriptures has its own screens, so it never becomes the list's own tab. */
    private static final int TAB_SCRIPTURES = 3;

    private Prefs prefs;
    private Palette palette;
    private Feedback feedback;
    private Tts tts;

    private CircleCountView circle;

    /** The words of every mantra, flattened, built once. */
    private java.util.Set<String> mantraWords;

    /** The three screens of the bar at the foot: Home, Chants, More. */
    private static final int SCREEN_HOME = 0, SCREEN_CATEGORY = 1, SCREEN_MORE = 2;

    /** The release address that always downloads the newest build. */
    private static final String SHARE_LINK =
            "https://github.com/prasanththonikkuzhiyil-png/japa-deepam/releases/latest/download/Japa.Deepam.apk";
    private int screen = SCREEN_HOME;
    private LinearLayout navBar;
    private final java.util.List<TextView> navTexts = new java.util.ArrayList<>();
    private final java.util.List<String> navLabels = new java.util.ArrayList<>();
    private View homeRoot;
    /**
     * The update notice. The app asks at start and again whenever it comes back to the front, but an
     * answer is trusted for fifteen minutes, so a phone that is opened and closed all day asks GitHub
     * no more than a few times an hour. Nothing is written to storage: a check lives as long as the
     * process does. Close hides the row until the app is opened again.
     */
    private static final long UPDATE_RECHECK_MS = 15 * 60 * 1000L;
    private static boolean updateNoticeChecked;
    private static boolean updateNoticeClosed;
    private static long updateNoticeCheckedAt;
    private static Update.Found updateNoticeFound;
    /** The build the visible row is offering, so a newer answer replaces it instead of being dropped. */
    private static int updateNoticeShownBuild;
    private View updateNotice;
    private TextView updateNoticeLine;
    private String updateNoticeUrl = "";
    private String updateNoticeSha = "";
    /** The notice's own download and its one status line, so Home can finish the install itself. */
    private TextView noticeStatus;
    private Update.Download noticeDownload;
    private View moreRoot;
    private TextView homeLine;
    private TextView homeMeaning;
    /** The scrolling area above the lamp, and the two text sizes before any fitting. */
    private ScrollView homeTextScroll;
    private float homeLineSp, homeMeaningSp;
    private TextView countLine;
    private TextView dhikrLine;
    /** The entry's name, in the app's language, above the mantra it counts. */
    private TextView mantraNameLine;
    private LinearLayout topBar;
    /** Back for a section, fixed under the app's name so it never scrolls away. */
    private LinearLayout sectionBar;
    /** The nilavilakku behind the text on Home, and the scrim that keeps the text readable. */
    private HomeLamp homeLamp;
    private CountRow bottomRow;
    private GradientDrawable countPanel;

    private MantraStore mantras;
    private SandhyaStore sandhya;
    private ParayanamStore parayanam;

    private FrameLayout content;
    private View listRoot;
    private View counterRoot;
    private ScrollView listScroll;
    private LinearLayout listColumn;
    private int tab = TAB_MANTRAS;
    /** False shows the sections themselves; true shows the folders or entries of the chosen one. */
    private boolean inSection;
    /** The folder open on the current tab, or null while the folders themselves are showing. */
    private String openFolder;
    private static final String FOLDER_OWN = "__own";
    private boolean counterMode;
    private boolean restoreCounter;
    private int restoreScreen = SCREEN_HOME;
    /** The section and its scroll, restored with the rest so a rotation keeps the open folder. */
    private boolean restoreInSection;
    private int restoreScroll;
    private final int[] scrollPos = new int[4];

    private int count;
    private String shownLang;
    private String shownReading;
    private String shownNumerals;
    private String shownSpeechLang;
    private String ttsEngine;
    private String ttsVoice;
    private boolean openingChild;
    private int engineFix;
    private boolean dialogShowing;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Prefs.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        // the folder he was reading stays open, even if Android closed this screen meanwhile
        if (saved != null) {
            openFolder = saved.getString("openFolder");
            restoreCounter = saved.getBoolean("counterMode", false);
            tab = saved.getInt("tab", TAB_MANTRAS);
            restoreScreen = saved.getInt("screen", SCREEN_HOME);
            restoreInSection = saved.getBoolean("inSection", false);
            restoreScroll = saved.getInt("scroll", 0);
        }
        try {
            start();
        } catch (Throwable error) {
            // the screen must open even if something in it fails; the report says what
            JapaApp.writeCrash(this, Thread.currentThread(), error);
            try {
                TextView fallback = new TextView(this);
                fallback.setText(R.string.load_failed);
                fallback.setTextColor(Color.WHITE);
                fallback.setTextSize(Ui.textSp(fallback.getContext(), 1.2143f));
                fallback.setPadding(32, 64, 32, 32);
                setContentView(fallback);
            } catch (Throwable ignored) { }
        }
    }

    private void start() {
        prefs = new Prefs(this);
        prefs.migrateNamesOnce(this);
        prefs.migrateEngineOnce(this, fix -> { });
        palette = Palette.of(this);
        count = prefs.count();
        shownLang = prefs.lang();
        shownReading = prefs.readingLang();
        shownNumerals = prefs.numerals();
        shownSpeechLang = prefs.speechLang();
        ttsEngine = prefs.engine();
        ttsVoice = prefs.voiceName();
        feedback = new Feedback(this);
        tts = new Tts(this, prefs);
        // the first frame carries only the frame: the data, the list and the engine fix are
        // loaded after it is drawn, so a slow or broken load cannot stop the app opening
        buildUi();
        refreshTexts();
        applyWindow();
        getWindow().getDecorView().post(this::load);
    }

    /** Everything that reads data, storage or a service, after the first frame is on screen. */
    private void load() {
        try {
            prefs.migrateEngineOnce(this, fix -> {
                engineFix = fix;
                if (fix == 2) {
                    getWindow().getDecorView().postDelayed(() -> getWindow().getDecorView()
                            .announceForAccessibility(getString(R.string.engine_cleared)), 800);
                }
            });
            mantras = new MantraStore(this, prefs);
            sandhya = new SandhyaStore(this);
            rebuildListSafely();
            refreshHome();
            refreshTexts();
            // the screen he was on before the turn comes back, once the data is ready
            final String folder = openFolder;
            if (restoreScreen != SCREEN_HOME) showScreen(restoreScreen, false);
            // showScreen clears the section and the folder on the way in, so both are put back and
            // the list rebuilt: a rotation or a language change keeps the folder that was open
            inSection = restoreInSection || folder != null;
            scrollPos[tab] = restoreScroll;
            if (inSection) {
                openFolder = folder;
                rebuildListSafely();
                if (listScroll != null) listScroll.post(() -> listScroll.scrollTo(0, scrollPos[tab]));
            }
            if (restoreCounter) showCounter();
        } catch (Throwable error) {
            JapaApp.writeCrash(this, Thread.currentThread(), error);
            showLoadProblem();
        }
        startUpdateCheck();
        handleIntent(getIntent());
    }

    /**
     * Asks off the main thread whether a newer build is out: at start, and again whenever the app
     * comes back to the front once the last answer is fifteen minutes old, so a build published while
     * the app was open or open a minute earlier is still found. Nothing on the screen waits for the
     * answer: the counter and Home work as they always do, and a failed check, a missing network or an
     * app that is up to date simply leaves the notice off, to be asked again on the next return.
     */
    private void startUpdateCheck() {
        if (updateNoticeClosed || updateNotice == null) return;
        boolean fresh = System.currentTimeMillis() - updateNoticeCheckedAt < UPDATE_RECHECK_MS;
        if (updateNoticeChecked && fresh) {
            // the last answer still stands, but it is measured against what is installed now: a build
            // installed by hand since then must not leave the old row up
            if (updateNoticeFound != null && updateNoticeFound.build > Update.installedBuild(this)) {
                showUpdateNotice(updateNoticeFound);
            } else if (updateNotice != null && updateNotice.getVisibility() == View.VISIBLE) {
                updateNotice.setVisibility(View.GONE);
            }
            return;
        }
        updateNoticeChecked = true;
        updateNoticeCheckedAt = System.currentTimeMillis();
        Update.check(this, found -> {
            if (isFinishing() || isDestroyed()) return;
            if (found == null || found.failed) return;                    // no network: nothing at all
            if (found.url.isEmpty() || found.build <= Update.installedBuild(this)) return;
            updateNoticeFound = found;
            showUpdateNotice(found);
        });
    }

    /** Shows the row at the top of Home, and says once that it is there. */
    private void showUpdateNotice(Update.Found found) {
        if (updateNotice == null || updateNoticeClosed) return;
        boolean sameAsShown = updateNotice.getVisibility() == View.VISIBLE
                && updateNoticeShownBuild == found.build;
        updateNoticeUrl = found.url;
        updateNoticeSha = found.sha256;
        updateNoticeShownBuild = found.build;
        if (updateNoticeLine != null) {
            updateNoticeLine.setText(getString(R.string.update_notice, found.build));
        }
        updateNotice.setVisibility(View.VISIBLE);
        // said once per build, not once per check, so a phone left open does not repeat it
        if (!sameAsShown) {
            updateNotice.announceForAccessibility(getString(R.string.update_notice, found.build));
        }
    }

    /** Close: gone until the app is next opened, and never back during this session. */
    private void hideUpdateNotice() {
        updateNoticeClosed = true;
        if (updateNotice != null) updateNotice.setVisibility(View.GONE);
    }

    /**
     * The Download button: the same file Check for updates fetches, downloaded in the app, checked
     * for this app's package and signing key, and handed to the installer - not sent to a browser,
     * which used to leave the user to install it by hand with nothing checking it.
     */
    private void openNewestBuild() {
        if (updateNoticeUrl.isEmpty() || noticeDownload != null) return;
        if (noticeStatus != null) {
            noticeStatus.setVisibility(View.VISIBLE);
            noticeStatus.setText(getString(R.string.update_progress, 0));
            noticeStatus.announceForAccessibility(noticeStatus.getText());
        }
        noticeDownload = Update.download(this, updateNoticeUrl, updateNoticeSha,
                this::noticePercent, this::noticeDownloaded);
    }

    /** Every percent as it comes, said at the start, every tenth and the end. */
    private void noticePercent(int percent) {
        if (noticeStatus == null) return;
        noticeStatus.setText(getString(R.string.update_progress, percent));
        if (percent == 0 || percent == 100 || percent % 10 == 0) {
            noticeStatus.announceForAccessibility(noticeStatus.getText());
        }
    }

    private void noticeDownloaded(java.io.File apk) {
        noticeDownload = null;
        if (noticeStatus == null || isFinishing() || isDestroyed()) return;
        if (apk == null) {
            noticeStatus.setText(R.string.update_download_damaged);
            noticeStatus.announceForAccessibility(noticeStatus.getText());
            return;
        }
        int result = Update.install(this, apk);
        int message = result == Update.NEEDS_PERMISSION ? R.string.update_allow_install
                : result == Update.NO_SETTING ? R.string.update_no_setting
                : result == Update.NOT_OUR_BUILD ? R.string.update_not_our_build
                : R.string.update_installing;
        noticeStatus.setText(message == R.string.update_allow_install
                ? getString(message, getString(R.string.app_name)) : getString(message));
        noticeStatus.announceForAccessibility(noticeStatus.getText());
    }

    /**
     * The row at the top of Home that says a newer build is out: the line, a Download button that
     * opens the newest build, and a Close button that hides the row until the app is opened again.
     * The row itself is not a screen reader node; it is announced once when it appears, and the line
     * and each button are focusable and named on their own.
     */
    private View buildUpdateNotice() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackground(Ui.buttonBackground(this, palette));
        row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        row.setVisibility(View.GONE);
        row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        TextView line = new TextView(this);
        updateNoticeLine = line;      // its words are set when a check finds a build to offer
        line.setTextColor(palette.text);
        line.setTextSize(Ui.textSp(line.getContext(), 1.2143f));
        line.setLineSpacing(Ui.dp(this, 3), 1f);
        row.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams buttonsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsParams.topMargin = Ui.dp(this, 8);

        // Close on the left and Download on the right, as he reads them, half the row each
        Button close = Ui.button(this, palette, getString(R.string.update_notice_close), 0, false);
        close.setContentDescription(getString(R.string.update_notice_close_desc));
        close.setOnClickListener(v -> hideUpdateNotice());
        Clicks.sound(close);

        Button download = Ui.button(this, palette, getString(R.string.update_download), 0, false);
        download.setContentDescription(getString(R.string.update_notice_download_desc));
        download.setOnClickListener(v -> openNewestBuild());
        Clicks.sound(download);

        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        LinearLayout.LayoutParams downloadParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        downloadParams.leftMargin = Ui.dp(this, 8);
        buttons.addView(close, closeParams);
        buttons.addView(download, downloadParams);
        row.addView(buttons, buttonsParams);

        // what the download is doing, in the row itself: nothing is left to a browser
        noticeStatus = new TextView(this);
        noticeStatus.setTextColor(palette.muted);
        noticeStatus.setTextSize(Ui.textSp(noticeStatus.getContext(), 1.1429f));
        noticeStatus.setLineSpacing(Ui.dp(this, 3), 1f);
        noticeStatus.setVisibility(View.GONE);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = Ui.dp(this, 6);
        row.addView(noticeStatus, statusParams);
        return row;
    }

    /** The list, built where a failure is reported instead of closing the app. */
    private void rebuildListSafely() {
        try {
            rebuildList();
        } catch (Throwable error) {
            JapaApp.writeCrash(this, Thread.currentThread(), error);
            showLoadProblem();
        }
    }

    private void showLoadProblem() {
        if (listColumn == null) return;
        if (listColumn.getChildCount() > 0) return;   // something did build: keep it
        listColumn.removeAllViews();
        TextView t = new TextView(this);
        t.setText(R.string.load_failed);
        t.setTextColor(palette.text);
        t.setTextSize(Ui.textSp(t.getContext(), 1.2143f));
        t.setLineSpacing(Ui.dp(this, 3), 1f);
        listColumn.addView(t);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    /** The reading screen's Start japa asks for the counter to come up on the entry just chosen. */
    private void handleIntent(Intent intent) {
        if (intent != null && intent.getBooleanExtra(EXTRA_OPEN_COUNTER, false)) {
            intent.removeExtra(EXTRA_OPEN_COUNTER);
            showCounter();
        }
    }

    private void applyWindow() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(palette.dark ? 0 : mask, mask);
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (!palette.dark) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            window.getDecorView().setSystemUiVisibility(flags);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
        }
        if (!prefs.animations() || Prefs.systemAnimationsOff(this)) {
            window.setWindowAnimations(0);
        }
        if (prefs.keepScreenOn()) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    // ---------- the screen ----------

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(palette.bg);
        root.setFitsSystemWindows(false);

        // ---- top bar: the app name ----
        LinearLayout top = new LinearLayout(this);
        topBar = top;
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 4));

        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.8571f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setFocusable(true);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        root.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        homeRoot = buildHome();
        content.addView(homeRoot, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        listRoot = buildList();
        content.addView(listRoot, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        moreRoot = buildMore();
        content.addView(moreRoot, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        try {
            counterRoot = buildCounter();
        } catch (Throwable error) {
            JapaApp.writeCrash(this, Thread.currentThread(), error);
            counterRoot = new View(this);
        }
        counterRoot.setVisibility(View.GONE);
        content.addView(counterRoot, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int insetTop;
            int insetBottom;
            int insetLeft;
            int insetRight;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                insetTop = bars.top;
                insetBottom = bars.bottom;
                insetLeft = bars.left;
                insetRight = bars.right;
            } else {
                insetTop = insets.getSystemWindowInsetTop();
                insetBottom = insets.getSystemWindowInsetBottom();
                insetLeft = insets.getSystemWindowInsetLeft();
                insetRight = insets.getSystemWindowInsetRight();
            }
            // the recovery path can run before these exist, so never assume them
            if (topBar != null) {
                topBar.setPadding(insetLeft + Ui.dp(this, 16), insetTop + Ui.dp(this, 8),
                        insetRight + Ui.dp(this, 16), Ui.dp(this, 4));
            }
            if (bottomRow != null) {
                bottomRow.setPadding(insetLeft + Ui.dp(this, 16), Ui.dp(this, 4),
                        insetRight + Ui.dp(this, 16), insetBottom + Ui.dp(this, 8));
            }
            if (listColumn != null) {
                listColumn.setPadding(insetLeft + Ui.dp(this, 16), Ui.dp(this, 4),
                        insetRight + Ui.dp(this, 16), Ui.dp(this, 8));
            }
            if (navBar != null) {
                navBar.setPadding(insetLeft + Ui.dp(this, 4), Ui.dp(this, 6),
                        insetRight + Ui.dp(this, 4), insetBottom + Ui.dp(this, 6));
            }
            return insets;
        });
        // the bar at the foot: Home, Chants, More
        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setBackgroundColor(palette.bg);
        navBar.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
        navTexts.clear();
        navLabels.clear();
        navBar.addView(navView(SCREEN_HOME, getString(R.string.nav_home)));
        navBar.addView(navView(SCREEN_CATEGORY, getString(R.string.nav_category)));
        navBar.addView(navView(SCREEN_MORE, getString(R.string.nav_more)));
        navBar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> fitNav());
        root.addView(navBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.requestApplyInsets();

        setContentView(root);
        showScreen(SCREEN_HOME, false);
    }

    // ---------- the list: tabs and groups ----------

    private View buildList() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(palette.bg);

        // Back for a section sits here, fixed under the app's name, above the scrolling rows
        sectionBar = new LinearLayout(this);
        sectionBar.setOrientation(LinearLayout.HORIZONTAL);
        sectionBar.setBackgroundColor(palette.bg);
        sectionBar.setVisibility(View.GONE);
        wrap.addView(sectionBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        listScroll = new ScrollView(this);
        listScroll.setBackgroundColor(palette.bg);
        listColumn = new LinearLayout(this);
        listColumn.setOrientation(LinearLayout.VERTICAL);
        listColumn.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 16));
        listScroll.addView(listColumn, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrap.addView(listScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // the rows are filled in by load(), after the first frame
        return wrap;
    }

    /** A size the app designs in sp, as pixels on this phone. */
    private float spToPx(float sp) {
        return sp * getResources().getDisplayMetrics().scaledDensity;
    }

    private void fitNav() {
        fitBar(navBar, navTexts, navLabels);
    }

    /**
     * One letter size for every label in a bar, worked out from the widest name and the width each
     * cell actually gets. A name is never shortened and never scrolled; it is measured here and the
     * size set so it fits its own cell on any screen, at any font scale, with any number of cells.
     */
    private void fitBar(LinearLayout bar, java.util.List<TextView> texts, java.util.List<String> labels) {
        if (bar == null || texts.isEmpty() || labels.isEmpty()) return;
        int barWidth = bar.getWidth() - bar.getPaddingLeft() - bar.getPaddingRight();
        if (barWidth <= 0) return;
        int cellWidth = barWidth / texts.size();
        int available = cellWidth - Ui.dp(this, 4) * 2 - Ui.dp(this, 2);   // the cell's padding and a little slack
        if (available <= 0) return;
        // everything here is in pixels: the text size the app designs in is in sp, so it is
        // scaled once here. Treating an sp number as pixels made the labels a third of their size.
        float largest = spToPx(Ui.textSp(this, 1.3571f));
        android.graphics.Paint paint = new android.graphics.Paint(texts.get(0).getPaint());
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));   // the heaviest weight a cell uses
        paint.setTextSize(largest);
        float widest = 0;
        for (String label : labels) widest = Math.max(widest, paint.measureText(label));
        if (widest <= 0) return;
        float size = largest * available / widest;
        if (size > largest) size = largest;
        if (size < Ui.dp(this, 5)) size = Ui.dp(this, 5);   // a floor against a degenerate zero, not a fit limit
        for (TextView t : texts) {
            t.setAutoSizeTextTypeUniformWithConfiguration(
                    Math.max(1, Math.round(size * 0.4f)), Math.round(size), 1,
                    android.util.TypedValue.COMPLEX_UNIT_PX);
            t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
        }
    }

    private void rebuildList() {
        if (listColumn == null) return;
        listColumn.removeAllViews();
        if (sectionBar != null) {
            sectionBar.removeAllViews();
            sectionBar.setVisibility(View.GONE);
        }
        if (!inSection) {
            buildSectionRows();
            return;
        }
        sectionHeader();
        // the rows are named in the app's language; the reading language decides the text inside
        String lang = prefs.lang();
        if (tab == TAB_MANTRAS) buildMantraList(lang);
        else if (tab == TAB_SANDHYA) buildSandhyaList(lang);
        else if (tab == TAB_PARAYANAM) buildParayanamList(lang);
        else listColumn.addView(note(getString(R.string.vedas_section)));
    }

    /** Chants itself: one full width row per section, at full size, nothing shrunk. */
    private void buildSectionRows() {
        listColumn.addView(sectionRow(TAB_MANTRAS, getString(R.string.tab_mantras)));
        listColumn.addView(sectionRow(TAB_SANDHYA, getString(R.string.sandhya_section)));
        listColumn.addView(sectionRow(TAB_PARAYANAM, getString(R.string.parayanam_tab)));
        listColumn.addView(sectionRow(TAB_SCRIPTURES, getString(R.string.scriptures_section)));
    }

    private View sectionRow(final int which, String label) {
        Button b = Ui.button(this, palette, label, 0, true);
        b.setOnClickListener(v -> {
            if (which == TAB_SCRIPTURES) {
                // the scriptures have their own screens: Vedas, then the Bhagavad Gita
                openingChild = true;
                startActivity(new Intent(this, ScripturesActivity.class));
                return;
            }
            inSection = true;
            tab = which;
            openFolder = null;
            rebuildListSafely();
            if (listScroll != null) listScroll.post(() -> listScroll.scrollTo(0, 0));
        });
        Clicks.sound(b);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 10);
        b.setLayoutParams(params);
        return b;
    }

    /** Back to the sections, then the section's name as the heading of what follows. */
    private void sectionHeader() {
        String back = getString(R.string.back_short);
        Button b = Ui.button(this, palette, "\u2190  " + back, 0, false);
        b.setContentDescription(back);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 10));
        b.setOnClickListener(v -> {
            inSection = false;
            openFolder = null;
            rebuildListSafely();
            if (listScroll != null) listScroll.post(() -> listScroll.scrollTo(0, 0));
        });
        Clicks.sound(b);
        if (sectionBar != null) {
            sectionBar.removeAllViews();
            sectionBar.addView(b, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            sectionBar.setVisibility(View.VISIBLE);
        }
        listColumn.addView(subHeading(tab == TAB_MANTRAS ? getString(R.string.tab_mantras)
                : tab == TAB_SANDHYA ? getString(R.string.sandhya_section)
                : tab == TAB_PARAYANAM ? getString(R.string.parayanam_tab)
                : getString(R.string.vedas_section)));
    }

    private void buildMantraList(String lang) {
        final String chosenId = prefs.mantraId();
        Map<String, List<MantraStore.Mantra>> grouped;
        try {
            grouped = mantras.byDeity();
        } catch (Throwable error) {
            // grouping is a convenience: if it fails, the entries are still listed
            JapaApp.writeCrash(this, Thread.currentThread(),
                    new RuntimeException("grouping failed", error));
            grouped = new java.util.LinkedHashMap<>();
            grouped.put("", mantras.all());
        }

        if (openFolder != null) {
            // inside a folder: one flat list of its entries, and nothing else
            String title;
            List<MantraStore.Mantra> rows;
            if (FOLDER_OWN.equals(openFolder)) {
                title = getString(R.string.mantra_own);
                rows = mantras.own();
            } else {
                title = getString(deityRes(openFolder));
                List<MantraStore.Mantra> found = grouped.get(openFolder);
                rows = found == null ? new java.util.ArrayList<MantraStore.Mantra>() : found;
            }
            folderHeader();
            listColumn.addView(subHeading(title));
            java.util.Map<String, Integer> seen = new java.util.HashMap<>();
            for (MantraStore.Mantra m : rows) {
                String n = rowName(entryName(m));
                Integer was = seen.get(n);
                seen.put(n, was == null ? 1 : was + 1);
            }
            for (MantraStore.Mantra m : rows) {
                boolean repeat = seen.get(rowName(entryName(m))) > 1;
                addRowSafely(m, lang, chosenId, repeat);
            }
            return;
        }

        // the folders themselves, each with the number of entries it holds
        for (Map.Entry<String, List<MantraStore.Mantra>> group : grouped.entrySet()) {
            try {
                final String key = group.getKey() == null ? "" : group.getKey();
                folderRow(getString(deityRes(key)), group.getValue().size(),
                        R.plurals.folder_mantras_count, v -> enterFolder(key));
            } catch (Throwable error) {
                JapaApp.writeCrash(this, Thread.currentThread(), error);
            }
        }

        List<MantraStore.Mantra> own = mantras.own();
        if (!own.isEmpty()) {
            folderRow(getString(R.string.mantra_own), own.size(),
                    R.plurals.folder_mantras_count, v -> enterFolder(FOLDER_OWN));
        }

    }

    /** The third list: the long recitations, one row each, opened on their own reading screen. */
    private void buildParayanamList(String lang) {
        if (parayanam == null) parayanam = new ParayanamStore(this);
        if (parayanam.isEmpty()) {
            listColumn.addView(note(getString(R.string.parayanam_tab)));
            return;
        }
        for (final ParayanamStore.Entry e : parayanam.entries) {
            entryRow(e.name(lang), null, v -> startActivity(
                    new Intent(this, ParayanamReaderActivity.class)
                            .putExtra(ParayanamReaderActivity.EXTRA_ID, e.id)));
        }
    }

    /**
     * Nitya Namam: the four day groups in the data's order, each under its own title from the file.
     * The evening carries the dusk survey and keeps its own sub-headings: a sub-heading stands
     * where its run of entries begins, and the evening entries outside every sub-heading are listed
     * in their own place, so nothing is dropped.
     */
    private void buildSandhyaList(String lang) {
        if (sandhya == null || sandhya.isEmpty()) {
            listColumn.addView(note(getString(R.string.sandhya_not_counted)));
            return;
        }

        for (SandhyaStore.Group g : sandhya.groups) {
            List<SandhyaStore.Entry> rows = readableRows(g.entryIds);
            if (rows.isEmpty()) continue;
            listColumn.addView(subHeading(g.heading(lang)));
            String openSubgroup = null;
            for (String id : g.entryIds) {
                SandhyaStore.Entry e = sandhya.byId(id);
                if (!listed(e)) continue;
                String sub = e.eveningSubgroup == null ? "" : e.eveningSubgroup;
                if (!sub.equals(openSubgroup)) {
                    openSubgroup = sub;
                    SandhyaStore.Subgroup sg = sandhya.subgroup(sub);
                    if (sg != null) listColumn.addView(subgroupHeading(sg.heading(lang)));
                }
                addSandhyaRow(e, lang, e.id, false);
            }
        }
    }

    /** The entries of a group that can actually be read, in the group's own order. */
    private List<SandhyaStore.Entry> readableRows(List<String> ids) {
        List<SandhyaStore.Entry> out = new java.util.ArrayList<>();
        if (sandhya == null || ids == null) return out;
        for (String id : ids) {
            SandhyaStore.Entry e = sandhya.byId(id);
            if (listed(e)) out.add(e);
        }
        return out;
    }

    /**
     * Whether an entry belongs in the list: something to read, not the naming record, not a text
     * whose full pages live in Recitations, and not the same words as a mantra, which is counted
     * under Mantras.
     */
    private boolean listed(SandhyaStore.Entry e) {
        if (e == null || sandhya == null) return false;
        if ("verified-but-out-of-scope".equals(e.verification)) return false;   // the naming record
        if (!sandhya.hasText(e)) return false;   // nothing to read: it stays in Sources only
        // the recitation ids are known in code, so the answer never depends on which tab was
        // opened first: these entries live in Recitations whether or not it has been opened yet
        if (ParayanamStore.IDS.contains(e.id)) return false;
        String words = flat(e.ml);
        return words.isEmpty() || !mantraWords().contains(words);
    }

    /**
     * Letters and their vowel marks only, so the same words written with different punctuation,
     * spacing or danda marks compare equal.
     */
    private static String flat(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int type = Character.getType(c);
            if (Character.isLetter(c) || type == Character.NON_SPACING_MARK
                    || type == Character.COMBINING_SPACING_MARK) {
                out.append(Character.toLowerCase(c));
            }
        }
        return out.toString();
    }

    /** Every mantra's words, flattened once, so the sandhya list can leave a repeat out. */
    private java.util.Set<String> mantraWords() {
        if (mantraWords == null) {
            mantraWords = new java.util.HashSet<>();
            try {
                for (MantraStore.Mantra m : mantras.all()) {
                    String words = flat(m.ml);
                    if (!words.isEmpty()) mantraWords.add(words);
                }
            } catch (Throwable ignored) {
                // a failure here only means a repeat may be listed; it must not empty the tab
            }
        }
        return mantraWords;
    }

    /** One sandhya row: the name alone, with the description and the record inside the entry. */
    private void addSandhyaRow(final SandhyaStore.Entry e, String lang, String entryId,
                               boolean full) {
        try {
            String name = full ? e.rowTitle(lang) : rowName(e.rowTitle(lang));
            twoColumnRow(name, getString(R.string.mark_read), v -> openSandhya(e));
        } catch (Throwable error) {
            JapaApp.writeCrash(this, Thread.currentThread(),
                    new RuntimeException("row failed: " + entryId, error));
        }
    }

    /** Opens a folder: the tab then shows that folder's entries as one flat list. */
    private void enterFolder(String key) {
        openFolder = key;
        rebuildListSafely();
    }

    /** Back to the folders of the open tab. */
    private void leaveFolder() {
        openFolder = null;
        rebuildListSafely();
    }

    /**
     * The way out of a folder: a visible arrow button at the top left, on its own row above the
     * title, so a large font grows it downward instead of over the title.
     */
    private void folderHeader() {
        String back = getString(R.string.back_short);
        Button b = Ui.button(this, palette, "\u2190  " + back, 0, false);
        b.setContentDescription(back);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 10));
        b.setOnClickListener(v -> leaveFolder());
        Clicks.sound(b);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(b, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 6);
        listColumn.addView(row, params);
    }

    /** The row label: the name alone, with a parenthetical description left inside the entry. */
    private static String rowName(String name) {
        if (name == null) return "";
        String s = name.replaceAll("\\s*\\([^()]*\\)\\s*$", "").trim();
        return s.isEmpty() ? name : s;
    }

    /** The heading a deity key is shown under. */
    private static int deityRes(String key) {
        switch (key == null ? "" : key) {
            case "shiva": return R.string.deity_shiva;
            case "vishnu": return R.string.deity_vishnu;
            case "devi": return R.string.deity_devi;
            case "ganapati": return R.string.deity_ganapati;
            case "murugan": return R.string.deity_murugan;
            case "hanuman": return R.string.deity_hanuman;
            case "surya": return R.string.deity_surya;
            case "kerala": return R.string.deity_kerala;
            default: return R.string.deity_shanti;
        }
    }

    private Button entryRow(String label, String value, View.OnClickListener click) {
        Button b = Ui.button(this, palette,
                value == null || value.isEmpty() ? label : label + ": " + value, 0, false);
        b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        b.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        b.setOnClickListener(click);
        Clicks.sound(b);
        b.setMinHeight(ViewGroup.LayoutParams.WRAP_CONTENT);
        placeRow(b);
        return b;
    }

    /** One folder row: the folder's name, and how many entries it holds. */
    private View folderRow(String name, int count, int pluralRes, View.OnClickListener click) {
        return twoColumnRow(name,
                getResources().getQuantityString(pluralRes, count, count), click);
    }

    /**
     * A row in two columns: what the entry is on the left, what it is for on the right. A long
     * left side wraps in its own column instead of pushing the right side off the edge, at any
     * font size. The whole row is one touch target and one thing to hear.
     */
    private View twoColumnRow(String left, String right, View.OnClickListener click) {
        TextView label = new TextView(this);
        label.setText(left);
        label.setTextColor(palette.text);
        label.setTextSize(Ui.textSp(label.getContext(), 1.2143f));
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        TextView side = new TextView(this);
        side.setText(right == null ? "" : right);
        side.setTextColor(palette.muted);
        side.setTextSize(Ui.textSp(side.getContext(), 1.0714f));
        side.setGravity(Gravity.END);
        side.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (right == null || right.isEmpty()) side.setVisibility(View.GONE);

        // the marker stays on the name's line while the name fits on one line, and moves to its
        // own line under the name as soon as the name wraps, so the two can never overlap
        MarkRow row = new MarkRow(this, label, side, Ui.dp(this, 12), Ui.dp(this, 2));
        row.setBackground(Ui.buttonBackground(this, palette));
        row.setClickable(true);
        row.setFocusable(true);
        row.setMinimumHeight(Ui.dp(this, 56));
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        row.setContentDescription(right == null || right.isEmpty() ? left : left + ", " + right);
        row.setOnClickListener(click);
        Clicks.sound(row);
        return placeRow(row);
    }

    /** The row is placed here, once, and never added again by a caller. */
    private View placeRow(View b) {
        if (b.getParent() != null) {
            ((ViewGroup) b.getParent()).removeView(b);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 8);
        listColumn.addView(b, params);
        return b;
    }

    private TextView subHeading(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(palette.text);
        t.setTextSize(Ui.textSp(t.getContext(), 1.2857f));
        t.setTypeface(null, Typeface.BOLD);
        t.setAccessibilityHeading(true);
        t.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
        return t;
    }

    /** A sub-heading inside a group: smaller than the group, so the two levels read apart. */
    private TextView subgroupHeading(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(palette.muted);
        t.setTextSize(Ui.textSp(t.getContext(), 1.1429f));
        t.setTypeface(null, Typeface.BOLD);
        t.setAccessibilityHeading(true);
        t.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 2));
        return t;
    }

    private TextView note(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(palette.muted);
        t.setTextSize(Ui.textSp(t.getContext(), 1.1429f));
        t.setLineSpacing(Ui.dp(this, 3), 1f);
        t.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        return t;
    }

    private TextView heading(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(palette.text);
        t.setTextSize(Ui.textSp(t.getContext(), 1.4286f));
        t.setTypeface(null, Typeface.BOLD);
        t.setAccessibilityHeading(true);
        t.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 6));
        return t;
    }

    /** A row that fails is recorded and skipped, so the rest of the list still shows. */
    private void addRowSafely(MantraStore.Mantra m, String lang, String chosenId, boolean full) {
        try {
            addMantraRow(m, lang, chosenId, full);
        } catch (Throwable error) {
            JapaApp.writeCrash(this, Thread.currentThread(),
                    new RuntimeException("row failed: " + m.id, error));
        }
    }

    /** One mantra row: the entry itself, and what it is for in the description. */
    private void addMantraRow(final MantraStore.Mantra m, String lang, String chosenId,
                              boolean full) {
        String name = full ? entryNameFull(m) : entryName(m);
        if (m.id.equals(chosenId)) name = name + ", " + getString(R.string.chosen_mark);
        // the row carries the entry's name and what it is for; the text, the source and the
        // notes are one tap inside, on the entry's own screen
        final View b = twoColumnRow(name, getString(markRes(m)), v -> onEntry(m));
        b.setOnLongClickListener(v -> {
            if (m.custom) {
                customDialog(m);
            } else {
                speakNow(m.reading(prefs.readingLang()));
            }
            return true;
        });
    }

    /** The name of an entry: the data's own title, never the mantra text. */
    private String entryName(MantraStore.Mantra m) {
        if (m.custom) return m.dev;                 // a mantra he typed is shown as he typed it
        if ("ml".equals(prefs.lang()) && m.titleMl != null && !m.titleMl.isEmpty()) {
            return rowName(m.titleMl);
        }
        if (m.titleEn != null && !m.titleEn.isEmpty()) return rowName(m.titleEn);
        return m.readingText(prefs.lang());               // only if the data carries no title at all
    }

    /** The whole title, used when two rows in one folder would otherwise read the same. */
    private String entryNameFull(MantraStore.Mantra m) {
        if (m.custom) return m.dev;
        if ("ml".equals(prefs.lang()) && m.titleMl != null && !m.titleMl.isEmpty()) return m.titleMl;
        if (m.titleEn != null && !m.titleEn.isEmpty()) return m.titleEn;
        return m.readingText(prefs.lang());
    }

    /** What a row says the entry is for, in one short word. */
    private static int markRes(MantraStore.Mantra m) {
        if (m.countedJapa()) return R.string.mark_japa;
        if (m.both()) return R.string.mark_japa_or_read;
        if ("chant_repeated".equals(m.mode)) return R.string.mark_chant;
        return R.string.mark_read;
    }

    // ---------- the counter ----------

    private View buildCounter() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(palette.bg);

        Button back = Ui.button(this, palette, getString(R.string.back_short), 0, false);
        back.setOnClickListener(v -> showList());
        Clicks.sound(back);
        LinearLayout.LayoutParams backParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        backParams.setMargins(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), 0);
        wrap.addView(back, backParams);

        // ---- middle: empty space, so the name and the count sit nearer the middle ----
        View spacer = new View(this);
        spacer.setBackgroundColor(palette.bg);
        spacer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        wrap.addView(spacer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // the entry's name in the app's language, then the mantra itself in the reading language:
        // the row that chose it says "Om Namah Shivaya" and this says ഓം നമഃ ശിവായ, so both are here
        mantraNameLine = new TextView(this);
        mantraNameLine.setTextColor(palette.muted);
        mantraNameLine.setTextSize(Ui.textSp(mantraNameLine.getContext(), 1.1429f));
        mantraNameLine.setGravity(Gravity.CENTER);
        mantraNameLine.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), 0);
        mantraNameLine.setMaxLines(2);
        mantraNameLine.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mantraNameLine.setVisibility(View.GONE);
        wrap.addView(mantraNameLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // the entry's name only, never a number
        dhikrLine = new TextView(this);
        dhikrLine.setTextColor(palette.text);
        dhikrLine.setTextSize(Ui.textSp(dhikrLine.getContext(), 1.4286f));
        dhikrLine.setGravity(Gravity.CENTER);
        dhikrLine.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 6));
        // two lines at most, shrinking to fit: the longest counted mantra at the largest font scale
        // used to push the count button, the app's one control, off the bottom of the screen
        dhikrLine.setMaxLines(2);
        dhikrLine.setEllipsize(android.text.TextUtils.TruncateAt.END);
        dhikrLine.setAutoSizeTextTypeUniformWithConfiguration(
                Math.max(1, Math.round(Ui.textSp(this, 0.8f))),
                Math.round(Ui.textSp(this, 1.4286f)), 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        wrap.addView(dhikrLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));


        // the count itself, as text the screen reader can read; the button does not carry it
        countLine = new TextView(this);
        countLine.setTextColor(palette.text);
        countLine.setTextSize(Ui.textSp(countLine.getContext(), 3.1429f));
        countLine.setTypeface(null, Typeface.BOLD);
        countLine.setGravity(Gravity.CENTER);
        countLine.setFocusable(true);
        countPanel = Ui.panelBackground(this, palette);
        countLine.setBackground(countPanel);   // a bordered display panel
        countLine.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        countParams.setMargins(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 8));
        wrap.addView(countLine, countParams);

        View spacerBelow = new View(this);
        spacerBelow.setBackgroundColor(palette.bg);
        spacerBelow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        wrap.addView(spacerBelow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // ---- bottom: Save, the circle, Reset ----
        FrameLayout bottom = new FrameLayout(this);
        CountRow row = new CountRow(this);
        bottomRow = row;
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 8));
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        row.setCircleLimits(Ui.dp(this, 96), (int) (screenHeight * 0.30f));

        Button save = Ui.button(this, palette, getString(R.string.save), R.drawable.ic_save, true);
        save.setOnClickListener(v -> openSave());
        Clicks.sound(save);
        Button reset = Ui.button(this, palette, getString(R.string.reset), R.drawable.ic_reset, true);
        reset.setOnClickListener(v -> confirmReset());
        Clicks.sound(reset);

        circle = new CircleCountView(this);
        circle.setPalette(palette);
        circle.setAnimations(prefs.animations()
                && !Prefs.systemAnimationsOff(this));
        circle.setListener(this);

        row.addView(save);
        row.addView(circle);
        row.addView(reset);

        FrameLayout.LayoutParams rowParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.gravity = Gravity.CENTER_HORIZONTAL;
        bottom.addView(row, rowParams);
        wrap.addView(bottom, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        return wrap;
    }

    /** One cell of the bar at the foot: its name carries the position and the state. */
    private View navView(final int which, final String label) {
        final boolean selected = screen == which;

        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setFocusable(true);
        cell.setClickable(true);
        cell.setSelected(selected);
        cell.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), 0);
        cell.setMinimumHeight(Ui.dp(this, 48));      // a foot bar cell is never a sliver
        cell.setContentDescription(label
                + (selected ? ", " + getString(R.string.tab_selected) : "")
                + ", " + getString(R.string.tab_position, which + 1, 3));

        TextView text = new TextView(this);
        text.setText(label);
        text.setTextColor(selected ? palette.text : palette.muted);
        text.setSingleLine(false);
        text.setMaxLines(1);
        text.setHorizontallyScrolling(false);
        // Ui.textSp answers in sp; a pixel size needs the phone's scale applied
        text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, spToPx(Ui.textSp(this, 1.3571f)));
        text.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
        text.setGravity(Gravity.CENTER);
        text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        cell.addView(text, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        navTexts.add(text);
        navLabels.add(label);

        View underline = new View(this);
        underline.setBackgroundColor(selected ? palette.brass : 0x00000000);
        LinearLayout.LayoutParams underlineParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 3));
        underlineParams.topMargin = Ui.dp(this, 6);
        underline.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        cell.addView(underline, underlineParams);

        cell.setOnClickListener(v -> {
            if (screen == which && !counterMode) return;
            showScreen(which, true);
        });
        Clicks.sound(cell);

        cell.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return cell;
    }

    private void rebuildNav() {
        if (navBar == null) return;
        navBar.removeAllViews();
        navTexts.clear();
        navLabels.clear();
        navBar.addView(navView(SCREEN_HOME, getString(R.string.nav_home)));
        navBar.addView(navView(SCREEN_CATEGORY, getString(R.string.nav_category)));
        navBar.addView(navView(SCREEN_MORE, getString(R.string.nav_more)));
        navBar.post(this::fitNav);
    }

    /**
     * Moves to Home, Chants or More. Counting belongs to Chants, so leaving Chants while the
     * counter is up returns to its list first.
     */
    private void showScreen(int which, boolean announce) {
        boolean arriving = screen != which;
        screen = which;
        counterMode = false;
        if (which == SCREEN_CATEGORY && arriving) {
            inSection = false;
            openFolder = null;
        }
        if (homeRoot != null) homeRoot.setVisibility(which == SCREEN_HOME ? View.VISIBLE : View.GONE);
        if (moreRoot != null) moreRoot.setVisibility(which == SCREEN_MORE ? View.VISIBLE : View.GONE);
        if (listRoot != null) listRoot.setVisibility(which == SCREEN_CATEGORY ? View.VISIBLE : View.GONE);
        if (counterRoot != null) counterRoot.setVisibility(View.GONE);
        if (navBar != null) navBar.setVisibility(View.VISIBLE);
        rebuildNav();
        if (which == SCREEN_CATEGORY) {
            rebuildListSafely();
            if (listScroll != null) listScroll.post(() -> listScroll.scrollTo(0, scrollPos[tab]));
        } else if (which == SCREEN_HOME) {
            refreshHome();
        }
        if (homeLamp != null) {
            homeLamp.setRich(true);          // the lamp is always drawn; the switch governs movement only
            homeLamp.setAnimating(prefs.animations()
                    && !Prefs.systemAnimationsOff(this) && which == SCREEN_HOME);
        }
        if (announce && navBar != null) {
            navBar.post(() -> navBar.announceForAccessibility(
                    which == SCREEN_HOME ? getString(R.string.nav_home)
                            : which == SCREEN_CATEGORY ? getString(R.string.nav_category)
                            : getString(R.string.nav_more)));
        }
    }

    /**
     * Home: the app's name is in the bar at the top; this is the line for the day and its meaning.
     * The screen holds two boxes of equal height, and each text shrinks to fit its own box, so
     * nothing on this screen scrolls. Nothing that scrolls can be found part-scrolled: that is
     * what cut the first line of the line before, and the first line of the meaning after it.
     * The line sits centred in its box; the meaning starts at the top of its box, so its first
     * line is always whole, at the largest size that fits.
     */
    private View buildHome() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 12));

        updateNotice = buildUpdateNotice();
        column.addView(updateNotice, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        homeLineSp = Ui.textSp(this, 1.5714f);
        homeMeaningSp = Ui.textSp(this, 1.2143f);
        homeLine = new TextView(this);
        homeLine.setTextColor(palette.text);
        homeLine.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, homeLineSp);
        homeLine.setTypeface(null, Typeface.BOLD);
        homeLine.setGravity(Gravity.CENTER);
        homeLine.setLineSpacing(Ui.dp(this, 4), 1f);
        homeLine.setAccessibilityHeading(true);
        column.addView(homeLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        homeMeaning = new TextView(this);
        homeMeaning.setTextColor(palette.muted);
        homeMeaning.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, homeMeaningSp);
        homeMeaning.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        homeMeaning.setLineSpacing(Ui.dp(this, 4), 1f);
        LinearLayout.LayoutParams meaningParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        meaningParams.topMargin = Ui.dp(this, 10);
        column.addView(homeMeaning, meaningParams);

        // the lamp keeps the bottom of the screen at the size it was drawn, every day; the two
        // texts live in the area above it and scroll inside that area when they need more room, so
        // nothing readable ever sits on the lamp or its glow and the lamp never moves or shrinks
        FrameLayout home = new FrameLayout(this);
        homeLamp = new HomeLamp(this);
        home.addView(homeLamp, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View scrim = new View(this);
        scrim.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int bg = palette.bg;
        android.graphics.drawable.GradientDrawable shade =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{withAlpha(bg, 0.55f), withAlpha(bg, 0.45f),
                                withAlpha(bg, 0.15f), withAlpha(bg, 0f)});
        // a light scrim only: the background is dark already, so the text needs little more
        shade.setColors(new int[]{withAlpha(bg, 0.55f), withAlpha(bg, 0.45f),
                withAlpha(bg, 0.15f), withAlpha(bg, 0f)},
                new float[]{0f, 0.55f, 0.80f, 1f});
        scrim.setBackground(shade);
        home.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final ScrollView textScroll = new ScrollView(this);
        homeTextScroll = textScroll;
        textScroll.setVerticalScrollBarEnabled(false);
        textScroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        home.addView(textScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.TOP));

        // the room the lamp and its glow need, at the size the art was drawn for
        final float bandShare = HomeLamp.ART_ROOM / HomeLamp.ART_HEIGHT;
        home.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int h = v.getHeight();
            int w = v.getWidth();
            if (h <= 0 || w <= 0) return;
            int band = Math.round(HomeLamp.ART_HEIGHT * bandShare * (w / HomeLamp.ART_WIDTH));
            int most = Math.round(h * 0.55f);          // the text always keeps the larger share
            if (band > most) band = most;
            homeLamp.setArtTop(h - band);
            ViewGroup.LayoutParams params = textScroll.getLayoutParams();
            if (params.height != h - band) {
                params.height = h - band;
                textScroll.setLayoutParams(params);
            }
            fitHomeText();
        });
        return home;
    }

    /**
     * Build 39's promise, kept: the line for the day and its meaning fit above the lamp without
     * scrolling. The lamp band never moves; the two texts shrink together until they fit the room
     * above it, down to a floor, and only then does the area scroll.
     */
    private void fitHomeText() {
        if (homeTextScroll == null || homeLine == null || homeMeaning == null) return;
        int room = homeTextScroll.getHeight();
        int width = homeTextScroll.getWidth()
                - homeTextScroll.getPaddingLeft() - homeTextScroll.getPaddingRight();
        if (room <= 0 || width <= 0) return;
        View content = homeTextScroll.getChildAt(0);
        if (content == null) return;
        float line = homeLineSp;
        float meaning = homeMeaningSp;
        float floorLine = homeLineSp * 0.6f;
        float floorMeaning = homeMeaningSp * 0.6f;
        for (int pass = 0; pass < 16; pass++) {
            homeLine.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, line);
            homeMeaning.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, meaning);
            content.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int need = content.getMeasuredHeight();
            if (need <= room) break;
            if (line <= floorLine + 0.01f && meaning <= floorMeaning + 0.01f) break;
            float shrink = Math.max(0.86f, (float) room / (float) need);
            line = Math.max(floorLine, line * shrink);
            meaning = Math.max(floorMeaning, meaning * shrink);
        }
    }

    /** The same colour with a share of its alpha, for the scrim over the lamp. */
    private static int withAlpha(int colour, float share) {
        int alpha = Math.round(255f * Math.max(0f, Math.min(1f, share)));
        return (alpha << 24) | (colour & 0x00FFFFFF);
    }

    /** The line for the day, in the reading language, the same line until the day changes. */
    private void refreshHome() {
        if (homeLine == null) return;
        DailyLine line = DailyLine.today(prefs.readingLang(), mantras);
        homeLine.setText(line.text);
        homeMeaning.setText(line.meaning);
        homeMeaning.setVisibility(line.meaning.isEmpty() ? View.GONE : View.VISIBLE);
        // the pair is fitted to the room above the lamp as soon as the layout knows how much it has
        if (homeTextScroll != null) homeTextScroll.post(this::fitHomeText);
    }

    /** More: what the More list held before, now a screen of its own. */
    private View buildMore() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(palette.bg);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 16));
        column.addView(subHeading(getString(R.string.more)));
        column.addView(moreRow(getString(R.string.library), LibraryActivity.class));
        column.addView(moreRow(getString(R.string.settings), SettingsActivity.class));
        column.addView(moreRow(getString(R.string.help_title), HelpActivity.class));
        column.addView(moreRow(getString(R.string.about), AboutActivity.class));
        column.addView(shareRow());
        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    /**
     * Share sends a link to the newest build through the phone's own share sheet. The link is the
     * fixed release address, so it keeps working for every build after this one.
     */
    private View shareRow() {
        Button b = Ui.button(this, palette, getString(R.string.share_row), 0, true);
        b.setOnClickListener(v -> shareApp());
        Clicks.sound(b);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 10);
        b.setLayoutParams(params);
        return b;
    }

    private void shareApp() {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT,
                    getString(R.string.share_text, getString(R.string.app_name), SHARE_LINK));
            startActivity(Intent.createChooser(send, getString(R.string.share_chooser)));
        } catch (Throwable ignored) {
            // a phone with nothing to share to must not close the app
        }
    }

    private View moreRow(String label, final Class<?> screenClass) {
        Button b = Ui.button(this, palette, label, 0, true);
        b.setOnClickListener(v -> {
            openingChild = true;
            startActivity(new Intent(this, screenClass));
        });
        Clicks.sound(b);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 10);
        b.setLayoutParams(params);
        return b;
    }

    private void showCounter() {
        counterMode = true;
        screen = SCREEN_CATEGORY;
        if (homeRoot != null) homeRoot.setVisibility(View.GONE);
        if (moreRoot != null) moreRoot.setVisibility(View.GONE);
        // the count is its own screen: the bar at the foot steps out of its way
        if (navBar != null) navBar.setVisibility(View.GONE);
        // remembered, so Back lands on the same place in the list
        if (listScroll != null) scrollPos[tab] = listScroll.getScrollY();
        listRoot.setVisibility(View.GONE);
        counterRoot.setVisibility(View.VISIBLE);
        refreshTexts();
        if (countLine != null) countLine.requestFocus();
    }

    private void showList() {
        counterMode = false;
        screen = SCREEN_CATEGORY;
        counterRoot.setVisibility(View.GONE);
        listRoot.setVisibility(View.VISIBLE);
        if (navBar != null) navBar.setVisibility(View.VISIBLE);
        rebuildListSafely();
        listScroll.post(() -> listScroll.scrollTo(0, scrollPos[tab]));
    }

    // ---------- choosing and opening entries ----------

    /**
     * The entry the counter is counting, or null. Only a counted entry, or one used both ways and
     * chosen with Start japa, can be the counting mantra; a recited entry never is, so a recited
     * entry can never sit above the counter.
     */
    private MantraStore.Mantra countingEntry() {
        MantraStore.Mantra chosen = mantras == null ? null : mantras.chosen();
        if (chosen == null) return null;
        return (chosen.countedJapa() || chosen.both()) ? chosen : null;
    }

    /** What a tap does comes from the entry's own data flag. */
    private void onEntry(MantraStore.Mantra m) {
        if (!m.goesToCounter()) {
            startActivity(new Intent(this, MantraReadingActivity.class)
                    .putExtra(MantraReadingActivity.EXTRA_ID, m.id));
            return;
        }
        prefs.setMantraId(m.id, m.readingText(prefs.readingLang()));
        prefs.setJapaStarted(false);
        showCounter();
    }

    private void openSandhya(SandhyaStore.Entry e) {
        if (e.counted()) {
            prefs.setMantraId(e.id, e.rowTitle(prefs.lang()));
            prefs.setJapaStarted(false);
            showCounter();
            return;
        }
        startActivity(new Intent(this, SandhyaReaderActivity.class)
                .putExtra(SandhyaReaderActivity.EXTRA_ID, e.id));
    }

    private void customDialog(final MantraStore.Mantra m) {
        final String name = m.readingText(prefs.readingLang());
        String[] items = {getString(R.string.mantra_rename), getString(R.string.delete_label)};
        new AlertDialog.Builder(this)
                .setTitle(name)
                .setItems(items, (d, which) -> {
                    if (which == 0) renameDialog(m, name);
                    else deleteConfirm(m, name);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private EditText mantraField(String initial, String hint) {
        EditText input = new EditText(this);
        input.setContentDescription(hint);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setText(initial == null ? "" : initial);
        input.setHint(hint);
        input.setTextColor(palette.text);
        input.setHintTextColor(palette.muted);
        input.setTextSize(Ui.textSp(input.getContext(), 1.4286f));
        input.setSelectAllOnFocus(true);
        input.setSingleLine(false);
        input.setBackground(Ui.buttonBackground(this, palette));
        input.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        return input;
    }

    private void renameDialog(final MantraStore.Mantra m, String current) {
        final EditText input = mantraField(current, getString(R.string.mantra_add_hint));
        new AlertDialog.Builder(this)
                .setTitle(R.string.mantra_rename)
                .setView(input)
                .setPositiveButton(R.string.yes, (d, w) -> {
                    String text = input.getText().toString().trim();
                    if (text.isEmpty()) return;
                    prefs.renameCustomMantra(m.id, text);
                    rebuildList();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void deleteConfirm(final MantraStore.Mantra m, String name) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.mantra_delete_message, name))
                .setPositiveButton(R.string.yes, (d, w) -> {
                    prefs.deleteCustomMantra(m.id);
                    rebuildList();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void refreshTexts() {
        try {
            refreshTextsNow();
        } catch (Throwable error) {
            JapaApp.writeCrash(this, Thread.currentThread(), error);
        }
    }

    private void refreshTextsNow() {
        if (countLine == null || circle == null) return;
        MantraStore.Mantra chosen = countingEntry();
        String label = chosen != null ? chosen.readingText(prefs.readingLang()) : "";
        String name = prefs.activeName();
        if (label.isEmpty() && name != null && !name.isEmpty()) label = name;
        dhikrLine.setText(label);
        dhikrLine.setVisibility(label.isEmpty() ? View.GONE : View.VISIBLE);
        if (mantraNameLine != null) {
            String entryName = chosen != null ? entryNameFull(chosen).trim() : "";
            if (entryName.equals(label.trim()) || entryName.isEmpty()) entryName = "";
            mantraNameLine.setText(entryName);
            mantraNameLine.setVisibility(entryName.isEmpty() ? View.GONE : View.VISIBLE);
        }

        String countText = Numeral.format(count, prefs.numerals());
        // the number lives in the line above the buttons, not on the button
        circle.setLabel("");
        circle.setDescription(getString(R.string.count_button_desc) + " " + countText);
        circle.setMalaRing(prefs.malaRing());          // the ring is drawn whatever the switch says
        circle.setMalaProgress(count);
        countLine.setText(countText);
        countLine.setContentDescription(getString(R.string.status_short, countText));
    }

    @Override
    public void onCount() {
        // int holds up to 2,147,483,647, so many malas are safe
        final MantraStore.Mantra chosen = countingEntry();
        final boolean starting = !prefs.japaStarted();
        if (starting) prefs.setJapaStarted(true);

        count++;
        prefs.setCount(count);
        refreshTexts();
        animateCount();

        if (prefs.soundOn()) {
            feedback.sound();
        }
        if (prefs.vibrateEach()) {
            feedback.vibrate(20);
        }

        final int target = prefs.target();
        final boolean malaDone = target > 0 && count % target == 0;
        // "Speak the count" decides every word a count tap makes: off means the tap gives the
        // sound and the vibration only, and no speech at all.
        if (malaDone) {
            // the end of a mala: the bell always, and the words when speech is on
            final int malas = count / target;
            if (prefs.soundOn()) feedback.bell();
            if (prefs.vibrateEach()) feedback.vibrate(120);
            if (prefs.speakCount()) {
                speak(malas == 1 ? getString(R.string.mala_one) : getString(R.string.mala_many, malas));
            }
        } else if (starting && chosen != null && prefs.speakCount()) {
            // japa starts: the mantra itself is spoken first, then counting carries on
            speak(chosen.readingText(prefs.readingLang()));
        } else if (prefs.speakCount()) {
            speak(Numeral.format(count, prefs.numerals()));
        }
    }

    private void animateCount() {
        if (countLine == null || !prefs.animations()
                || Prefs.systemAnimationsOff(this)) return;
        countLine.animate().cancel();
        countLine.setAlpha(0.35f);
        countLine.setTranslationY(Ui.dp(this, 6));
        countLine.animate().alpha(1f).translationY(0f).setDuration(150).start();
        if (countPanel == null) return;
        ValueAnimator pulse = ValueAnimator.ofFloat(0f, 1f);
        pulse.setDuration(180);
        pulse.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            float t = f <= 0.5f ? f * 2f : (1f - f) * 2f;
            countPanel.setStroke(Ui.dp(this, 2), blend(palette.brass, palette.focus, t));
            countLine.invalidate();
        });
        pulse.start();
    }

    private int blend(int from, int to, float t) {
        return Color.rgb(
                (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * t),
                (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * t),
                (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t));
    }

    @Override
    public void onReadCount() {
        speak(getString(R.string.status_short, Numeral.format(count, prefs.numerals())));
    }

    /** The single speech path: the app's own engine, on every press. */
    private void speak(String text) {
        boolean spoken = false;
        try {
            spoken = tts.speak(text);
        } catch (Throwable ignored) { }
        if (!spoken && tts.unusable()) {
            try {
                circle.announceForAccessibility(text);
            } catch (Throwable ignored) { }
        }
    }

    /** Speech for something that is not a count, on the list as well as the counter. */
    private void speakNow(String text) {
        try {
            tts.speak(text);
        } catch (Throwable ignored) { }
    }

    private void openSave() {
        if (count == 0) {
            speak(getString(R.string.nothing_to_save));
            return;
        }
        openingChild = true;
        Intent intent = new Intent(this, SaveActivity.class);
        intent.putExtra(SaveActivity.EXTRA_COUNT, count);
        String name = prefs.activeName();
        if (name == null || name.isEmpty()) name = prefs.lastName();
        if (name == null || name.isEmpty()) name = prefs.nextName(this);
        intent.putExtra(SaveActivity.EXTRA_NAME, name);
        startActivityForResult(intent, REQUEST_SAVE);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == REQUEST_SAVE && result == RESULT_OK && data != null) {
            String name = data.getStringExtra(SaveActivity.EXTRA_NAME);
            if (name == null || name.trim().isEmpty()) name = getString(R.string.dhikr_name);
            MantraStore.Mantra chosen = countingEntry();
            prefs.saveRecord(prefs.activeId(), name.trim(), count,
                    chosen == null ? null : chosen.readingText(prefs.readingLang()));
            prefs.clearActive();
            count = 0;
            prefs.setCount(0);
            refreshTexts();
            speak(getString(R.string.saved, name.trim()));
        }
    }

    private void confirmReset() {
        if (count == 0) {
            speak(Numeral.format(0, prefs.numerals()));
            return;
        }
        dialogShowing = true;
        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_title)
                .setMessage(getString(R.string.reset_message, Numeral.format(count, prefs.numerals())))
                .setPositiveButton(R.string.yes, (d, w) -> {
                    count = 0;
                    prefs.setCount(0);
                    prefs.setJapaStarted(false);
                    refreshTexts();
                    speak(Numeral.format(0, prefs.numerals()));
                })
                .setNegativeButton(R.string.no, null)
                .setOnDismissListener(d -> dialogShowing = false)
                .show();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            // the volume keys count only where counting happens; everywhere else they are the
            // phone's own volume keys, so they must not be swallowed here
            if (!counterMode) return super.onKeyDown(keyCode, event);
            if (event.getRepeatCount() == 0 && !dialogShowing) onCount();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    /** Puts a running count into the library so it is never lost when the app is left. */
    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("openFolder", openFolder);
        out.putBoolean("counterMode", counterMode);
        out.putInt("tab", tab);
        out.putInt("screen", screen);
        out.putBoolean("inSection", inSection);
        out.putInt("scroll", scrollPos[tab]);
    }

    private void autosave() {
        if (count <= 0) return;
        String id = prefs.activeId();
        String name = prefs.activeName();
        if (name == null || name.isEmpty()) {
            name = prefs.nextName(this);
            if (id == null) id = String.valueOf(System.currentTimeMillis());
            prefs.setActive(id, name);
        }
        if (id == null) {
            id = String.valueOf(System.currentTimeMillis());
            prefs.setActive(id, name);
        }
        prefs.saveRecord(id, name, count);
    }

    @Override
    public void onBackPressed() {
        if (counterMode) {
            showList();
            return;
        }
        if (openFolder != null) {
            leaveFolder();
            return;
        }
        if (screen == SCREEN_CATEGORY && inSection) {
            inSection = false;
            rebuildListSafely();
            if (listScroll != null) listScroll.post(() -> listScroll.scrollTo(0, 0));
            return;
        }
        if (screen != SCREEN_HOME) {
            showScreen(SCREEN_HOME, true);
            return;
        }
        autosave();
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // the flame stops the moment the app leaves the screen, so it never burns in the background
        if (homeLamp != null) homeLamp.setAnimating(false);
        if (isFinishing()) autosave();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!openingChild && !isChangingConfigurations()) autosave();
    }

    @Override
    protected void onResume() {
        super.onResume();
        openingChild = false;
        // the count may have been changed outside this screen, by Library Continue or Restore
        count = prefs.count();
        if (circle != null) refreshTextsNow();
        if (homeLamp != null) {
            homeLamp.setRich(true);          // the lamp is always drawn; the switch governs movement only
            homeLamp.setAnimating(prefs.animations()
                    && !Prefs.systemAnimationsOff(this) && screen == SCREEN_HOME && !counterMode);
        }
        if (!prefs.lang().equals(shownLang) || !prefs.readingLang().equals(shownReading)
                || !prefs.numerals().equals(shownNumerals)) {
            // rebuilt on the next frame, never in the middle of a resume
            getWindow().getDecorView().post(this::recreate);
            return;
        }
        String engine = prefs.engine();
        String voice = prefs.voiceName();
        boolean langChanged = !prefs.speechLang().equals(shownSpeechLang);
        if (langChanged) shownSpeechLang = prefs.speechLang();
        boolean engineChanged = (engine == null ? ttsEngine != null : !engine.equals(ttsEngine));
        boolean voiceChanged = (voice == null ? ttsVoice != null : !voice.equals(ttsVoice));
        if (langChanged) {
            ttsEngine = engine;
            ttsVoice = voice;
            tts.restart();
        } else if (engineChanged) {
            ttsEngine = engine;
            ttsVoice = voice;
            tts.restart();
        } else if (voiceChanged) {
            ttsVoice = voice;
            tts.restart();
        }
        refreshTexts();
        applyWindow();
        applyAnimations();
        // a build can be published while the app sits open or in the background: ask again once the
        // last answer is fifteen minutes old (the first check of a run is made by load())
        if (updateNoticeChecked) startUpdateCheck();
    }

    /** The Animations switch is read every time this screen comes back, so turning it off stops the movement. */
    private void applyAnimations() {
        // the artwork is always drawn; the movement runs only when the Animations switch is on and
        // the phone's Remove animations setting is not on
        boolean on = prefs.animations() && !Prefs.systemAnimationsOff(this);
        if (circle != null) {
            circle.setGraphics(prefs.animations());
            circle.setAnimations(on);
        }
        if (homeLamp != null) {
            homeLamp.setRich(true);          // the lamp is always drawn; the switch governs movement only
            homeLamp.setAnimating(on && screen == SCREEN_HOME && !counterMode);
        }
        if (!on && countLine != null) {
            countLine.animate().cancel();
            countLine.setAlpha(1f);
            countLine.setTranslationY(0f);
            if (countPanel != null) {
                countPanel.setStroke(Ui.dp(this, 2), palette.brass);
                countLine.invalidate();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (feedback != null) feedback.release();
        if (tts != null) tts.shutdown();
    }
}
