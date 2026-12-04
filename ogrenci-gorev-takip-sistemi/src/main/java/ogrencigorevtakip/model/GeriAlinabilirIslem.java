package ogrencigorevtakip.model;

/** Geri alma yığınında saklanan, kendini geri alabilen işlem (Command deseni). */
public interface GeriAlinabilirIslem {

    /** Kullanıcıya gösterilecek kısa açıklama, ör. "Görev #3 silindi". */
    String aciklama();

    /** İşlemin etkisini geri çevirir. */
    void geriAl();

    static GeriAlinabilirIslem of(String aciklama, Runnable geriAl) {
        return new GeriAlinabilirIslem() {
            @Override
            public String aciklama() {
                return aciklama;
            }

            @Override
            public void geriAl() {
                geriAl.run();
            }
        };
    }
}
