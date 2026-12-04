package ogrencigorevtakip.service;

import ogrencigorevtakip.datastructures.CiftYonluBagliListe;
import ogrencigorevtakip.datastructures.HashTablosu;
import ogrencigorevtakip.model.GorevDurumu;
import ogrencigorevtakip.model.Grup;
import ogrencigorevtakip.model.Oncelik;
import ogrencigorevtakip.model.Proje;

import java.time.LocalDate;
import java.util.List;

/** Uygulamadaki tüm projeleri tutar. */
public class ProjeYoneticisi {

    private final CiftYonluBagliListe<Proje> projeler = new CiftYonluBagliListe<>();
    private final HashTablosu<Integer, Proje> projeIndeksi = new HashTablosu<>();
    private int projeNoSayac = 0;

    public Proje projeOlustur(String projeAdi, String aciklama, String grupAdi) {
        Proje proje = new Proje(projeNoSayac + 1, projeAdi, aciklama, new Grup(grupAdi));
        projeNoSayac++;
        projeler.sonaEkle(proje);
        projeIndeksi.ekle(proje.getProjeNo(), proje);
        return proje;
    }

    /** Dosyadan okunan projeyi numarasını koruyarak ekler. */
    public void projeYukle(Proje proje) {
        if (projeIndeksi.anahtarVarMi(proje.getProjeNo())) {
            throw new IllegalArgumentException("Aynı numaralı proje zaten var: " + proje.getProjeNo());
        }
        projeler.sonaEkle(proje);
        projeIndeksi.ekle(proje.getProjeNo(), proje);
        projeNoSayac = Math.max(projeNoSayac, proje.getProjeNo());
    }

    public Proje projeSil(int projeNo) {
        Proje proje = projeIndeksi.sil(projeNo);
        if (proje == null) {
            throw new IllegalArgumentException("Proje bulunamadı: " + projeNo);
        }
        projeler.sil(proje);
        return proje;
    }

    public Proje projeAra(int projeNo) {
        return projeIndeksi.ara(projeNo);
    }

    public List<Proje> getProjeler() {
        return projeler.listeyeDonustur();
    }

    public int projeSayisi() {
        return projeler.boyut();
    }

    public int getProjeNoSayac() {
        return projeNoSayac;
    }

    public void setProjeNoSayac(int sayac) {
        projeNoSayac = Math.max(projeNoSayac, sayac);
    }

    /** İlk açılışta gösterilecek örnek proje (referans projedeki ekip ve iş bölümü). */
    public static ProjeYoneticisi ornekVeriIle(LocalDate bugun) {
        ProjeYoneticisi y = new ProjeYoneticisi();
        Proje p = y.projeOlustur("VY-006 Öğrenci Proje ve Görev Takip Sistemi",
                "Bir proje grubunun görevlerini sorumlu, öncelik ve teslim tarihiyle takip eden uygulama.",
                "Veri Yapıları Grubu");
        Grup g = p.getGrup();
        int ceren = g.uyeEkle("Ceren Çetin").getUyeNo();
        int ebrar = g.uyeEkle("Ebrar Gökçe Bahşi").getUyeNo();
        int gul = g.uyeEkle("Gül Çevik").getUyeNo();
        int ibrahim = g.uyeEkle("İbrahim Halil Yıldırım").getUyeNo();
        g.sorumluAta(ibrahim);

        g.gorevEkle("UML sınıf diyagramını çiz", "Proje, Grup, Görev, Üye ilişkileri",
                bugun.minusDays(10), Oncelik.YUKSEK, GorevDurumu.BITTI, ibrahim);
        g.gorevEkle("Doubly Linked List ile görev CRUD", "Ekle, sil, güncelle, listele",
                bugun.plusDays(2), Oncelik.YUKSEK, GorevDurumu.YAPILIYOR, ibrahim);
        g.gorevEkle("Hash Table ile görev/üye sorgulama", "Görev no ve sorumluya göre O(1) erişim",
                bugun.plusDays(4), Oncelik.ORTA, GorevDurumu.YAPILIYOR, ceren);
        g.gorevEkle("Priority Queue ile tarih/öncelik sıralaması", "Min-heap tabanlı kuyruk",
                bugun.plusDays(5), Oncelik.ORTA, GorevDurumu.BASLAMADI, ebrar);
        g.gorevEkle("Stack ile geri alma mekanizması", "Son işlemleri LIFO ile geri al",
                bugun.plusDays(3), Oncelik.YUKSEK, GorevDurumu.BASLAMADI, gul);
        g.gorevEkle("JavaFX arayüz tasarımı", "Görev listesi, pano ve üye ekranları",
                bugun.plusDays(7), Oncelik.ORTA, GorevDurumu.BASLAMADI, null);
        g.gorevEkle("Proje raporu ve sunum", "README, ekran görüntüleri ve sunum",
                bugun.plusDays(12), Oncelik.DUSUK, GorevDurumu.BASLAMADI, null);
        g.islemGecmisiniTemizle();
        return y;
    }
}
