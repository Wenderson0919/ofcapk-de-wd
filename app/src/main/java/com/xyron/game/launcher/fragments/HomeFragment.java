package com.xyron.game.launcher.fragments;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.xyron.game.BuildConfig;
import com.xyron.game.R;
import com.xyron.game.launcher.MainActivity;
import com.xyron.game.launcher.UpdateActivity;
import com.xyron.game.launcher.util.ButtonAnimator;
import com.xyron.game.launcher.util.GameDataVerifier;
import com.xyron.game.launcher.util.SampQueryApi;
import com.xyron.game.launcher.util.ServerConfigManager;

public class HomeFragment extends Fragment {
    private static final int NEXT_STEP_PLAY = 0;
    private static final int NEXT_STEP_UPDATE_DATA = 1;
    private static final int NEXT_STEP_ADD_SERVER = 2;
    private static final int NEXT_STEP_CHOOSE_SERVER = 3;

    private static final String MARESIA_HOST = "190.2.142.84";
    private static final int MARESIA_PORT = 40105;
    private static final String MARESIA_ADDRESS = MARESIA_HOST + ":" + MARESIA_PORT;

    private View playButton;
    private TextView selectServerButton;
    private TextView selectedServerName;
    private TextView selectedServerAddress;
    private TextView selectedServerHint;
    private TextView nextStepButton;
    private TextView playersCountView;
    private TextView serverStatusView;
    private int nextStepAction = NEXT_STEP_PLAY;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_home, container, false);

        playButton = root.findViewById(R.id.play_button);
        selectServerButton = root.findViewById(R.id.select_server_button);
        selectedServerName = root.findViewById(R.id.selected_server_name);
        selectedServerAddress = root.findViewById(R.id.selected_server_address);
        selectedServerHint = root.findViewById(R.id.selected_server_hint);
        nextStepButton = root.findViewById(R.id.home_next_step_button);
        playersCountView = root.findViewById(R.id.home_players_count);
        serverStatusView = root.findViewById(R.id.home_server_status);

        if (playButton != null) {
            playButton.setOnTouchListener(new ButtonAnimator(requireContext(), playButton));
            playButton.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).startGta();
                }
            });
        }

        if (selectServerButton != null) {
            selectServerButton.setVisibility(View.GONE);
        }

        configureRulesButton(root, R.id.home_rules_button);

        // Atalhos essenciais do Monarca (redes sociais removidas da tela inicial).

        if (nextStepButton != null) {
            nextStepButton.setOnTouchListener(new ButtonAnimator(requireContext(), nextStepButton));
            nextStepButton.setOnClickListener(v -> performNextStep());
        }

        updateSelectedServer();
        View rulesShortcut = root.findViewById(R.id.home_rules_button);
        if (rulesShortcut != null && rulesShortcut.getParent() instanceof android.widget.LinearLayout) {
            android.widget.LinearLayout row = (android.widget.LinearLayout) rulesShortcut.getParent();
            TextView profiles = new TextView(requireContext());
            profiles.setText("PERFIS"); profiles.setTextColor(android.graphics.Color.WHITE); profiles.setTextSize(8);
            int pad = Math.round(8 * getResources().getDisplayMetrics().density);
            profiles.setPadding(pad, pad, pad, pad);
            profiles.setOnClickListener(v -> startActivity(new Intent(requireContext(), com.xyron.game.launcher.vertice.ProfilesActivity.class)));
            row.addView(profiles, 0);
        }
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        updateSelectedServer();
    }

    private void configureRulesButton(View root, int viewId) {
        View button = root.findViewById(viewId);
        if (button == null) {
            return;
        }

        button.setOnTouchListener(new ButtonAnimator(requireContext(), button));
        button.setOnClickListener(v -> showRulesDialog());
    }

    private void showRulesDialog() {
        Dialog dialog = new Dialog(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_maresia_rules, null, false);
        View closeButton = view.findViewById(R.id.rules_close_button);
        if (closeButton != null) {
            closeButton.setOnTouchListener(new ButtonAnimator(requireContext(), closeButton));
            closeButton.setOnClickListener(v -> dialog.dismiss());
        }
        dialog.setContentView(view);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void configureExternalButton(View root, int viewId, String url) {
        View button = root.findViewById(viewId);
        if (button == null) {
            return;
        }

        button.setOnTouchListener(new ButtonAnimator(requireContext(), button));
        button.setOnClickListener(v -> openExternal(url));
    }

    private void openExternal(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), "Nao foi possivel abrir o link.", Toast.LENGTH_SHORT).show();
        }
    }

    private void configureTabShortcut(View root, int viewId, int tabIndex) {
        View shortcut = root.findViewById(viewId);
        if (shortcut == null) {
            return;
        }

        if (getActivity() instanceof MainActivity
                && !((MainActivity) getActivity()).isTabAllowed(tabIndex)) {
            shortcut.setVisibility(View.GONE);
            return;
        }

        shortcut.setOnTouchListener(new ButtonAnimator(requireContext(), shortcut));
        shortcut.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openTab(tabIndex);
            }
        });
    }

    private void updateSelectedServer() {
        Context context = getContext();
        if (context == null || selectedServerName == null || selectedServerAddress == null || selectedServerHint == null) {
            return;
        }

        ServerConfigManager.addOrUpdateServer(context, MARESIA_ADDRESS);
        ServerConfigManager.ensureSelectedServer(context);

        boolean hasGameData = isLauncherRole() || GameDataVerifier.hasRequiredGameData(context);

        if (selectServerButton != null) {
            selectServerButton.setVisibility(View.GONE);
        }
        selectedServerName.setText("MONARCA ROLEPLAY");
        selectedServerAddress.setText("Players online: verificando...");
        selectedServerHint.setText("Cidade oficial do Monarca");
        if (playersCountView != null) playersCountView.setText("--/--");
        if (serverStatusView != null) serverStatusView.setText("CONSULTANDO");

        refreshServerStatus();
        updateReadiness(hasGameData, true, true);
    }

    private void refreshServerStatus() {
        new Thread(() -> {
            String playersText = "Offline";
            String statusText = "OFFLINE";
            String addressText = "Status indisponivel no momento";

            SampQueryApi queryApi = null;
            try {
                queryApi = new SampQueryApi(MARESIA_HOST, MARESIA_PORT, 850);
                String[] info = queryApi.getInfo();
                long ping = queryApi.measurePingMs(1);
                if (info != null && info.length >= 3) {
                    playersText = info[1] + "/" + info[2];
                    statusText = "ONLINE";
                    if (ping > 0) {
                        addressText = "Players online: " + playersText + " • Ping " + ping + "ms";
                    } else {
                        addressText = "Players online: " + playersText;
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (queryApi != null) {
                    queryApi.close();
                }
            }

            final String finalPlayersText = playersText;
            final String finalStatusText = statusText;
            final String finalAddressText = addressText;
            Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            activity.runOnUiThread(() -> {
                if (playersCountView != null) {
                    playersCountView.setText(finalPlayersText);
                }
                if (serverStatusView != null) {
                    serverStatusView.setText(finalStatusText);
                }
                if (selectedServerAddress != null) {
                    selectedServerAddress.setText(finalAddressText);
                }
            });
        }).start();
    }

    private void updateReadiness(boolean hasGameData, boolean hasServers, boolean hasSelectedServer) {
        if (nextStepButton == null) {
            return;
        }

        if (!hasGameData) {
            nextStepAction = NEXT_STEP_UPDATE_DATA;
            nextStepButton.setText("BAIXAR DADOS");
            return;
        }

        if (!hasServers) {
            nextStepAction = NEXT_STEP_ADD_SERVER;
            nextStepButton.setText("CONFIGURAR");
            return;
        }

        if (!hasSelectedServer) {
            nextStepAction = NEXT_STEP_CHOOSE_SERVER;
            nextStepButton.setText("ESCOLHER");
            return;
        }

        nextStepAction = NEXT_STEP_PLAY;
        if (isLauncherRole()) {
            nextStepButton.setText("ABRIR GAME");
        } else {
            nextStepButton.setText("ENTRAR NO RP");
        }
    }

    private void performNextStep() {
        if (!(getActivity() instanceof MainActivity)) {
            return;
        }

        MainActivity activity = (MainActivity) getActivity();
        if (nextStepAction == NEXT_STEP_UPDATE_DATA) {
            Intent intent = new Intent(requireContext(), UpdateActivity.class);
            intent.putExtra("mode", UpdateActivity.UpdateMode.GameDataUpdate.name());
            startActivity(intent);
            return;
        }

        if (nextStepAction == NEXT_STEP_ADD_SERVER) {
            activity.openTab(MainActivity.TAB_SETTINGS);
            return;
        }

        if (nextStepAction == NEXT_STEP_CHOOSE_SERVER) {
            activity.openTab(MainActivity.TAB_SERVERS);
            return;
        }

        activity.startGta();
    }

    private boolean isLauncherRole() {
        return "launcher".equals(BuildConfig.XYRON_APK_ROLE);
    }
}
