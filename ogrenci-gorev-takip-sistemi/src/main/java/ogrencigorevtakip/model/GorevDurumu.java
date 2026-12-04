package ogrencigorevtakip.model;

/** Bir görevin yaşam döngüsündeki durumu. */
public enum GorevDurumu {
    BASLAMADI("Yapılacak"),
    YAPILIYOR("Devam Ediyor"),
    BITTI("Tamamlandı");

    private final String etiket;

    GorevDurumu(String etiket) {
        this.etiket = etiket;
    }

    public String getEtiket() {
        return etiket;
    }

    /** Bir sonraki durum (BITTI'den sonra BITTI kalır). */
    public GorevDurumu sonraki() {
        return this == BASLAMADI ? YAPILIYOR : BITTI;
    }

    /** Bir önceki durum (BASLAMADI'dan önce BASLAMADI kalır). */
    public GorevDurumu onceki() {
        return this == BITTI ? YAPILIYOR : BASLAMADI;
    }

    @Override
    public String toString() {
        return etiket;
    }
}
