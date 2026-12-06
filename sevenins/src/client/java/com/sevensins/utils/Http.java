package com.sevensins.utils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** HTTP minimalis berbasis HttpURLConnection (java.base), tanpa dependency tambahan. */
public final class Http {
	public record Response(int code, String body) {
		public boolean ok() { return code >= 200 && code < 300; }
	}

	private Http() {}

	public static Response request(String method, String url, Map<String, String> headers, String body) throws IOException {
		HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
		try {
			c.setRequestMethod(method);
			c.setConnectTimeout(8000);
			c.setReadTimeout(12000);
			c.setRequestProperty("User-Agent", "7SinsClient/1.0 (Minecraft Fabric mod)");
			if (headers != null) headers.forEach(c::setRequestProperty);
			boolean write = body != null || method.equals("POST") || method.equals("PUT");
			if (write) {
				byte[] data = body == null ? new byte[0] : body.getBytes(StandardCharsets.UTF_8);
				c.setDoOutput(true);
				c.setFixedLengthStreamingMode(data.length);
				try (OutputStream os = c.getOutputStream()) { os.write(data); }
			}
			int code = c.getResponseCode();
			InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
			return new Response(code, in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8));
		} finally {
			c.disconnect();
		}
	}

	public static byte[] getBytes(String url) throws IOException {
		HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
		try {
			c.setConnectTimeout(8000);
			c.setReadTimeout(12000);
			c.setRequestProperty("User-Agent", "7SinsClient/1.0 (Minecraft Fabric mod)");
			if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
			try (InputStream in = c.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
				in.transferTo(out);
				return out.toByteArray();
			}
		} finally {
			c.disconnect();
		}
	}
}
