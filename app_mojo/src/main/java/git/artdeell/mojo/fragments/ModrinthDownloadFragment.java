package git.artdeell.mojo.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class ModrinthDownloadFragment extends Fragment {
    private String type = "mod";
    private final List<String> titles = new ArrayList<>();
    private final List<String> slugs = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private EditText searchBox;

    public static ModrinthDownloadFragment newInstance(String type) {
        ModrinthDownloadFragment f = new ModrinthDownloadFragment();
        Bundle b = new Bundle();
        b.putString("type", type);
        f.setArguments(b);
        return f;
    }

    @Nullable @Override
    public View onCreateView(@NonNull android.view.LayoutInflater inflater,
            @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        if (getArguments() != null) type = getArguments().getString("type", "mod");
             LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
                root.setBackgroundColor(0xFF121212);
        root.setClickable(true);
        LinearLayout row = new LinearLayout(requireContext());
        searchBox = new EditText(requireContext());
        searchBox.setHint(type.equals("mod") ? "Cari mods..." : "Cari resourcepacks...");
        searchBox.setSingleLine(true);
        row.addView(searchBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button btn = new Button(requireContext());
        btn.setText("Cari");
        btn.setOnClickListener(v -> search(searchBox.getText().toString()));
        row.addView(btn);
        root.addView(row);
        ListView list = new ListView(requireContext());
        adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, titles);
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, id) -> confirm(pos));
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        search("");
        return root;
    }

    private void search(String q) {
        new Thread(() -> {
            try {
                                String facets = URLEncoder.encode(
                        type.equals("mod")
                        ? "[[\"project_type:mod\"],[\"versions:1.21.11\"],[\"categories:fabric\"]]"
                        : "[[\"project_type:" + type + "\"],[\"versions:1.21.11\"]]",
                        "UTF-8");
                    
                JSONObject json = new JSONObject(httpGet(
                        "https://api.modrinth.com/v2/search?limit=30&facets=" + facets
                        + "&query=" + URLEncoder.encode(q, "UTF-8")));
                JSONArray hits = json.getJSONArray("hits");
                List<String> t = new ArrayList<>(), s = new ArrayList<>();
                for (int i = 0; i < hits.length(); i++) {
                    JSONObject h = hits.getJSONObject(i);
                    t.add(h.getString("title") + "\n" + h.optString("description"));
                    s.add(h.getString("slug"));
                }
                requireActivity().runOnUiThread(() -> {
                    titles.clear(); titles.addAll(t);
                    slugs.clear(); slugs.addAll(s);
                    adapter.notifyDataSetChanged();
                });
            } catch (Exception e) { toast("Gagal load: " + e.getMessage()); }
        }).start();
    }

    private void confirm(int pos) {
        new AlertDialog.Builder(requireContext())
                .setTitle(titles.get(pos).split("\n")[0])
                .setMessage("Download versi terbaru?")
                .setPositiveButton("Download", (d, w) -> download(slugs.get(pos)))
                .setNegativeButton("Batal", null).show();
    }
        private void download(String slug) {
        toast("Downloading...");
        new Thread(() -> {
            try {
                JSONArray versions = new JSONArray(httpGet(
                        "https://api.modrinth.com/v2/project/" + slug + "/version"));
                                JSONObject version = null;
                for (int i = 0; i < versions.length(); i++) {
                    JSONObject v = versions.getJSONObject(i);
                    if (v.getJSONArray("game_versions").toString().contains("\"1.21.11\"")
                            && (!type.equals("mod")
                            || v.getJSONArray("loaders").toString().contains("\"fabric\""))) {
                        version = v;
                        break;
                    }
                }
                if (version == null) throw new Exception("Tidak ada versi 1.21.11 Fabric");
                JSONObject file = version.getJSONArray("files").getJSONObject(0);
                File dir = new File(gameDir(),
                        type.equals("mod") ? "mods" : "resourcepacks");
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, file.getString("filename"));
                HttpURLConnection c = (HttpURLConnection)
                        new URL(file.getString("url")).openConnection();
                c.setRequestProperty("User-Agent", "MojoLauncher-Download");
                try (InputStream in = c.getInputStream();
                     FileOutputStream fos = new FileOutputStream(out)) {
                    byte[] buf = new byte[8192]; int n;
                    while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                }
                toast("Selesai: " + out.getName());
            } catch (Exception e) { toast("Gagal: " + e.getMessage()); }
        }).start();
        }
        private File gameDir() {
        try {
              Object inst = Class.forName("git.artdeell.mojo.instances.Instances").getMethod("loadSelectedInstance").invoke(null);
                    
            if (inst != null) {
                for (String name : new String[]{"getGameDirectory","getGameDir",
                        "getDirectory","getPath"}) {
                    try {
                        Object r = inst.getClass().getMethod(name).invoke(inst);
                        if (r instanceof File) return (File) r;
                        if (r instanceof String) return new File((String) r);
                    } catch (Exception ignored) {}
                }
                for (String name : new String[]{"mInstanceRoot","instanceRoot","root"}) {
                    try {
                        Field f = inst.getClass().getDeclaredField(name);
                        f.setAccessible(true);
                        Object r = f.get(inst);
                        if (r instanceof File) return new File((File) r, ".minecraft");
                        if (r instanceof String) return new File((String) r, ".minecraft");
                    } catch (Exception ignored) {}
                }
            }
        } catch (Exception ignored) {}
        return new File(requireContext().getExternalFilesDir(null), ".minecraft");
    }

    private String httpGet(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestProperty("User-Agent", "MojoLauncher-Download");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(c.getInputStream()))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    private void toast(String msg) {
        if (getActivity() != null) requireActivity().runOnUiThread(() ->
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show());
    }
}
    
