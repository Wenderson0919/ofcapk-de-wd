package com.xyron.game.main;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Build;
import android.util.Log;

/**
 * Prepara o Android para captura de voz em modo de comunicacao.
 *
 * O SampVoice desta source grava o microfone dentro da biblioteca nativa.
 * Por isso esta classe nao altera as amostras diretamente; ela configura a
 * rota e o modo de audio antes de a biblioteca abrir o microfone. Em aparelhos
 * compativeis isso ativa o caminho de comunicacao do sistema, que costuma ter
 * ganho automatico, cancelamento de eco e supressao de ruido nativos.
 */
final class VoiceAudioController {
    private static final String TAG = "MaresiaVoiceAudio";

    private final AudioManager audioManager;
    private AudioFocusRequest focusRequest;
    private int previousMode = AudioManager.MODE_NORMAL;
    private boolean previousSpeakerphone;
    private boolean previousMicMute;
    private boolean started;

    VoiceAudioController(Context context) {
        audioManager = (AudioManager) context.getApplicationContext()
                .getSystemService(Context.AUDIO_SERVICE);
    }

    synchronized void start() {
        if (started || audioManager == null) {
            return;
        }

        previousMode = audioManager.getMode();
        previousSpeakerphone = audioManager.isSpeakerphoneOn();
        previousMicMute = audioManager.isMicrophoneMute();

        try {
            audioManager.setMicrophoneMute(false);
            audioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);

            // Nao forca o alto-falante: assim o Android conserva fone com fio,
            // Bluetooth ou a saida escolhida pelo jogador.
            audioManager.setSpeakerphoneOn(previousSpeakerphone);

            if (audioManager.isBluetoothScoAvailableOffCall()) {
                audioManager.startBluetoothSco();
            }

            requestVoiceFocus();
            started = true;
            Log.i(TAG, "Modo de comunicacao ativado para o VOIP");
        } catch (RuntimeException error) {
            Log.w(TAG, "Falha ao preparar rota de VOIP", error);
        }
    }

    synchronized void refresh() {
        if (!started || audioManager == null) {
            start();
            return;
        }

        try {
            audioManager.setMicrophoneMute(false);
            if (audioManager.getMode() != AudioManager.MODE_IN_COMMUNICATION) {
                audioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
            }
        } catch (RuntimeException error) {
            Log.w(TAG, "Falha ao atualizar rota de VOIP", error);
        }
    }

    synchronized void stop() {
        if (!started || audioManager == null) {
            return;
        }

        try {
            if (audioManager.isBluetoothScoOn()) {
                audioManager.stopBluetoothSco();
                audioManager.setBluetoothScoOn(false);
            }

            abandonVoiceFocus();
            audioManager.setSpeakerphoneOn(previousSpeakerphone);
            audioManager.setMicrophoneMute(previousMicMute);
            audioManager.setMode(previousMode);
        } catch (RuntimeException error) {
            Log.w(TAG, "Falha ao restaurar rota de audio", error);
        } finally {
            started = false;
        }
    }

    private void requestVoiceFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build();

            focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attributes)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener(focusChange -> {
                        // O jogo administra o volume nativamente.
                    })
                    .build();
            audioManager.requestAudioFocus(focusRequest);
        } else {
            audioManager.requestAudioFocus(
                    focusChange -> { },
                    AudioManager.STREAM_VOICE_CALL,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            );
        }
    }

    private void abandonVoiceFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
            audioManager.abandonAudioFocusRequest(focusRequest);
            focusRequest = null;
        }
    }
}
