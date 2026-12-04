package ogrencigorevtakip.model;

import java.util.Comparator;

/** Görev listesinin sıralanma ölçütleri. */
public enum SiralamaOlcutu {
    EKLENME_SIRASI("Eklenme sırası", null),
    TESLIM_TARIHI("Teslim tarihi (yakın → uzak)",
            Comparator.comparing(Gorev::getTeslimTarihi)
                    .thenComparingInt(g -> g.getOncelik().getDeger())
                    .thenComparingInt(Gorev::getGorevNo)),
    ONCELIK("Öncelik (yüksek → düşük)",
            Comparator.<Gorev>comparingInt(g -> g.getOncelik().getDeger())
                    .thenComparing(Gorev::getTeslimTarihi)
                    .thenComparingInt(Gorev::getGorevNo));

    private final String etiket;
    private final Comparator<Gorev> karsilastirici;

    SiralamaOlcutu(String etiket, Comparator<Gorev> karsilastirici) {
        this.etiket = etiket;
        this.karsilastirici = karsilastirici;
    }

    /** Eklenme sırası için null döner (bağlı listenin kendi sırası kullanılır). */
    public Comparator<Gorev> getKarsilastirici() {
        return karsilastirici;
    }

    @Override
    public String toString() {
        return etiket;
    }
}
