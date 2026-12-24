package dev.vapevisual;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
	public static final String[] CATEGORIES = {"World", "Player", "Vhacks", "Settings", "Config"};
	public static final List<Module> ALL = new ArrayList<>();
	private static final Map<String, Module> BY_NAME = new LinkedHashMap<>();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** Open animation: Flash, Zoom or Fade. */
	public static String openAnimation = "Flash";

	private ModuleManager() { }

	public static Module get(String name) {
		return BY_NAME.get(name);
	}

	public static boolean on(String name) {
		Module m = BY_NAME.get(name);
		return m != null && m.enabled;
	}

	public static List<Module> inCategory(String cat) {
		List<Module> r = new ArrayList<>();
		for (Module m : ALL) if (m.category.equals(cat)) r.add(m);
		return r;
	}

	public static void load() {
		ALL.clear();
		BY_NAME.clear();
		try (InputStream in = ModuleManager.class.getResourceAsStream("/assets/vapevisual/modules.json")) {
			if (in == null) throw new IllegalStateException("modules.json missing");
			Reader r = new InputStreamReader(in, StandardCharsets.UTF_8);
			JsonArray arr = JsonParser.parseReader(r).getAsJsonArray();
			for (JsonElement el : arr) {
				JsonObject o = el.getAsJsonObject();
				Module m = new Module(o.get("n").getAsString(), o.get("c").getAsString(), o.get("d").getAsString());
				for (JsonElement se : o.getAsJsonArray("s")) {
					JsonObject so = se.getAsJsonObject();
					String t = so.get("t").getAsString();
					String k = so.get("k").getAsString();
					String l = so.get("l").getAsString();
					Setting s;
					switch (t) {
						case "s" -> { s = new Setting(Setting.Type.SLIDER, k, l); s.num = so.get("v").getAsDouble(); }
						case "t" -> { s = new Setting(Setting.Type.TOGGLE, k, l); s.bool = so.get("v").getAsBoolean(); }
						case "o" -> {
							s = new Setting(Setting.Type.OPTION, k, l);
							JsonArray oa = so.getAsJsonArray("o");
							s.options = new String[oa.size()];
							for (int i = 0; i < oa.size(); i++) s.options[i] = oa.get(i).getAsString();
							s.opt = so.get("v").getAsInt();
						}
						default -> { s = new Setting(Setting.Type.COLOR, k, l); s.rgb = Module.parseColor(so.get("v").getAsString()); }
					}
					m.settings.add(s);
				}
				for (JsonElement pe : o.getAsJsonArray("p")) {
					JsonArray pa = pe.getAsJsonArray();
					m.presetNames.add(pa.get(0).getAsString());
					m.presets.add(pa.get(1).getAsJsonObject());
				}
				ALL.add(m);
				BY_NAME.put(m.name, m);
			}
		} catch (Exception e) {
			VapeVisualClient.LOGGER.error("Could not load modules.json", e);
		}
		loadConfig();
	}

	private static Path configFile() {
		return FabricLoader.getInstance().getConfigDir().resolve("vapevisual.json");
	}

	private static void loadConfig() {
		Path f = configFile();
		if (!Files.exists(f)) return;
		try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
			JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
			if (root.has("animation")) openAnimation = root.get("animation").getAsString();
			JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
			for (Module m : ALL) {
				if (!mods.has(m.name)) continue;
				JsonObject mo = mods.getAsJsonObject(m.name);
				if (mo.has("on")) m.enabled = mo.get("on").getAsBoolean();
				if (!mo.has("s")) continue;
				JsonObject so = mo.getAsJsonObject("s");
				for (Setting s : m.settings) {
					if (!so.has(s.key)) continue;
					JsonElement v = so.get(s.key);
					switch (s.type) {
						case SLIDER -> s.num = v.getAsDouble();
						case TOGGLE -> s.bool = v.getAsBoolean();
						case OPTION -> s.opt = v.getAsInt();
						case COLOR -> s.rgb = Module.parseColor(v.getAsString());
					}
				}
			}
		} catch (Exception e) {
			VapeVisualClient.LOGGER.warn("Could not read vapevisual.json, using defaults", e);
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();
		root.addProperty("animation", openAnimation);
		JsonObject mods = new JsonObject();
		for (Module m : ALL) {
			JsonObject mo = new JsonObject();
			mo.addProperty("on", m.enabled);
			JsonObject so = new JsonObject();
			for (Setting s : m.settings) {
				switch (s.type) {
					case SLIDER -> so.addProperty(s.key, s.num);
					case TOGGLE -> so.addProperty(s.key, s.bool);
					case OPTION -> so.addProperty(s.key, s.opt);
					case COLOR -> so.addProperty(s.key, String.format("#%06x", s.rgb));
				}
			}
			mo.add("s", so);
			mods.add(m.name, mo);
		}
		root.add("modules", mods);
		try {
			Files.writeString(configFile(), GSON.toJson(root), StandardCharsets.UTF_8);
		} catch (Exception e) {
			VapeVisualClient.LOGGER.warn("Could not save vapevisual.json", e);
		}
	}
}
