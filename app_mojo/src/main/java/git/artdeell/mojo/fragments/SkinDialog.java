package git.artdeell.mojo.fragments;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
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

    private ActivityResultLauncher<String> pickSkin;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        pickSkin = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) saveSkin(uri);
                });
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        File skin = new File(requireContext().getFilesDir(), "skins/skin.png");

        return new AlertDialog.Builder(requireContext())
                .setTitle("Skin")
                .setMessage(skin.exists()
                        ? "Skin sudah dipilih."
                        : "Belum ada skin yang dipilih.")
                .setPositiveButton("Import Foto", (d, w) -> pickSkin.launch("image/png"))
                .setNegativeButton("Tutup", null)
                .create();
    }

    private void saveSkin(Uri uri) {
        try (InputStream in = requireContext().getContentResolver().openInputStream(uri)) {
            Bitmap bitmap = BitmapFactory.decodeStream(in);

            if (bitmap == null || bitmap.getWidth() != 64 ||
                    (bitmap.getHeight() != 64 && bitmap.getHeight() != 32)) {
                Toast.makeText(requireContext(),
                        "Skin harus PNG 64x64", Toast.LENGTH_LONG).show();
                return;
            }

            File folder = new File(requireContext().getFilesDir(), "skins");
            if (!folder.exists()) folder.mkdirs();

            try (FileOutputStream out =
                         new FileOutputStream(new File(folder, "skin.png"))) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            }

            Toast.makeText(requireContext(),
                    "Skin berhasil diimport", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(requireContext(),
                    "Gagal import skin: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}
