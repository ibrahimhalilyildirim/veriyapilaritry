package ogrencigorevtakip.model;

/** Proje grubundaki bir öğrenci. {@code uyeNo} grup içinde benzersizdir (id). */
public class GrupUyesi {

    private final int uyeNo;
    private String uyeAdi;

    public GrupUyesi(int uyeNo, String uyeAdi) {
        this.uyeNo = uyeNo;
        setUyeAdi(uyeAdi);
    }

    public int getUyeNo() {
        return uyeNo;
    }

    public String getUyeAdi() {
        return uyeAdi;
    }

    public void setUyeAdi(String uyeAdi) {
        if (uyeAdi == null || uyeAdi.isBlank()) {
            throw new IllegalArgumentException("Üye adı boş olamaz");
        }
        this.uyeAdi = uyeAdi.trim();
    }

    /** Grup sorumlusu mu? Alt sınıf {@link GrupSorumlusu} true döndürür. */
    public boolean sorumluMu() {
        return false;
    }

    public String getRol() {
        return "Üye";
    }

    @Override
    public String toString() {
        return uyeAdi;
    }
}
