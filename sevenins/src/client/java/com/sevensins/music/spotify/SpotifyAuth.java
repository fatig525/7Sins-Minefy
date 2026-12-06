package com.sevensins.music.spotify;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sevensins.client.SevenSinsClient;
import com.sevensins.config.SevenSinsConfig;
import com.sevensins.utils.Async;
import com.sevensins.utils.Http;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Spotify OAuth Authorization Code + PKCE. No password and no client secret.
 * Hanya refresh token (dan client id) yang disimpan di config/7sins/spotify_token.json.
 * Redirect URI harus loopback IP literal: http://127.0.0.1:<port>/callback
 */
public final class SpotifyAuth {
    public enum Status { DISCONNECTED, WAITING_BROWSER, EXCHANGING, CONNECTED, ERROR }

    private static final String SCOPES = String.join(" ",
        "user-read-playback-state", "user-modify-playback-state", "user-read-currently-playing",
        "user-read-recently-played", "playlist-read-private", "playlist-read-collaborative");

    private volatile Status status = Status.DISCONNECTED;
    private volatile String error = "";
    private volatile String accessToken = "";
    private volatile String refreshToken = "";
    private volatile String clientId = "";
    private volatile long expiresAtMs;

    public Status status() { return status; }
    public String error() { return error; }
    public boolean isConnected() { return status == Status.CONNECTED; }

    private static Path tokenFile() { return SevenSinsConfig.dir().resolve("spotify_token.json"); }

    public void loadSaved() {
        try {
            Path f = tokenFile();
            if (!Files.exists(f)) return;
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            refreshToken = o.get("refresh_token").getAsString();
            clientId = o.get("client_id").getAsString();
            if (!refreshToken.isEmpty() && !clientId.isEmpty()) status = Status.CONNECTED; // access token diminta lazily
        } catch (Exception e) {
            SevenSinsClient.LOGGER.warn("[7Sins] token Spotify tidak terbaca", e);
        }
    }

