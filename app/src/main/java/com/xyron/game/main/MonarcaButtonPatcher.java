package com.xyron.game.main;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;

public final class MonarcaButtonPatcher {
    private static final String TAG = "MonarcaBtnPatcher";
    private static final String MARKER_NAME = ".monarca_btn_v2";
    private static final int TEX_DIM = 256;
    private static final int FMT_RGBA4444 = 0x8033;
    private static final String[] FORMATS = { "dxt", "etc", "pvr", "unc" };

    private MonarcaButtonPatcher() {}

    public static void apply(Context context, String baseDirectory) {
        if (context == null || baseDirectory == null || baseDirectory.isEmpty()) return;
        try {
            File texdbDir = new File(baseDirectory, "texdb");
            if (!texdbDir.exists() || !texdbDir.isDirectory()) return;

            Map<String, String> mobileMap = new HashMap<>();
            mobileMap.put("hud_circle", "monarca_buttons/hud_circle.png");
            mobileMap.put("sprint", "monarca_buttons/sprint.png");
            mobileMap.put("punch", "monarca_buttons/punch.png");
            patchDatabase(context, new File(texdbDir, "mobile"), "mobile", mobileMap);

            Map<String, String> sampMap = new HashMap<>();
            sampMap.put("voicepassive", "monarca_buttons/voicepassive.png");
            sampMap.put("voiceactive", "monarca_buttons/voiceactive.png");
            patchDatabase(context, new File(texdbDir, "samp"), "samp", sampMap);
        } catch (Throwable t) {
            Log.e(TAG, "Button patch skipped: " + t.getMessage());
        }
    }

    private static void patchDatabase(Context ctx, File dbDir, String dbName, Map<String, String> targetAssets) {
        if (!dbDir.exists() || !dbDir.isDirectory()) return;
        File txtFile = new File(dbDir, dbName + ".txt");
        if (!txtFile.exists()) return;

        File marker = new File(dbDir, MARKER_NAME);
        String sig = buildSignature(dbDir, dbName);
        if (marker.exists() && sig.equals(readSmallFile(marker))) {
            return;
        }

        Map<String, Integer> indices = parseTxtIndices(txtFile, targetAssets);
        if (indices.isEmpty()) return;

        Map<String, byte[]> rgba4444Cache = new HashMap<>();
        for (Map.Entry<String, Integer> entry : indices.entrySet()) {
            String assetPath = targetAssets.get(entry.getKey());
            byte[] pixels = loadRgba4444(ctx, assetPath);
            if (pixels != null) {
                rgba4444Cache.put(entry.getKey(), pixels);
            }
        }
        if (rgba4444Cache.isEmpty()) return;

        boolean patchedAny = false;
        for (String fmt : FORMATS) {
            File tocFile = new File(dbDir, dbName + "." + fmt + ".toc");
            File datFile = new File(dbDir, dbName + "." + fmt + ".dat");
            if (!tocFile.exists() || !datFile.exists()) continue;
            if (patchFormat(tocFile, datFile, indices, rgba4444Cache)) {
                patchedAny = true;
                Log.i(TAG, "Patched " + dbName + "." + fmt);
            }
        }

        if (patchedAny) {
            writeSmallFile(marker, buildSignature(dbDir, dbName));
        }
    }

