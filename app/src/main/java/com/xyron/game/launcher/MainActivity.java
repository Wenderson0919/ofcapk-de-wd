package com.xyron.game.launcher;

import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

import com.xyron.game.R;
import com.xyron.game.BuildConfig;
import com.xyron.game.launcher.data.Config;
import com.xyron.game.launcher.fragments.HomeFragment;
import com.xyron.game.launcher.fragments.ServersFragment;
import com.xyron.game.launcher.fragments.SettingsFragment;
import com.xyron.game.launcher.util.ButtonAnimator;
import com.xyron.game.launcher.util.ConfigValidator;
import com.xyron.game.launcher.util.GameDataVerifier;
import com.xyron.game.launcher.util.HostShellEngine;
import com.xyron.game.launcher.util.SampQueryApi;
import com.xyron.game.launcher.util.SAMPServerInfo;
import com.xyron.game.launcher.util.ServerConfigManager;
import com.xyron.game.launcher.util.ViewPagerWithoutSwipe;
import com.xyron.game.main.SAMP;

import org.ini4j.Wini;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends SampActivity {
    public static final int TAB_HOME = 0;
    public static final int TAB_SERVERS = 1;
    public static final int TAB_SETTINGS = 2;

    public int[] tabImages = {
            R.drawable.ic_home_off,
            R.drawable.ic_servers_off,
            R.drawable.ic_host_off,
            R.drawable.ic_files_off,
            R.drawable.ic_editor_off,
            R.drawable.ic_tools_off,
            R.drawable.ic_shop_off,
            R.drawable.ic_settings_off,
            R.drawable.ic_credits_off
    };

    public int[] tabSelectedImages = {
            R.drawable.ic_home_on,
            R.drawable.ic_servers_on,
            R.drawable.ic_host_on,
            R.drawable.ic_files_on,
            R.drawable.ic_editor_on,
            R.drawable.ic_tools_on,
            R.drawable.ic_shop_on,
            R.drawable.ic_settings_on,
            R.drawable.ic_credits_on
    };

    public static ArrayList<SAMPServerInfo> mServersFavouriteList = new ArrayList<>();

    boolean bAdsInitialized = false;
    int online;
    public int theme;
    private ViewPagerWithoutSwipe pager;
    private volatile boolean launchInProgress;
    private int[] activeTabs;

    public int getOnline() {
        return online;
    }

    public void setOnline(int online) {
        this.online = online;
    }

    public void startGta() {
        if (launchInProgress) {
            return;
        }

        launchInProgress = true;
        setLaunchControlsEnabled(false);

        new Thread(() -> {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            LaunchPreparation preparation = prepareGameLaunch();
            runOnUiThread(() -> handleLaunchPreparation(preparation));
        }, "xyron-launch-prep").start();
    }

    private LaunchPreparation prepareGameLaunch() {
        // Forçar validação de arquivos de configuração antes de iniciar
        ConfigValidator.validateConfigFiles(getApplicationContext());

        if (!GameDataVerifier.hasRequiredGameData(getApplicationContext())) {
            return LaunchPreparation.updateRequired();
        }

        // IP FIXO: 51.68.107.75:19595
        ServerConfigManager.addOrUpdateServer(getApplicationContext(), "51.68.107.75:19595");
        ServerConfigManager.ensureSelectedServer(getApplicationContext());

        return LaunchPreparation.ready();
    }

    private void handleLaunchPreparation(LaunchPreparation preparation) {
        if (preparation == null) {
            launchInProgress = false;
            setLaunchControlsEnabled(true);
            return;
        }

        if (preparation.requiresDataUpdate) {
            Intent intent = new Intent(this, UpdateActivity.class);
            intent.putExtra("mode", UpdateActivity.UpdateMode.GameDataUpdate.name());
            startActivity(intent);
            finish();
            return;
        }

        if (preparation.launchGame) {
            launchGameActivity();
            return;
        }

        launchInProgress = false;
        setLaunchControlsEnabled(true);
        if (preparation.message != null && !preparation.message.trim().isEmpty()) {
            Toast.makeText(this, preparation.message, Toast.LENGTH_LONG).show();
        }
        if (preparation.tabToOpen >= 0) {
            openTab(preparation.tabToOpen);
        }
    }

    private void setLaunchControlsEnabled(boolean enabled) {
        View playButton = findViewById(R.id.play_button);
        if (playButton != null) {
            playButton.setEnabled(enabled);
            playButton.setAlpha(enabled ? 1.0f : 0.72f);
        }
    }

    private void launchGameActivity() {
        ServerConfigManager.ensureSelectedServer(this);
        Intent intent = new Intent(this, SAMP.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        startActivity(intent);
        overridePendingTransition(0, 0);
        finish();
    }

    private void launchInstalledGameApk() {
        ServerConfigManager.ServerOption selectedServer = ServerConfigManager.getSelectedServer(this);
        if (selectedServer == null || !selectedServer.isValid()) {
            Toast.makeText(this, "Adicione e selecione um servidor antes de abrir o game.", Toast.LENGTH_LONG).show();
            openTab(TAB_SETTINGS);
            return;
        }

        Intent intent = new Intent();
        intent.setClassName(BuildConfig.XYRON_GAME_PACKAGE, "com.xyron.game.launcher.EntryActivity");
        intent.putExtra(SAMP.EXTRA_SERVER_IP, selectedServer.host);
        intent.putExtra(SAMP.EXTRA_SERVER_PORT, selectedServer.port);

        String nickname = readConfiguredNickname();
        if (!nickname.isEmpty()) {
            intent.putExtra(SAMP.EXTRA_NICKNAME, nickname);
        }

        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Instale o APK Monarca Roleplay para entrar no servidor.", Toast.LENGTH_LONG).show();
        }
    }

    private String readConfiguredNickname() {
        if (getExternalFilesDir(null) == null) {
            return "";
        }

        File settingsFile = new File(getExternalFilesDir(null), "SAMP/settings.ini");
        if (!settingsFile.exists()) {
            return "";
        }

        try {
            Wini wini = new Wini(settingsFile);
            String nickname = wini.get("client", "name");
            return nickname == null ? "" : nickname.trim();
        } catch (IOException ignored) {
            return "";
        }
    }

    private boolean isServerReachable(ServerConfigManager.ServerOption option) {
        if (option == null || !option.isValid()) {
            return false;
        }
        SampQueryApi queryApi = new SampQueryApi(option.host, option.port, 500);
        try {
            return queryApi.isOnline();
        } finally {
            queryApi.close();
        }
    }

    private boolean shouldAllowImmediateLocalLaunch(ServerConfigManager.ServerOption option) {
        if (option == null || !option.isValid()) {
            return false;
        }

        if (!isLocalHostOption(option)) {
            return false;
        }

        return HostShellEngine.isHostReady(getApplicationContext())
                || HostShellEngine.isHostRunning(getApplicationContext())
                || HostShellEngine.isHostStarting(getApplicationContext());
    }

    private boolean isLocalHostOption(ServerConfigManager.ServerOption option) {
        if (option == null || !option.isValid()) {
            return false;
        }
        String host = option.host == null ? "" : option.host.trim();
        boolean localLoopback = "127.0.0.1".equals(host)
                || "localhost".equalsIgnoreCase(host)
                || "::1".equals(host);
        return localLoopback && option.port == 7886;
    }

    private String extractHostFailureMessage(HostShellEngine.CommandResult result) {
        if (result == null || result.output == null || result.output.trim().isEmpty()) {
            return "O host local nao respondeu agora. Abra a aba Host para revisar a base e tentar de novo.";
        }

        String message = result.output.trim();
        int lineBreak = message.indexOf('\n');
        if (lineBreak > 0) {
            message = message.substring(0, lineBreak).trim();
        }
        return message;
    }

    private static final class LaunchPreparation {
        final boolean launchGame;
        final boolean requiresDataUpdate;
        final String message;
        final int tabToOpen;

        private LaunchPreparation(boolean launchGame,
                                  boolean requiresDataUpdate,
                                  String message,
                                  int tabToOpen) {
            this.launchGame = launchGame;
            this.requiresDataUpdate = requiresDataUpdate;
            this.message = message;
            this.tabToOpen = tabToOpen;
        }

        static LaunchPreparation ready() {
            return new LaunchPreparation(true, false, null, -1);
        }

        static LaunchPreparation updateRequired() {
            return new LaunchPreparation(false, true, null, -1);
        }

        static LaunchPreparation blocked(String message, int tabToOpen) {
            return new LaunchPreparation(false, false, message, tabToOpen);
        }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_main);

        Config.mainContext = this;
        mServersFavouriteList = new ArrayList<>();

        ConfigValidator.validateConfigFiles(this);
        ServerConfigManager.ensureSelectedServer(this);
        activeTabs = resolveActiveTabs();

        File file = new File(getExternalFilesDir(null) + "/download/update.apk");
        file.getParentFile().mkdirs();
        if (file.exists()) {
            file.delete();
        }

        boolean theme = mPref.getBoolean("theme", false);
        changeTheme(theme);

        FragmentManager fm = getSupportFragmentManager();
        ViewPagerAdapter sa = new ViewPagerAdapter(fm);
        pager = findViewById(R.id.fragment_place);
        pager.setAdapter(sa);

        // BotÃµes do menu
        ImageButton btnHome = findViewById(R.id.btn_home);
        ImageButton btnServers = findViewById(R.id.btn_servers);
        ImageButton btnHost = findViewById(R.id.btn_host);
        ImageButton btnFiles = findViewById(R.id.btn_files);
        ImageButton btnEditor = findViewById(R.id.btn_editor);
        ImageButton btnWorkbench = findViewById(R.id.btn_workbench);
        ImageButton btnDonate = findViewById(R.id.btn_donate);
        ImageButton btnSettings = findViewById(R.id.btn_settings);
        ImageButton btnCredits = findViewById(R.id.btn_credits);

        configureNavButton(btnHome);
        configureNavButton(btnServers);
        configureNavButton(btnSettings);

        configureNavShortcut(findViewById(R.id.nav_item_home), TAB_HOME);
        configureNavShortcut(findViewById(R.id.nav_item_servers), TAB_SERVERS);
        configureNavShortcut(findViewById(R.id.nav_item_settings), TAB_SETTINGS);
        View topEnterButton = findViewById(R.id.top_enter_button);
        if (topEnterButton != null) {
            topEnterButton.setOnTouchListener(new ButtonAnimator(this, topEnterButton));
            topEnterButton.setOnClickListener(v -> openTab(TAB_HOME));
        }
        applyRoleNavigation();

        btnHome.setOnClickListener(v -> {
            openTab(TAB_HOME);
        });

        btnServers.setOnClickListener(v -> {
            openTab(TAB_SERVERS);
        });

        btnSettings.setOnClickListener(v -> {
            openTab(TAB_SETTINGS);
        });

        openTab(resolveInitialTab());
    }

    public void openTab(int index) {
        int tabIndex = isTabAllowed(index) ? index : getDefaultTabForRole();
        int pagerPosition = findPagerPositionForTab(tabIndex);
        if (pagerPosition < 0) {
            return;
        }
        if (pager != null) {
            pager.setCurrentItem(pagerPosition);
        }
        updateSelectedTab(tabIndex);
    }

    public void changeTheme(boolean theme) {
        findViewById(R.id.main_layout).setBackgroundResource(R.drawable.launcher_app_background);
    }

    public class ViewPagerAdapter extends FragmentPagerAdapter {
        public ViewPagerAdapter(FragmentManager fragmentManager) {
            super(fragmentManager, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
        }

        @NonNull
        @Override
        public Fragment getItem(int position) {
            int tabIndex = activeTabs != null && position >= 0 && position < activeTabs.length
                    ? activeTabs[position]
                    : TAB_HOME;
            switch (tabIndex) {
                case TAB_HOME:
                    return new HomeFragment();
                case TAB_SERVERS:
                    return new ServersFragment();
                case TAB_SETTINGS:
                    return new SettingsFragment();
                default:
                    return new HomeFragment();
            }
        }

        @Override
        public int getCount() {
            return activeTabs == null ? 0 : activeTabs.length;
        }
    }

    public boolean isTabAllowed(int tabIndex) {
        if (activeTabs == null) {
            return true;
        }

        for (int activeTab : activeTabs) {
            if (activeTab == tabIndex) {
                return true;
            }
        }
        return false;
    }

    private int[] resolveActiveTabs() {
        return new int[] {
                TAB_HOME,
                TAB_SERVERS,
                TAB_SETTINGS
        };
    }

    private int resolveInitialTab() {
        int requestedTab = getIntent().getIntExtra(EntryActivity.EXTRA_INITIAL_TAB, getDefaultTabForRole());
        return isTabAllowed(requestedTab) ? requestedTab : getDefaultTabForRole();
    }

    private int getDefaultTabForRole() {
        return TAB_HOME;
    }

    private int findPagerPositionForTab(int tabIndex) {
        if (activeTabs == null) {
            return -1;
        }

        for (int i = 0; i < activeTabs.length; i++) {
            if (activeTabs[i] == tabIndex) {
                return i;
            }
        }
        return -1;
    }

    private void applyRoleNavigation() {
        int[] tabs = {
                TAB_HOME,
                TAB_SERVERS,
                TAB_SETTINGS
        };

        int[] items = {
                R.id.nav_item_home,
                R.id.nav_item_servers,
                R.id.nav_item_settings
        };

        for (int i = 0; i < tabs.length; i++) {
            View item = findViewById(items[i]);
            if (item != null) {
                item.setVisibility(isTabAllowed(tabs[i]) ? View.VISIBLE : View.GONE);
            }
        }
    }

    private boolean isLauncherRole() {
        return "launcher".equals(BuildConfig.XYRON_APK_ROLE);
    }

    private boolean isToolsRole() {
        return "tools".equals(BuildConfig.XYRON_APK_ROLE);
    }

    private void updateSelectedTab(int selected) {
        int[] allItems = {
                R.id.nav_item_home,
                R.id.nav_item_servers,
                R.id.nav_item_host,
                R.id.nav_item_files,
                R.id.nav_item_editor,
                R.id.nav_item_workbench,
                R.id.nav_item_donate,
                R.id.nav_item_settings,
                R.id.nav_item_credits
        };

        // Esconder todos primeiro
        for (int id : allItems) {
            View v = findViewById(id);
            if (v != null) v.setVisibility(View.GONE);
        }

        int[] activeButtons = {
                R.id.btn_home,
                R.id.btn_servers,
                R.id.btn_settings
        };

        int[] activeItems = {
                R.id.nav_item_home,
                R.id.nav_item_servers,
                R.id.nav_item_settings
        };

        int[] activeLabels = {
                R.id.nav_label_home,
                R.id.nav_label_servers,
                R.id.nav_label_settings
        };

        int[] activeTabIndexes = {
                TAB_HOME,
                TAB_SERVERS,
                TAB_SETTINGS
        };

        int[] activeIconsOff = {
                R.drawable.ic_home_off,
                R.drawable.ic_servers_off,
                R.drawable.ic_settings_off
        };

        int[] activeIconsOn = {
                R.drawable.ic_home_on,
                R.drawable.ic_servers_on,
                R.drawable.ic_settings_on
        };

        int activeLabelColor = getResources().getColor(R.color.launcher_accent_blue);
        int inactiveLabelColor = getResources().getColor(R.color.launcher_text_muted);

        for (int i = 0; i < activeButtons.length; i++) {
            ImageButton btn = findViewById(activeButtons[i]);
            if (btn == null) continue;

            boolean isActive = activeTabIndexes[i] == selected;
            View item = findViewById(activeItems[i]);
            if (item != null) {
                item.setVisibility(View.VISIBLE);
                item.setAlpha(isActive ? 1.0f : 0.82f);
                item.setBackgroundResource(isActive
                        ? R.drawable.maresia_nav_item_active_clean
                        : R.drawable.maresia_nav_item_idle_clean);
            }

            btn.setImageResource(isActive ? activeIconsOn[i] : activeIconsOff[i]);
            btn.setBackgroundResource(android.R.color.transparent);
            btn.setAlpha(0.0f);

            TextView label = findViewById(activeLabels[i]);
            if (label != null) {
                label.setTextColor(isActive ? activeLabelColor : inactiveLabelColor);
            }
        }
    }

    private void configureNavButton(ImageButton button) {
        if (button == null) {
            return;
        }
        button.setOnTouchListener(new ButtonAnimator(this, button));
    }

    private void configureNavShortcut(View shortcut, int tabIndex) {
        if (shortcut == null) {
            return;
        }
        shortcut.setOnTouchListener(new ButtonAnimator(this, shortcut));
        shortcut.setOnClickListener(v -> openTab(tabIndex));
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
    }
}
