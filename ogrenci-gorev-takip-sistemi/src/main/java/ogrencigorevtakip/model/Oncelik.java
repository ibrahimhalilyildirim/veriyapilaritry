package ogrencigorevtakip.model;

/**
 * Görev önceliği. UML'deki {@code oncelik : int} alanının tip güvenli karşılığıdır:
 * {@link #getDeger()} değeri küçük olan daha önceliklidir (min-heap ile uyumlu).
 */
public enum Oncelik {
    YUKSEK(1, "Yüksek"),
    ORTA(2, "Orta"),
    DUSUK(3, "Düşük");

    private final int deger;
    private final String etiket;

    Oncelik(int deger, String etiket) {
        this.deger = deger;
        this.etiket = etiket;
    }

    public int getDeger() {
        return deger;
    }

    public String getEtiket() {
        return etiket;
    }

    public static Oncelik degerden(int deger) {
        for (Oncelik o : values()) {
            if (o.deger == deger) return o;
        }
        throw new IllegalArgumentException("Geçersiz öncelik değeri: " + deger);
    }

    @Override
    public String toString() {
        return etiket;
    }
}