    private static boolean patchFormat(File tocFile, File datFile,
                                       Map<String, Integer> indices,
                                       Map<String, byte[]> rgba4444Cache) {
        try {
            long tocLen = tocFile.length();
            if (tocLen < 8 || (tocLen % 4) != 0) return false;
            int count = (int) (tocLen / 4);

            byte[] tocBytes = new byte[(int) tocLen];
            try (FileInputStream fis = new FileInputStream(tocFile)) {
                int read = 0;
                while (read < tocBytes.length) {
                    int r = fis.read(tocBytes, read, tocBytes.length - read);
                    if (r < 0) return false;
                    read += r;
                }
            }

            ByteBuffer bb = ByteBuffer.wrap(tocBytes).order(ByteOrder.LITTLE_ENDIAN);
            int[] offsets = new int[count];
            for (int i = 0; i < count; i++) {
                offsets[i] = bb.getInt();
            }

            long datLen = datFile.length();
            if (datLen <= 0 || datLen > Integer.MAX_VALUE - (1024 * 1024)) return false;

            boolean changed = false;
            try (RandomAccessFile raf = new RandomAccessFile(datFile, "rw")) {
                long writePos = raf.length();
                for (Map.Entry<String, Integer> entry : indices.entrySet()) {
                    String name = entry.getKey();
                    int tocSlot = entry.getValue() + 1; // toc[0] is total dat size
                    if (tocSlot < 1 || tocSlot >= count) continue;
                    byte[] pixelBytes = rgba4444Cache.get(name);
                    if (pixelBytes == null) continue;

                    int magic = 0;
                    int oldOff = offsets[tocSlot];
                    if (oldOff >= 0 && oldOff + 2 <= datLen) {
                        raf.seek(oldOff);
                        int b0 = raf.read();
                        int b1 = raf.read();
                        if (b0 >= 0 && b1 >= 0) {
                            magic = (b0 & 0xFF) | ((b1 & 0xFF) << 8);
                        }
                    }

                    ByteBuffer hdr = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN);
                    hdr.putShort((short) magic);
                    hdr.putShort((short) FMT_RGBA4444);
                    hdr.putShort((short) TEX_DIM);
                    hdr.putShort((short) TEX_DIM); // bit 15 = 0 -> uncompressed raw RGBA4444
                    hdr.putInt(pixelBytes.length);

                    raf.seek(writePos);
                    raf.write(hdr.array());
                    raf.write(pixelBytes);

                    offsets[tocSlot] = (int) writePos;
                    writePos += 12 + pixelBytes.length;
                    changed = true;
                }

                if (changed) {
                    offsets[0] = (int) writePos;
                }
            }

            if (changed) {
                ByteBuffer outBb = ByteBuffer.allocate(count * 4).order(ByteOrder.LITTLE_ENDIAN);
                for (int i = 0; i < count; i++) {
                    outBb.putInt(offsets[i]);
                }
                try (FileOutputStream fos = new FileOutputStream(tocFile)) {
                    fos.write(outBb.array());
                }
            }
            return changed;
        } catch (Throwable t) {
            Log.e(TAG, "Failed patching " + datFile.getName() + ": " + t.getMessage());
            return false;
        }
    }

    private static Map<String, Integer> parseTxtIndices(File txtFile, Map<String, String> targets) {
        Map<String, Integer> out = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(txtFile), "ISO-8859-1"))) {
            String line;
            int idx = 0;
            while ((line = br.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.startsWith("\"")) continue;
                int endQ = trimmed.indexOf('"', 1);
                if (endQ > 1) {
                    String texName = trimmed.substring(1, endQ).toLowerCase();
                    if (targets.containsKey(texName)) {
                        out.put(texName, idx);
                    }
                }
                idx++;
            }
        } catch (Throwable t) {
            Log.e(TAG, "Failed parsing " + txtFile.getName() + ": " + t.getMessage());
        }
        return out;
    }

    private static byte[] loadRgba4444(Context ctx, String assetPath) {
        Bitmap bmp = null;
        Bitmap scaled = null;
        try (InputStream is = ctx.getAssets().open(assetPath)) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            bmp = BitmapFactory.decodeStream(is, null, opts);
            if (bmp == null) return null;
            if (bmp.getWidth() != TEX_DIM || bmp.getHeight() != TEX_DIM) {
                scaled = Bitmap.createScaledBitmap(bmp, TEX_DIM, TEX_DIM, true);
            } else {
                scaled = bmp;
            }
            int[] argb = new int[TEX_DIM * TEX_DIM];
            scaled.getPixels(argb, 0, TEX_DIM, 0, 0, TEX_DIM, TEX_DIM);
            byte[] out = new byte[TEX_DIM * TEX_DIM * 2];
            int p = 0;
            for (int i = 0; i < argb.length; i++) {
                int c = argb[i];
                int a = (c >>> 28) & 0xF;
                int r = (c >>> 20) & 0xF;
                int g = (c >>> 12) & 0xF;
                int b = (c >>> 4) & 0xF;
                int val = (r << 12) | (g << 8) | (b << 4) | a;
                out[p++] = (byte) (val & 0xFF);
                out[p++] = (byte) ((val >>> 8) & 0xFF);
            }
            return out;
        } catch (Throwable t) {
            Log.e(TAG, "Failed loading asset " + assetPath + ": " + t.getMessage());
            return null;
        } finally {
            if (scaled != null && scaled != bmp) scaled.recycle();
            if (bmp != null) bmp.recycle();
        }
    }

    private static String buildSignature(File dbDir, String dbName) {
        StringBuilder sb = new StringBuilder();
        for (String fmt : FORMATS) {
            File dat = new File(dbDir, dbName + "." + fmt + ".dat");
            if (dat.exists()) {
                sb.append(fmt).append(':').append(dat.length()).append(';');
            }
        }
        return sb.toString();
    }

    private static String readSmallFile(File f) {
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] b = new byte[(int) Math.min(f.length(), 4096)];
            int n = fis.read(b);
            return n > 0 ? new String(b, 0, n, "UTF-8").trim() : "";
        } catch (Throwable t) {
            return "";
        }
    }

    private static void writeSmallFile(File f, String content) {
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(content.getBytes("UTF-8"));
        } catch (Throwable ignored) {}
    }
}
