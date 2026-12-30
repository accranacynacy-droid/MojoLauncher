package net.kdt.pojavlaunch.skin;

import android.app.*;
import android.content.Context;
import android.widget.*;
import java.io.File;

public class WardrobeDialog {

    public interface Callback {
        void pickFile(boolean isCape);   // launcher buka file picker
        void pickMicrosoftCape();        // khusus Microsoft
        void onDone(String msg);
        void onError(String msg);
    }

    // Tombol gantungan baju buat ditaruh di tiap baris akun
    public static ImageButton makeButton(Context ctx, Runnable onClick) {
        ImageButton btn = new ImageButton(ctx);
        btn.setImageResource(android.R.drawable.ic_menu_gallery);
        btn.setBackgroundResource(android.R.drawable.list_selector_background);
        btn.setContentDescription("Wardrobe");
        btn.setOnClickListener(v -> onClick.run());
        return btn;
    }

    // Menu wardrobe-nya
    public static void show(Activity act, String username,
                            SkinManager.Type type, String token, String uuid,
                            Callback cb) {
        String[] items = (type == SkinManager.Type.MICROSOFT)
            ? new String[]{"👕  Ganti Skin", "🧥  Ganti Cape", "🚫  Lepas Cape"}
            : new String[]{"👕  Ganti Skin", "🧥  Ganti Cape", "🚫  Lepas Cape"};

        new AlertDialog.Builder(act)
            .setTitle("Wardrobe — " + username)
            .setItems(items, (d, which) -> {
                if (which == 0) cb.pickFile(false);
                else if (which == 1) {
                    if (type == SkinManager.Type.MICROSOFT) cb.pickMicrosoftCape();
                    else cb.pickFile(true);
                } else {
                    runAsync(act, cb, () ->
                        SkinManager.removeCape(type, token, uuid), "Cape dilepas");
                }
            })
            .setNegativeButton("Tutup", null)
            .show();
    }

    // Dipanggil setelah user milih file PNG dari picker
    public static void onFilePicked(Activity act, SkinManager.Type type,
                                    String token, String uuid,
                                    File png, boolean isCape, Callback cb) {
        if (isCape) {
            runAsync(act, cb, () ->
                SkinManager.uploadCape(type, token, uuid, png), "Cape diganti");
            return;
        }
        // Skin: tanya model dulu, kayak Zalith
        new AlertDialog.Builder(act)
            .setTitle("Model skin")
            .setItems(new String[]{"Classic (lengan lebar)",
                                   "Slim (lengan ramping)"}, (d, which) ->
                runAsync(act, cb, () ->
                    SkinManager.uploadSkin(type, token, uuid, png, which == 1),
                    "Skin diganti"))
            .show();
    }

    private interface Task { void run() throws Exception; }

    private static void runAsync(Activity act, Callback cb, Task task, String ok) {
        ProgressDialog pd = ProgressDialog.show(act, null, "Mengupload...", true);
        new Thread(() -> {
            try {
                task.run();
                act.runOnUiThread(() -> { pd.dismiss(); cb.onDone(ok); });
            } catch (Exception e) {
                act.runOnUiThread(() -> { pd.dismiss(); cb.onError(e.getMessage()); });
            }
        }).start();
    }
}
