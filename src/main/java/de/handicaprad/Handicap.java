package de.handicaprad;

/** Alle Handicaps: Name, wie oft es geht, Gewicht (Wahrscheinlichkeit). */
public enum Handicap {
	FOV("FOV -10", 2, 15),
	TUNNEL("TikTok-Screen", 3, 12),
	SCHWARZWEISS("Schwarz-Weiß", 1, 10),
	KEIN_FADENKREUZ("Kein Fadenkreuz", 1, 18),
	KEINE_HERZEN("Herzen unsichtbar", 1, 20),
	KEINE_HOTBAR("Hotbar unsichtbar", 1, 16),
	AD_TAUSCH("A und D vertauscht", 1, 3),
	BETRUNKEN("Betrunkene Kamera", 1, 6);

	public final String title;
	public final int max;
	public final int weight;

	Handicap(String title, int max, int weight) {
		this.title = title;
		this.max = max;
		this.weight = weight;
	}
}
