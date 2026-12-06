package com.xyron.game.launcher.util;

import android.content.Context;
import android.os.Build;
import android.os.Environment;

import java.io.File;

@SuppressWarnings("SpellCheckingInspection")
public final class GameDataVerifier {
    private static final String[] REQUIRED_DIRECTORIES = new String[] {
            "anim",
            "audio",
            "data",
            "models",
            "texdb"
    };

    private static final String[] REQUIRED_FILES = new String[] {
            "SAMP/main.scm",
            "models/MINFO.BIN",
            "texdb/SAMPCOL.img",
            "texdb/gta3.img",
            "texdb/gta_int.img",
            "texdb/player.img",
            "texdb/samp.img",
            "texdb/gta3/gta3.txt",
            "texdb/gta_int/gta_int.txt",
            "texdb/menu/menu.txt",
            "texdb/mobile/mobile.txt",
            "texdb/player/player.txt",
            "texdb/samp/samp.txt",
            "texdb/txd/txd.txt"
    };

    private GameDataVerifier() {
    }

    public static boolean hasRequiredGameData(Context context) {
        File externalFilesDir = getGameDataDirectory(context);
        if (externalFilesDir == null) {
            return false;
        }

        for (String relativePath : REQUIRED_DIRECTORIES) {
            File directory = new File(externalFilesDir, relativePath);
            if (!directory.exists() || !directory.isDirectory()) {
                return false;
            }
        }

        for (String relativePath : REQUIRED_FILES) {
            if (!hasNonEmptyFile(externalFilesDir, relativePath)) {
                return false;
            }
        }

        return hasTextureSet(externalFilesDir, "texdb/gta3/gta3")
                && hasTextureSet(externalFilesDir, "texdb/gta_int/gta_int")
                && hasTextureSet(externalFilesDir, "texdb/menu/menu")
                && hasTextureSet(externalFilesDir, "texdb/mobile/mobile")
                && hasTextureSet(externalFilesDir, "texdb/samp/samp")
                && hasTextureSet(externalFilesDir, "texdb/txd/txd")
                && hasNonEmptyFile(externalFilesDir, "texdb/player/player.pvr.dat")
                && hasNonEmptyFile(externalFilesDir, "texdb/player/player.pvr.tmb")
                && hasNonEmptyFile(externalFilesDir, "texdb/player/player.pvr.toc");
    }

    private static File getGameDataDirectory(Context context) {
        if (Build.VERSION.SDK_INT >= 8) {
            File dir = context.getExternalFilesDir(null);
            if (dir != null) {
                return dir;
            }
        }
        File storage = Environment.getExternalStorageDirectory();
        if (storage == null) {
            return null;
        }
        return new File(storage, "Android/data/" + context.getPackageName() + "/files");
    }

    private static boolean hasTextureSet(File baseDirectory, String basePath) {
        return hasTextureSet(baseDirectory, basePath, "dxt")
                || hasTextureSet(baseDirectory, basePath, "etc")
                || hasTextureSet(baseDirectory, basePath, "pvr");
    }

    private static boolean hasTextureSet(File baseDirectory, String basePath, String format) {
        return hasNonEmptyFile(baseDirectory, basePath + "." + format + ".dat")
                && hasNonEmptyFile(baseDirectory, basePath + "." + format + ".tmb")
                && hasNonEmptyFile(baseDirectory, basePath + "." + format + ".toc");
    }

    private static boolean hasNonEmptyFile(File baseDirectory, String relativePath) {
        File file = new File(baseDirectory, relativePath);
        return file.exists() && file.isFile() && file.length() > 0L;
    }
}