    private void saveToken() {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("refresh_token", refreshToken);
            o.addProperty("client_id", clientId);
            Files.writeString(tokenFile(), o.toString());
        } catch (IOException e) {
            SevenSinsClient.LOGGER.warn("[7Sins] gagal menyimpan token", e);
        }
    }

    public void logout() {
        accessToken = ""; refreshToken = ""; expiresAtMs = 0; error = "";
        status = Status.DISCONNECTED;
        try { Files.deleteIfExists(tokenFile()); } catch (IOException ignored) {}
    }

    private static String b64url(byte[] b) { return Base64.getUrlEncoder().withoutPadding().encodeToString(b); }
    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    /** Open the authorization URL using the operating system's default browser. */
    private static void openBrowser(String url) throws IOException {
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        ProcessBuilder builder;

        if (os.contains("win")) {
            builder = new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url);
        } else if (os.contains("mac")) {
            builder = new ProcessBuilder("open", url);
        } else if (os.contains("linux") || os.contains("unix") || os.contains("bsd")) {
            builder = new ProcessBuilder("xdg-open", url);
        } else {
            throw new IOException("Unsupported operating system for opening the browser: " + os);
        }

        try {
            builder.start();
        } catch (IOException firstError) {
            // Fallback umum untuk desktop Linux yang tidak menyediakan xdg-open.
            if (os.contains("linux") || os.contains("unix") || os.contains("bsd")) {
                try {
                    new ProcessBuilder("gio", "open", url).start();
                    return;
                } catch (IOException fallbackError) {
                    fallbackError.addSuppressed(firstError);
                    throw new IOException("Tidak bisa membuka browser. Buka URL Spotify secara manual: " + url,
                        fallbackError);
                }
            }
            throw new IOException("Gagal membuka browser default. Buka URL Spotify secara manual: " + url,
                firstError);
        }
    }

    /** Mulai login: buka browser, tunggu callback di 127.0.0.1, tukar code -> token. Non-blocking. */
    public void startLogin(String id, int port) {
        if (id == null || id.isBlank()) { fail("Enter your Spotify Client ID first."); return; }
        if (status == Status.WAITING_BROWSER || status == Status.EXCHANGING) return;
        final String cid = id.trim();
        clientId = cid;
        error = "";
        status = Status.WAITING_BROWSER;
        Async.run(() -> {
            try {
                SecureRandom rnd = new SecureRandom();
                byte[] vb = new byte[48]; rnd.nextBytes(vb);
                String verifier = b64url(vb);
                String challenge = b64url(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
                byte[] sb = new byte[16]; rnd.nextBytes(sb);
                String state = b64url(sb);
                String redirect = "http://127.0.0.1:" + port + "/callback";
                String url = "https://accounts.spotify.com/authorize?response_type=code&client_id=" + enc(cid)
                    + "&scope=" + enc(SCOPES) + "&redirect_uri=" + enc(redirect) + "&state=" + state
                    + "&code_challenge_method=S256&code_challenge=" + challenge;

                try (ServerSocket ss = new ServerSocket(port, 4, InetAddress.getByName("127.0.0.1"))) {
                    ss.setSoTimeout(5000);
                    openBrowser(url);
                    String code = awaitCode(ss, state);
                    status = Status.EXCHANGING;
                    exchange(cid, code, verifier, redirect);
                }
            } catch (java.net.BindException e) {
                fail("Port " + port + " is in use. Change redirectPort in config/7sins-client.json.");
            } catch (Exception e) {
                fail(e.getMessage() == null ? e.toString() : e.getMessage());
            }
        });
    }

    private String awaitCode(ServerSocket ss, String expectedState) throws IOException {
        long deadline = System.currentTimeMillis() + 180_000;
        while (System.currentTimeMillis() < deadline) {
            if (status != Status.WAITING_BROWSER) throw new IOException("Login cancelled.");
            try (Socket s = ss.accept()) {
                s.setSoTimeout(5000);
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                String line = in.readLine();
                if (line == null || !line.startsWith("GET ")) continue;
                String target = line.split(" ")[1];
                if (!target.startsWith("/callback")) { reply(s, 404, "Not found"); continue; }
                Map<String, String> q = parseQuery(target);
                if (q.containsKey("error")) { reply(s, 400, "Login denied: " + q.get("error")); throw new IOException("Spotify: " + q.get("error")); }
                if (!expectedState.equals(q.get("state")) || q.get("code") == null) { reply(s, 400, "State mismatch."); throw new IOException("OAuth state mismatch."); }
                reply(s, 200, "7Sins Client is connected to Spotify. You can close this tab and return to Minecraft.");
                return q.get("code");
            } catch (java.net.SocketTimeoutException ignored) {
                // lanjut menunggu
            }
        }
        throw new IOException("Login timed out (3 minutes).");
    }

    private static Map<String, String> parseQuery(String target) {
        Map<String, String> m = new HashMap<>();
        int i = target.indexOf('?');
        if (i < 0) return m;
        for (String kv : target.substring(i + 1).split("&")) {
            int e = kv.indexOf('=');
            if (e > 0) m.put(URLDecoder.decode(kv.substring(0, e), StandardCharsets.UTF_8), URLDecoder.decode(kv.substring(e + 1), StandardCharsets.UTF_8));
        }
        return m;
    }

    private static void reply(Socket s, int code, String msg) throws IOException {
        String body = "<html><body style=\"font-family:sans-serif;background:#0b1630;color:#dff0ff;text-align:center;padding-top:15vh\"><h2>7Sins Client</h2><p>"
            + msg.replace("<", "&lt;") + "</p></body></html>";
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        OutputStream o = s.getOutputStream();
        o.write(("HTTP/1.1 " + code + " X\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " + b.length + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        o.write(b);
        o.flush();
    }

    private void exchange(String cid, String code, String verifier, String redirect) throws IOException {
        String body = "grant_type=authorization_code&code=" + enc(code) + "&redirect_uri=" + enc(redirect)
            + "&client_id=" + enc(cid) + "&code_verifier=" + enc(verifier);
        applyTokenResponse(Http.request("POST", "https://accounts.spotify.com/api/token",
            Map.of("Content-Type", "application/x-www-form-urlencoded"), body));
    }

    private void applyTokenResponse(Http.Response r) throws IOException {
        if (!r.ok()) throw new IOException("Token rejected (" + r.code() + "): " + r.body());
        JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
        accessToken = o.get("access_token").getAsString();
        expiresAtMs = System.currentTimeMillis() + o.get("expires_in").getAsLong() * 1000L;
        if (o.has("refresh_token")) refreshToken = o.get("refresh_token").getAsString();
        saveToken();
        status = Status.CONNECTED;
        error = "";
    }

    /** Token valid; refresh otomatis. force=true memaksa refresh (dipakai setelah 401). */
    public synchronized String validToken(boolean force) throws IOException {
        if (refreshToken.isEmpty()) throw new IOException("Not connected to Spotify.");
        if (force || accessToken.isEmpty() || System.currentTimeMillis() > expiresAtMs - 60_000) {
            String body = "grant_type=refresh_token&refresh_token=" + enc(refreshToken) + "&client_id=" + enc(clientId);
            Http.Response r = Http.request("POST", "https://accounts.spotify.com/api/token",
                Map.of("Content-Type", "application/x-www-form-urlencoded"), body);
            if (r.code() == 400 || r.code() == 401) { // refresh token dicabut
                logout();
                fail("Spotify session expired. Please reconnect.");
                throw new IOException("Spotify session expired.");
            }
            applyTokenResponse(r);
        }
        return accessToken;
    }

    private void fail(String msg) {
        error = msg;
        status = Status.ERROR;
    }
}
