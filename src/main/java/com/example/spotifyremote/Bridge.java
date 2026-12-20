package com.example.spotifyremote;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tiny local server (127.0.0.1 only) that the "Spotify Remote Bridge" browser extension talks to.
 * With the extension installed the mod can use the YouTube Music / Spotify tabs you already have open
 * (no new Chrome windows or tabs) and can click YouTube's "Skip ad" button when an ad is skippable.
 */
public final class Bridge {
	public static final int PORT = 9334;
	private static final String[] EXT_FILES = { "manifest.json", "background.js", "content-yt.js", "content-spotify.js" };

	private static final ExecutorService POOL = Executors.newCachedThreadPool(r -> {
		Thread t = new Thread(r, "SpotifyRemote-Bridge");
		t.setDaemon(true);
		return t;
	});
	private static final LinkedBlockingQueue<String> CMDS = new LinkedBlockingQueue<>();
	private static final AtomicInteger waiting = new AtomicInteger();
	private static final Map<String, long[]> ads = new ConcurrentHashMap<>(); // "site:tab" -> {time, skippable}

	private static volatile long lastContact = 0, presenceAt = 0, spOpenedAt = 0;
	private static volatile boolean pYtm, pYt, pSp;
	private static ServerSocket server;

	private Bridge() {}

	// ------------------------------------------------------------------ public API
	public static synchronized void start() {
		extractExtension();
		if (server != null) return;
		try {
			ServerSocket s = new ServerSocket(PORT, 20, InetAddress.getLoopbackAddress());
			server = s;
			Thread t = new Thread(() -> {
				while (!s.isClosed()) {
					try {
						Socket c = s.accept();
						POOL.execute(() -> handle(c));
					} catch (IOException e) {
						if (s.isClosed()) break;
					}
				}
			}, "SpotifyRemote-BridgeAccept");
			t.setDaemon(true);
			t.start();
		} catch (IOException e) {
			SpotifyRemoteClient.LOGGER.warn("Bridge port {} unavailable: {}", PORT, e.toString());
		}
	}

	/** True while the browser extension is talking to us. */
	public static boolean connected() {
		return waiting.get() > 0 || System.currentTimeMillis() - lastContact < 8000;
	}

	/** True if the extension reports an open tab for "ytmusic", "youtube" or "spotify". */
	public static boolean hasTab(String site) {
		if (!connected()) return false;
		long now = System.currentTimeMillis();
		if (site.equals("spotify") && now - spOpenedAt < 60_000) return true; // we just opened one ourselves
		if (now - presenceAt > 45_000) return false;
		return switch (site) {
			case "ytmusic" -> pYtm;
			case "spotify" -> pSp;
			default -> pYt;
		};
	}

	public static void noteOpened(String site) {
		if (site.equals("spotify")) spOpenedAt = System.currentTimeMillis();
	}

	/** True while a YouTube / YouTube Music ad with a visible "Skip" button is showing. */
	public static boolean skippableAd() {
		if (!connected()) return false;
		long now = System.currentTimeMillis();
		for (long[] v : ads.values()) {
			if (now - v[0] < 3500 && v[1] == 1) return true;
		}
		return false;
	}

	public static void skipAd() {
		JsonObject o = new JsonObject();
		o.addProperty("type", "skip-ad");
		send(o);
	}

	public static void send(JsonObject cmd) {
		if (CMDS.size() > 20) CMDS.clear();
		CMDS.offer(cmd.toString());
	}

	public static Path extensionDir() {
		return FabricLoader.getInstance().getGameDir().resolve("spotifyremote-extension");
	}

	/** Copies the extension next to the game and opens that folder so it can be loaded in the browser. */
	public static void installExtension() {
		extractExtension();
		try {
			Launcher.open(extensionDir().toString());
		} catch (IOException e) {
			SpotifyRemoteClient.LOGGER.warn("Could not open extension folder: {}", e.toString());
		}
	}

	private static void extractExtension() {
		try {
			Path dir = extensionDir();
			Files.createDirectories(dir);
			for (String n : EXT_FILES) {
				try (InputStream in = Bridge.class.getResourceAsStream("/spotifyremote-extension/" + n)) {
					if (in != null) Files.copy(in, dir.resolve(n), StandardCopyOption.REPLACE_EXISTING);
				}
			}
		} catch (IOException e) {
			SpotifyRemoteClient.LOGGER.warn("Could not write extension files: {}", e.toString());
		}
	}

