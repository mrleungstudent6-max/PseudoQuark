package io.github.pseudoquark;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Feature registry + config. Every feature is an independent switch with its own integer options. */
public final class Features {
	public static final int CONFIG_VERSION = 1;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Map<String, Feature> ALL = new LinkedHashMap<>();
	private static Map<String, Boolean> serverStates = Java8.map();
	private static Map<String, Integer> serverOptions = Java8.map();

	public static final class Feature {
		public final String id, category, side, reload;
		public final boolean byDefault;
		public boolean enabled;
		public final Map<String, Integer> defaults = new LinkedHashMap<>(), options = new LinkedHashMap<>();
		/** Options that are only ever on or off: 1 or 0 in here, true or false in the file, ON or OFF on the screen. */
		public final Set<String> flags = new HashSet<>();
		/** Options that are lists of ids. The server does not send these along, so only client features may have them. */
		public final Map<String, String> texts = new LinkedHashMap<>();

		Feature(JsonObject o) {
			id = o.get("id").getAsString();
			category = o.get("category").getAsString();
			side = o.get("side").getAsString();
			reload = o.get("reload").getAsString();
			enabled = byDefault = o.get("default").getAsBoolean();
			o.getAsJsonObject("options").entrySet().forEach(e -> {
				if (e.getValue().getAsJsonPrimitive().isString()) texts.put(e.getKey(), e.getValue().getAsString());
				else {
					if (e.getValue().getAsJsonPrimitive().isBoolean()) flags.add(e.getKey());
					defaults.put(e.getKey(), number(e.getValue()));
				}
			});
			options.putAll(defaults);
		}
	}

	private Features() {}

	/** Files of older versions say 1 and 0 for true and false. */
	private static int number(JsonElement e) {
		return e.getAsJsonPrimitive().isBoolean() ? e.getAsBoolean() ? 1 : 0 : e.getAsInt();
	}

	static {
		for (JsonElement e : readResource("pseudoquark_features.json")) {
			Feature f = new Feature(e.getAsJsonObject());
			ALL.put(f.id, f);
		}
		load();
	}

	public static JsonArray readResource(String name) {
		try (Reader r = new InputStreamReader(Objects.requireNonNull(Features.class.getResourceAsStream("/" + name)), StandardCharsets.UTF_8)) {
			return new JsonParser().parse(r).getAsJsonArray();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public static Collection<Feature> all() {
		return ALL.values();
	}

	public static Feature get(String id) {
		Feature f = ALL.get(id);
		if (f == null) throw new IllegalArgumentException("Unknown feature " + id);
		return f;
	}

	/** Effective state; on a remote server, non-client features follow the server. */
	public static boolean on(String id) {
		Feature f = get(id);
		Boolean remote = f.side.equals("C") ? null : serverStates.get(id);
		return remote != null ? remote : f.enabled;
	}

	public static int opt(String id, String key) {
		Feature f = get(id);
		Integer remote = f.side.equals("C") ? null : serverOptions.get(id + "." + key);
		return remote != null ? remote : f.options.get(key);
	}

	public static String text(String id, String key) {
		return get(id).texts.get(key);
	}

	public static void setRemote(Map<String, Boolean> states, Map<String, Integer> options) {
		serverStates = states;
		serverOptions = options;
	}

	private static Path file() {
		return io.github.pseudoquark.platform.Platform.configDir().resolve("pseudoquark.json");
	}

	public static void load() {
		Path p = file();
		if (Files.exists(p)) {
			try {
				JsonObject root = new JsonParser().parse(Java8.read(p)).getAsJsonObject();
				int version = root.has("version") ? root.get("version").getAsInt() : 0;
				if (version != CONFIG_VERSION) PseudoQuark.LOG.warn("Config version {} -> {}: known settings are kept, new ones use defaults", version, CONFIG_VERSION);
				JsonObject fs = root.getAsJsonObject("features");
				for (Map.Entry<String, JsonElement> e : fs.entrySet()) {
					String key = e.getKey();
					Feature f = ALL.get(key);
					if (f == null) {
						PseudoQuark.LOG.warn("Ignoring unknown feature '{}' in config", key);
						continue;
					}
					JsonObject o = e.getValue().getAsJsonObject();
					if (o.has("enabled")) f.enabled = o.get("enabled").getAsBoolean();
					for (String k : f.options.keySet()) if (o.has(k)) f.options.put(k, number(o.get(k)));
					for (String k : f.texts.keySet()) if (o.has(k)) f.texts.put(k, o.get(k).getAsString());
				}
			} catch (Exception e) {
				PseudoQuark.LOG.error("Config is unreadable; keeping a copy as pseudoquark.json.broken and using defaults", e);
				try {
					Files.copy(p, p.resolveSibling("pseudoquark.json.broken"), StandardCopyOption.REPLACE_EXISTING);
				} catch (IOException ignored) {
				}
			}
		}
		save();
	}

	public static void save() {
		JsonObject root = new JsonObject(), fs = new JsonObject();
		root.addProperty("version", CONFIG_VERSION);
		for (Feature f : ALL.values()) {
			JsonObject o = new JsonObject();
			o.addProperty("enabled", f.enabled);
			f.options.forEach((k, v) -> {
				if (f.flags.contains(k)) o.addProperty(k, v != 0);
				else o.addProperty(k, v);
			});
			f.texts.forEach(o::addProperty);
			fs.add(f.id, o);
		}
		root.add("features", fs);
		try {
			Files.createDirectories(file().getParent());
			Java8.write(file(), GSON.toJson(root));
		} catch (IOException e) {
			PseudoQuark.LOG.error("Could not save config", e);
		}
	}
}
