package git.artdeell.mojo.fragments;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class SkinDialog extends DialogFragment {

    private ActivityResultLauncher<String[]> pickSkin;
    private ImageView preview;
    private TextView status;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        pickSkin = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) saveSkin(uri);
                });
    }

    private File skinFile() {
        return new File(requireContext().getFilesDir(), "skins/skin.png");
    }

    private void refreshPreview() {
        File skin = skinFile();
        if (skin.exists()) {
            Bitmap bmp = BitmapFactory.decodeFile(skin.getAbsolutePath());
            preview.setImageBitmap(bmp);
            status.setText("Skin sudah dipilih.");
        } else {
            preview.setImageBitmap(null);
            status.setText("Belum ada skin yang dipilih.");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, 0);

        preview = new ImageView(requireContext());
        int size = (int) (192 * getResources().getDisplayMetrics().density);
        preview.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        layout.addView(preview);

        status = new TextView(requireContext());
        status.setGravity(Gravity.CENTER);
        layout.addView(status);

        refreshPreview();

        return new AlertDialog.Builder(requireContext())
                .setTitle("Skin")
                .setView(layout)
                .        importButton.setOnClickListener(v -> pickSkin.launch(new String[]{"image/png"}));
                .setNeutralButton("Hapus", (d, w) -> {
                    skinFile().delete();
                    Toast.makeText(requireContext(), "Skin dihapus", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Tutup", null)
                .create();
    }

    private void saveSkin(Uri uri) {
        try {
            InputStream in = requireContext().getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(in);
            if (in != null) in.close();

            if (bitmap == null || bitmap.getWidth() != 64
                    || (bitmap.getHeight() != 64 && bitmap.getHeight() != 32)) {
                Toast.makeText(requireContext(), "Skin harus PNG 64x64", Toast.LENGTH_LONG).show();
                return;
            }

            File folder = new File(requireContext().getFilesDir(), "skins");
            if (!folder.exists()) folder.mkdirs();

            File out = new File(folder, "skin.png");
            FileOutputStream fos = new FileOutputStream(out);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
                        android.content.Context ctx = requireContext();
        SkinInstaller.install(out, (ok, msg) ->
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
                    Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()));

            Toast.makeText(requireContext(), "Skin berhasil diimport", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Gagal import skin: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
