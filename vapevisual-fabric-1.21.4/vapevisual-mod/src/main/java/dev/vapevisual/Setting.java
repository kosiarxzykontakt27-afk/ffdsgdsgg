package dev.vapevisual;

/** One configurable value of a module: slider (0-100), toggle, option list or color. */
public class Setting {
	public enum Type { SLIDER, TOGGLE, OPTION, COLOR }

	public final Type type;
	public final String key;
	public final String label;
	public double num;
	public boolean bool;
	public String[] options = new String[0];
	public int opt;
	public int rgb = 0xFFFFFF;

	public Setting(Type type, String key, String label) {
		this.type = type;
		this.key = key;
		this.label = label;
	}

	public String optionName() {
		return options.length == 0 ? "" : options[Math.floorMod(opt, options.length)];
	}
}
