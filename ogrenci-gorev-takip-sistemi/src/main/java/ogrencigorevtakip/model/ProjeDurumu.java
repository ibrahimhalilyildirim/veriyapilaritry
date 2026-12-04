package ogrencigorevtakip.model;

/** Projenin genel durumu; görevlerin durumlarından hesaplanır. */
public enum ProjeDurumu {
    BASLAMADI("Başlamadı"),
    YAPILIYOR("Yapılıyor"),
    BITTI("Bitti");

    private final String etiket;

    ProjeDurumu(String etiket) {
        this.etiket = etiket;
    }

    public String getEtiket() {
        return etiket;
    }

    @Override
    public String toString() {
        return etiket;
    }
}