	// ------------------------------------------------------------------ tiny HTTP server
	private static void handle(Socket sock) {
		try (sock) {
			sock.setSoTimeout(15000);
			InputStream in = new BufferedInputStream(sock.getInputStream());
			OutputStream out = sock.getOutputStream();
			String reqLine = readLine(in);
			if (reqLine == null || reqLine.isEmpty()) return;
			String[] parts = reqLine.split(" ");
			String method = parts[0];
			String target = parts.length > 1 ? parts[1] : "/";
			int len = 0;
			String origin = null;
			String h;
			while ((h = readLine(in)) != null && !h.isEmpty()) {
				String low = h.toLowerCase(Locale.ROOT);
				if (low.startsWith("content-length:")) len = Integer.parseInt(h.substring(15).trim());
				else if (low.startsWith("origin:")) origin = h.substring(7).trim();
			}
			byte[] body = len > 0 ? in.readNBytes(Math.min(len, 65536)) : new byte[0];

			// only the browser extension may talk to us; web pages send their own Origin and are refused
			if (origin != null && !origin.startsWith("chrome-extension://") && !origin.startsWith("moz-extension://")) {
				respond(out, 403, "");
				return;
			}
			if (method.equals("OPTIONS")) { respond(out, 204, ""); return; }

			String path = target, query = "";
			int q = target.indexOf('?');
			if (q >= 0) { path = target.substring(0, q); query = target.substring(q + 1); }
			long now = System.currentTimeMillis();

			switch (path) {
				case "/ping" -> respond(out, 200, "{\"ok\":true}");
				case "/cmd" -> {
					Map<String, String> qs = parseQuery(query);
					pYtm = "1".equals(qs.get("ytm"));
					pYt = "1".equals(qs.get("yt"));
					pSp = "1".equals(qs.get("sp"));
					presenceAt = now;
					int wait = 0;
					try { wait = Integer.parseInt(qs.getOrDefault("wait", "0")); } catch (NumberFormatException ignored) {}
					wait = Math.max(0, Math.min(25000, wait));
					String cmd = null;
					waiting.incrementAndGet();
					lastContact = now;
					try {
						cmd = CMDS.poll(wait, TimeUnit.MILLISECONDS);
					} catch (InterruptedException ignored) {
					} finally {
						waiting.decrementAndGet();
						lastContact = System.currentTimeMillis();
					}
					if (cmd == null) {
						respond(out, 204, "");
					} else {
						try {
							respond(out, 200, cmd);
						} catch (IOException e) {
							CMDS.offer(cmd); // the extension went away before it got the command
						}
					}
				}
				case "/state" -> {
					lastContact = now;
					JsonObject j = JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
					String key = j.get("site").getAsString() + ":" + j.get("tab").getAsInt();
					ads.put(key, new long[] { now, j.get("skip").getAsBoolean() ? 1 : 0 });
					ads.values().removeIf(v -> now - v[0] > 30_000);
					respond(out, 200, "{\"ok\":true}");
				}
				case "/fail" -> {
					// the extension could not find a tab for this command: fall back to the old behaviour
					JsonObject j = JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
					String type = j.get("type").getAsString();
					String url = j.get("url").getAsString();
					respond(out, 200, "{\"ok\":true}");
					if (type.equals("play-ytm")) {
						BrowserHost.playUrlDirect(url);
					} else if (type.equals("spotify-search")) {
						Launcher.open(url);
					}
				}
				default -> respond(out, 404, "");
			}
		} catch (Exception ignored) {
		}
	}

	private static Map<String, String> parseQuery(String query) {
		Map<String, String> m = new HashMap<>();
		if (query.isEmpty()) return m;
		for (String kv : query.split("&")) {
			int e = kv.indexOf('=');
			if (e < 0) continue;
			m.put(URLDecoder.decode(kv.substring(0, e), StandardCharsets.UTF_8),
				URLDecoder.decode(kv.substring(e + 1), StandardCharsets.UTF_8));
		}
		return m;
	}

	private static String readLine(InputStream in) throws IOException {
		StringBuilder sb = new StringBuilder();
		int c;
		while ((c = in.read()) != -1) {
			if (c == '\n') break;
			if (c != '\r' && sb.length() < 8192) sb.append((char) c);
		}
		return (c == -1 && sb.length() == 0) ? null : sb.toString();
	}

	private static void respond(OutputStream out, int code, String body) throws IOException {
		byte[] b = body.getBytes(StandardCharsets.UTF_8);
		String status = switch (code) {
			case 200 -> "OK";
			case 204 -> "No Content";
			case 403 -> "Forbidden";
			default -> "Not Found";
		};
		String head = "HTTP/1.1 " + code + " " + status + "\r\n"
			+ "Content-Type: application/json; charset=utf-8\r\n"
			+ "Access-Control-Allow-Origin: *\r\n"
			+ "Access-Control-Allow-Headers: *\r\n"
			+ "Content-Length: " + (code == 204 ? 0 : b.length) + "\r\n"
			+ "Connection: close\r\n\r\n";
		out.write(head.getBytes(StandardCharsets.US_ASCII));
		if (code != 204) out.write(b);
		out.flush();
	}
}
