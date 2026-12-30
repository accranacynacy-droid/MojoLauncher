package git.artdeell.mojo.fragments;

import git.artdeell.mojo.authenticator.accounts.Account;
import git.artdeell.mojo.authenticator.accounts.Accounts;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SkinInstaller {

    public interface Callback {
        void onResult(boolean ok, String message);
    }

    public static void install(File skinPng, Callback cb) {
        new Thread(() -> {
            try {
                Instance instance = Instances.loadSelectedInstance();
                if (instance == null) throw new Exception("Belum ada instance yang dipilih");
                Account account = Accounts.getCurrent();
                if (account == null || account.username == null)
                    throw new Exception("Belum ada akun yang dipilih");

                String versionId = instance.versionId == null ? "" : instance.versionId;
                String loader = detectLoader(versionId);
                if (loader == null)
                    throw new Exception("Instance ini vanilla, skin cuma bisa di Fabric/Forge/NeoForge/Quilt");
                String mcVersion = detectMcVersion(versionId);
                if (mcVersion == null)
                    throw new Exception("Versi Minecraft nggak kebaca dari " + versionId);

                File gameDir = instance.getGameDirectory();
                File modsDir = new File(gameDir, "mods");
                if (!modsDir.exists()) modsDir.mkdirs();

                downloadMod(modsDir, loader, mcVersion);
                copySkin(gameDir, skinPng, account.username);
                fixConfig(gameDir);

                cb.onResult(true, "Skin terpasang di instance ini");
            } catch (Exception e) {
                cb.onResult(false, "Gagal pasang skin: " + e.getMessage());
            }
        }).start();
    }

    private static String detectLoader(String versionId) {
        String v = versionId.toLowerCase();
        if (v.contains("neoforge")) return "neoforge";
        if (v.contains("fabric")) return "fabric";
        if (v.contains("quilt")) return "quilt";
        if (v.contains("forge")) return "forge";
        return null;
    }

    private static String detectMcVersion(String versionId) {
        Matcher m = Pattern.compile("(\\d+\\.\\d+(?:\\.\\d+)?)").matcher(versionId);
        String found = null;
        while (m.find()) found = m.group(1);
        return found;
    }

    private static void downloadMod(File modsDir, String loader, String mcVersion) throws Exception {
        String api = "https://api.modrinth.com/v2/project/idMHQ4n2/version"
                + "?loaders=" + URLEncoder.encode("[\"" + loader + "\"]", "UTF-8")
                + "&game_versions=" + URLEncoder.encode("[\"" + mcVersion + "\"]", "UTF-8");
        JSONArray versions = new JSONArray(readUrl(api));
        if (versions.length() == 0)
            throw new Exception("CustomSkinLoader nggak ada buat " + loader + " " + mcVersion);

        JSONArray files = versions.getJSONObject(0).getJSONArray("files");
        JSONObject file = files.getJSONObject(0);
        for (int i = 0; i < files.length(); i++) {
            if (files.getJSONObject(i).optBoolean("primary")) {
                file = files.getJSONObject(i);
                break;
            }
        }

        File[] old = modsDir.listFiles((d, n) ->
                n.toLowerCase().startsWith("customskinloader") && n.endsWith(".jar"));
        if (old != null) for (File f : old) f.delete();

        File out = new File(modsDir, file.getString("filename"));
        download(file.getString("url"), out);
    }

    private static void copySkin(File gameDir, File skinPng, String username) throws Exception {
        File dir = new File(gameDir, "CustomSkinLoader/LocalSkin/skins");
        if (!dir.exists()) dir.mkdirs();
        try (InputStream in = new FileInputStream(skinPng);
             FileOutputStream out = new FileOutputStream(new File(dir, username + ".png"))) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private static void fixConfig(File gameDir) throws Exception {
        File dir = new File(gameDir, "CustomSkinLoader");
        if (!dir.exists()) dir.mkdirs();
        File configFile = new File(dir, "CustomSkinLoader.json");

        JSONObject config;
        if (configFile.exists()) {
            config = new JSONObject(new String(readFile(configFile), StandardCharsets.UTF_8));
        } else {
            config = new JSONObject();
            config.put("enable", true);
            config.put("enableSkull", true);
            config.put("enableDynamicSkull", false);
            config.put("enableTransparentSkin", false);
            config.put("ignoreHttpsCertificate", false);
            config.put("cacheExpiry", 30);
            config.put("enableUpdateSkull", false);
            config.put("enableLocalProfileCache", false);
            config.put("enableCacheAutoClean", false);
            config.put("forceLoadAllTextures", false);
            config.put("enableCape", true);
            config.put("threadPoolSize", 4);
            config.put("loadlist", new JSONArray());
        }

        JSONArray oldList = config.optJSONArray("loadlist");
        JSONArray newList = new JSONArray();
        JSONObject local = null;
        if (oldList != null) {
            for (int i = 0; i < oldList.length(); i++) {
                JSONObject item = oldList.optJSONObject(i);
                if (item != null && "LocalSkin".equals(item.optString("name"))) local = item;
            }
        }
        if (local == null) {
            local = new JSONObject();
            local.put("name", "LocalSkin");
            local.put("type", "Legacy");
            local.put("skin", "LocalSkin/skins/{USERNAME}.png");
            local.put("cape", "LocalSkin/capes/{USERNAME}.png");
            local.put("elytra", "LocalSkin/elytras/{USERNAME}.png");
        }
        newList.put(local);
        if (oldList != null) {
            for (int i = 0; i < oldList.length(); i++) {
                JSONObject item = oldList.optJSONObject(i);
                if (item != null && !"LocalSkin".equals(item.optString("name"))) newList.put(item);
            }
        }
        if (newList.length() == 1) {
            JSONObject mojang = new JSONObject();
            mojang.put("name", "Mojang");
            mojang.put("type", "MojangAPI");
            newList.put(mojang);
        }
        config.put("loadlist", newList);

        try (FileOutputStream out = new FileOutputStream(configFile)) {
            out.write(config.toString(2).getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String readUrl(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestProperty("User-Agent", "MojoLauncher");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    private static void download(String url, File out) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestProperty("User-Agent", "MojoLauncher");
        try (InputStream in = conn.getInputStream();
             FileOutputStream fos = new FileOutputStream(out)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
        }
    }

    private static byte[] readFile(File f) throws Exception {
        try (InputStream in = new FileInputStream(f)) {
            byte[] data = new byte[(int) f.length()];
            int read = 0;
            while (read < data.length) {
                int n = in.read(data, read, data.length - read);
                if (n < 0) break;
                read += n;
            }
            return data;
        }
    }
}
