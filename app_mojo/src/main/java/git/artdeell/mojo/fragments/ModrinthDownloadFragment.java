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
