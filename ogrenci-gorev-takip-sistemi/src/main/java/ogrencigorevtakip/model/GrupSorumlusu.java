package ogrencigorevtakip.model;

/** Grubun sorumlusu; UML'de GrupUyesi'nden kalıtım alır. Her grupta en fazla bir tane bulunur. */
public class GrupSorumlusu extends GrupUyesi {

    public GrupSorumlusu(int uyeNo, String uyeAdi) {
        super(uyeNo, uyeAdi);
    }

    @Override
    public boolean sorumluMu() {
        return true;
    }

    @Override
    public String getRol() {
        return "Grup Sorumlusu";
    }
}
