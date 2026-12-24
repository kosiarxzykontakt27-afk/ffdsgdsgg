package dev.vapevisual;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class Module {
	public final String name;
	public final String category;
	public final String description;
	public boolean enabled = false;
	public final List<Setting> settings = new ArrayList<>();
	public final List<String> presetNames = new ArrayList<>();
	public final List<JsonObject> presets = new ArrayList<>();

	public Module(String name, String category, String description) {
		this.name = name;
		this.category = category;
		this.description = description;
	}

	public Setting find(String key) {
		for (Setting s : settings) if (s.key.equals(key)) return s;
		return null;
	}

	public double num(String key, double def) {
		Setting s = find(key);
		return s == null ? def : s.num;
	}

	public boolean bool(String key, boolean def) {
		Setting s = find(key);
		return s == null ? def : s.bool;
	}

	public String opt(String key, String def) {
		Setting s = find(key);
		return s == null ? def : s.optionName();
	}

	/** Color slot i (0-based), as 0xRRGGBB. */
	public int color(int i, int def) {
		Setting s = find("col" + i);
		return s == null ? def : s.rgb;
	}

	public void applyPreset(int index) {
		if (index < 0 || index >= presets.size()) return;
		JsonObject p = presets.get(index);
		for (var e : p.entrySet()) {
			String k = e.getKey();
			JsonElement v = e.getValue();
			if (k.equals("cols") && v.isJsonArray()) {
				int i = 0;
				for (JsonElement c : v.getAsJsonArray()) {
					Setting s = find("col" + i++);
					if (s != null) s.rgb = parseColor(c.getAsString());
				}
				continue;
			}
			Setting s = find(k);
			if (s == null) continue;
			switch (s.type) {
				case SLIDER -> s.num = v.getAsDouble();
				case TOGGLE -> s.bool = v.getAsBoolean();
				case OPTION -> {
					String want = v.getAsString();
					for (int i = 0; i < s.options.length; i++) if (s.options[i].equals(want)) s.opt = i;
				}
				default -> { }
			}
		}
	}

	public static int parseColor(String hex) {
		try {
			return Integer.parseInt(hex.replace("#", ""), 16) & 0xFFFFFF;
		} catch (Exception e) {
			return 0xFFFFFF;
		}
	}
}
