package ogrencigorevtakip.model;

import ogrencigorevtakip.datastructures.CiftYonluBagliListe;
import ogrencigorevtakip.datastructures.GeriAlYigini;
import ogrencigorevtakip.datastructures.HashTablosu;
import ogrencigorevtakip.datastructures.OncelikKuyrugu;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Bir projenin grubu: görevleri ve üyeleri yönetir.
 * <p>
 * Kullanılan veri yapıları:
 * <ul>
 *   <li>{@link CiftYonluBagliListe} — görev ve üye listelerinin kendisi (CRUD)</li>
 *   <li>{@link HashTablosu} — görev no / üye no / sorumlu no ile O(1) sorgulama</li>
 *   <li>{@link OncelikKuyrugu} — teslim tarihi / önceliğe göre sıralama ve "sıradaki görev"</li>
 *   <li>{@link GeriAlYigini} — yapılan işlemlerin geri alınması</li>
 * </ul>
 */
public class Grup {

    public static final int MIN_UYE = 2;
    public static final int MAKS_UYE = 4;
    public static final int GERI_AL_KAPASITESI = 50;

    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    private String grupAdi;

    private final CiftYonluBagliListe<Gorev> gorevler = new CiftYonluBagliListe<>();
    private final CiftYonluBagliListe<GrupUyesi> uyeler = new CiftYonluBagliListe<>();

    private final HashTablosu<Integer, Gorev> gorevIndeksi = new HashTablosu<>();
    private final HashTablosu<Integer, GrupUyesi> uyeIndeksi = new HashTablosu<>();
    /** sorumluNo → o üyenin görevleri */
    private final HashTablosu<Integer, CiftYonluBagliListe<Gorev>> sorumluIndeksi = new HashTablosu<>();

    private final GeriAlYigini<GeriAlinabilirIslem> geriAlYigini = new GeriAlYigini<>(GERI_AL_KAPASITESI);

    private int gorevNoSayac = 0;
    private int uyeNoSayac = 0;

    public Grup(String grupAdi) {
        setGrupAdi(grupAdi);
    }

    // =====================================================================
    //  GÖREV İŞLEMLERİ (CRUD)
    // =====================================================================

    /** Yeni görev ekler ve otomatik görev numarası atar (UML: gorevEkle). */
    public Gorev gorevEkle(String gorevAdi, String aciklama, LocalDate teslimTarihi,
                           Oncelik oncelik, GorevDurumu durum, Integer sorumluNo) {
        sorumluGecerliMi(sorumluNo);
        Gorev gorev = new Gorev(gorevNoSayac + 1, gorevAdi, aciklama, teslimTarihi, oncelik, durum, sorumluNo);
        gorevNoSayac++;
        gorevler.sonaEkle(gorev);
        indekslereEkle(gorev);
        islemKaydet("Görev eklendi: #" + gorev.getGorevNo() + " " + gorev.getGorevAdi(), () -> {
            gorevler.sil(gorev);
            indekslerdenCikar(gorev);
        });
        return gorev;
    }

    /** Görevi numarasıyla siler (UML: gorevSil). */
    public Gorev gorevSil(int gorevNo) {
        Gorev gorev = gorevGetirVeyaHata(gorevNo);
        int konum = gorevler.indeksBul(g -> g == gorev);
        gorevler.indekstenSil(konum);
        indekslerdenCikar(gorev);
        islemKaydet("Görev silindi: #" + gorevNo + " " + gorev.getGorevAdi(), () -> {
            gorevler.arayaEkle(Math.min(konum, gorevler.boyut()), gorev);
            indekslereEkle(gorev);
        });
        return gorev;
    }

    /** Görevin tüm alanlarını günceller (UML: gorevGuncelle). */
    public void gorevGuncelle(int gorevNo, String gorevAdi, String aciklama, LocalDate teslimTarihi,
                              Oncelik oncelik, GorevDurumu durum, Integer sorumluNo) {
        Gorev gorev = gorevGetirVeyaHata(gorevNo);
        sorumluGecerliMi(sorumluNo);
        // Önce yeni değerleri bir kopyada doğrula; hata olursa görev bozulmasın.
        Gorev yeni = new Gorev(gorevNo, gorevAdi, aciklama, teslimTarihi, oncelik, durum, sorumluNo);
        Gorev eski = gorev.kopya();
        alanlariUygula(gorev, yeni);
        islemKaydet("Görev güncellendi: #" + gorevNo + " " + eski.getGorevAdi(), () -> alanlariUygula(gorev, eski));
    }

    /** Sadece görevin durumunu değiştirir. Aynı durumsa hiçbir şey yapmaz. */
    public void gorevDurumuGuncelle(int gorevNo, GorevDurumu yeniDurum) {
        Gorev gorev = gorevGetirVeyaHata(gorevNo);
        GorevDurumu eskiDurum = gorev.getGorevDurumu();
        if (eskiDurum == yeniDurum) return;
        gorev.gorevGuncelle(yeniDurum);
        islemKaydet("Görev #" + gorevNo + ": " + eskiDurum.getEtiket() + " → " + yeniDurum.getEtiket(),
                () -> gorev.gorevGuncelle(eskiDurum));
    }

    // =====================================================================
    //  SORGULAMA (Hash Table)
    // =====================================================================

    /** Görev numarasıyla O(1) arama (UML: gorevAra). Bulunamazsa null. */
    public Gorev gorevAra(int gorevNo) {
        return gorevIndeksi.ara(gorevNo);
    }

    /**
     * Metinle arama: metin bir sayıysa (ya da "#5" gibiyse) önce numara ile hash tablosunda
     * aranır, ardından ad/açıklamada büyük-küçük harf duyarsız içerme araması yapılır.
     */
    public List<Gorev> gorevAra(String metin) {
        if (metin == null || metin.isBlank()) {
            return gorevler.listeyeDonustur();
        }
        String aranan = normalize(metin);
        List<Gorev> sonuc = new ArrayList<>();
        String sayiKismi = aranan.startsWith("#") ? aranan.substring(1) : aranan;
        if (sayiKismi.matches("\\d{1,9}")) {
            Gorev g = gorevAra(Integer.parseInt(sayiKismi));
            if (g != null) sonuc.add(g);
        }
        for (Gorev g : gorevler) {
            if (!sonuc.contains(g) && (normalize(g.getGorevAdi()).contains(aranan)
                    || normalize(g.getAciklama()).contains(aranan))) {
                sonuc.add(g);
            }
        }
        return sonuc;
    }

    /** Bir üyenin sorumlu olduğu görevler — sorumlu indeksinden O(1) erişim. */
    public List<Gorev> sorumluyaGoreGorevler(int uyeNo) {
        CiftYonluBagliListe<Gorev> liste = sorumluIndeksi.ara(uyeNo);
        return liste == null ? new ArrayList<>() : liste.listeyeDonustur();
    }

    public List<Gorev> durumaGoreGorevler(GorevDurumu durum) {
        return gorevler.filtrele(g -> g.getGorevDurumu() == durum).listeyeDonustur();
    }

    // =====================================================================
    //  SIRALAMA (Priority Queue / Min-Heap)
    // =====================================================================

    /** Görevleri verilen ölçüte göre sıralar (UML: gorevSirala). */
    public List<Gorev> gorevSirala(SiralamaOlcutu olcut) {
        if (olcut == null || olcut.getKarsilastirici() == null) {
            return gorevler.listeyeDonustur();
        }
        OncelikKuyrugu<Gorev> kuyruk = new OncelikKuyrugu<>(olcut.getKarsilastirici());
        for (Gorev g : gorevler) {
            kuyruk.ekle(g);
        }
        List<Gorev> sonuc = new ArrayList<>(kuyruk.boyut());
        while (!kuyruk.bosMu()) {
            sonuc.add(kuyruk.cikar());
        }
        return sonuc;
    }

    /** Tamamlanmamış görevlerin acillik sırası (önce teslim tarihi, sonra öncelik). */
    public List<Gorev> acilGorevSirasi() {
        return tamamlanmamisKuyruk().siraliListe();
    }

    /** Sıradaki en acil tamamlanmamış görev; yoksa null. */
    public Gorev siradakiGorev() {
        OncelikKuyrugu<Gorev> kuyruk = tamamlanmamisKuyruk();
        return kuyruk.bosMu() ? null : kuyruk.bak();
    }

    private OncelikKuyrugu<Gorev> tamamlanmamisKuyruk() {
        OncelikKuyrugu<Gorev> kuyruk = new OncelikKuyrugu<>(SiralamaOlcutu.TESLIM_TARIHI.getKarsilastirici());
        for (Gorev g : gorevler) {
            if (g.getGorevDurumu() != GorevDurumu.BITTI) {
                kuyruk.ekle(g);
            }
        }
        return kuyruk;
    }

    // =====================================================================
    //  GERİ ALMA (Stack)
    // =====================================================================

    /** Son işlemi geri alır (UML: gorevDurumuGeriAl). Açıklamasını döner; yığın boşsa null. */
    public String geriAl() {
        if (geriAlYigini.isEmpty()) return null;
        GeriAlinabilirIslem islem = geriAlYigini.pop();
        islem.geriAl();
        return islem.aciklama();
    }

    /** UML'deki adıyla geri alma. */
    public String gorevDurumuGeriAl() {
        return geriAl();
    }

    public boolean geriAlinabilirMi() {
        return !geriAlYigini.isEmpty();
    }

    /** En son yapılan işlem en başta olacak şekilde işlem geçmişi. */
    public List<String> islemGecmisi() {
        List<String> liste = new ArrayList<>();
        for (GeriAlinabilirIslem i : geriAlYigini.tepedenListe()) {
            liste.add(i.aciklama());
        }
        return liste;
    }

    public void islemGecmisiniTemizle() {
        geriAlYigini.temizle();
    }

    // =====================================================================
    //  ÜYE İŞLEMLERİ
    // =====================================================================

    /** Yeni üye ekler (UML: uyeEkle). Grup en fazla {@value #MAKS_UYE} kişidir. */
    public GrupUyesi uyeEkle(String uyeAdi) {
        if (uyeler.boyut() >= MAKS_UYE) {
            throw new IllegalStateException("Bir grupta en fazla " + MAKS_UYE + " üye olabilir.");
        }
        GrupUyesi uye = new GrupUyesi(uyeNoSayac + 1, uyeAdi);
        uyeNoSayac++;
        uyeler.sonaEkle(uye);
        uyeIndeksi.ekle(uye.getUyeNo(), uye);
        int no = uye.getUyeNo();
        // Sorumlu atamaları üye nesnesini değiştirebildiği için geri alma numara üzerinden yapılır.
        islemKaydet("Üye eklendi: " + uye.getUyeAdi(), () -> {
            uyeler.ilkiniSil(u -> u.getUyeNo() == no);
            uyeIndeksi.sil(no);
        });
        return uye;
    }

    /** Üyeyi siler (UML: uyeSil). Üyenin görevleri sorumlusuz kalır. */
    public GrupUyesi uyeSil(int uyeNo) {
        GrupUyesi uye = uyeIndeksi.ara(uyeNo);
        if (uye == null) {
            throw new IllegalArgumentException("Üye bulunamadı: " + uyeNo);
        }
        int konum = uyeler.indeksBul(u -> u == uye);
        List<Gorev> gorevleri = sorumluyaGoreGorevler(uyeNo);
        uyeler.indekstenSil(konum);
        uyeIndeksi.sil(uyeNo);
        for (Gorev g : gorevleri) {
            sorumluDegistir(g, null);
        }
        islemKaydet("Üye silindi: " + uye.getUyeAdi(), () -> {
            uyeler.arayaEkle(Math.min(konum, uyeler.boyut()), uye);
            uyeIndeksi.ekle(uyeNo, uye);
            for (Gorev g : gorevleri) {
                sorumluDegistir(g, uyeNo);
            }
        });
        return uye;
    }

    public void uyeAdiGuncelle(int uyeNo, String yeniAd) {
        GrupUyesi uye = uyeIndeksi.ara(uyeNo);
        if (uye == null) {
            throw new IllegalArgumentException("Üye bulunamadı: " + uyeNo);
        }
        String eskiAd = uye.getUyeAdi();
        uye.setUyeAdi(yeniAd);
        islemKaydet("Üye adı değişti: " + eskiAd + " → " + uye.getUyeAdi(),
                () -> uyeIndeksi.ara(uyeNo).setUyeAdi(eskiAd));
    }

    /** Üyeyi grup sorumlusu yapar; varsa eski sorumlu normal üyeye döner. */
    public void sorumluAta(int uyeNo) {
        if (uyeIndeksi.ara(uyeNo) == null) {
            throw new IllegalArgumentException("Üye bulunamadı: " + uyeNo);
        }
        GrupSorumlusu eski = getSorumlu();
        if (eski != null && eski.getUyeNo() == uyeNo) return;
        sorumluyuDegistir(uyeNo);
        Integer eskiNo = eski == null ? null : eski.getUyeNo();
        islemKaydet("Grup sorumlusu: " + uyeIndeksi.ara(uyeNo).getUyeAdi(), () -> sorumluyuDegistir(eskiNo));
    }

    public GrupSorumlusu getSorumlu() {
        GrupUyesi u = uyeler.bul(GrupUyesi::sorumluMu);
        return (GrupSorumlusu) u;
    }

    public GrupUyesi uyeAra(int uyeNo) {
        return uyeIndeksi.ara(uyeNo);
    }

    /** Üye sayısı UML'deki (2..4) çokluğunu sağlıyor mu? */
    public boolean uyeSayisiGecerliMi() {
        return uyeler.boyut() >= MIN_UYE && uyeler.boyut() <= MAKS_UYE;
    }

    // =====================================================================
    //  İSTATİSTİK
    // =====================================================================

    public Map<GorevDurumu, Integer> durumSayilari() {
        Map<GorevDurumu, Integer> sayilar = new EnumMap<>(GorevDurumu.class);
        for (GorevDurumu d : GorevDurumu.values()) sayilar.put(d, 0);
        for (Gorev g : gorevler) sayilar.merge(g.getGorevDurumu(), 1, Integer::sum);
        return sayilar;
    }

    public int gecikmisGorevSayisi(LocalDate bugun) {
        return gorevler.filtrele(g -> g.gecikmisMi(bugun)).boyut();
    }

    /** Tamamlanan görevlerin yüzdesi (0..100). */
    public int ilerlemeYuzdesi() {
        if (gorevler.bosMu()) return 0;
        return (int) Math.round(100.0 * durumSayilari().get(GorevDurumu.BITTI) / gorevler.boyut());
    }

    // =====================================================================
    //  YÜKLEME (dosyadan okuma; geri alma kaydı oluşturmaz)
    // =====================================================================

    /** Kayıtlı bir görevi numarasını koruyarak ekler. */
    public void gorevYukle(Gorev gorev) {
        if (gorevIndeksi.anahtarVarMi(gorev.getGorevNo())) {
            throw new IllegalArgumentException("Aynı numaralı görev zaten var: " + gorev.getGorevNo());
        }
        gorevler.sonaEkle(gorev);
        indekslereEkle(gorev);
        gorevNoSayac = Math.max(gorevNoSayac, gorev.getGorevNo());
    }

    /** Kayıtlı bir üyeyi numarasını koruyarak ekler. */
    public void uyeYukle(GrupUyesi uye) {
        if (uyeIndeksi.anahtarVarMi(uye.getUyeNo())) {
            throw new IllegalArgumentException("Aynı numaralı üye zaten var: " + uye.getUyeNo());
        }
        if (uye.sorumluMu() && getSorumlu() != null) {
            uye = new GrupUyesi(uye.getUyeNo(), uye.getUyeAdi());
        }
        uyeler.sonaEkle(uye);
        uyeIndeksi.ekle(uye.getUyeNo(), uye);
        uyeNoSayac = Math.max(uyeNoSayac, uye.getUyeNo());
    }

    public void sayaclariAyarla(int gorevNoSayac, int uyeNoSayac) {
        this.gorevNoSayac = Math.max(this.gorevNoSayac, gorevNoSayac);
        this.uyeNoSayac = Math.max(this.uyeNoSayac, uyeNoSayac);
    }

    // =====================================================================
    //  GETTER / SETTER
    // =====================================================================

    public String getGrupAdi() {
        return grupAdi;
    }

    public void setGrupAdi(String grupAdi) {
        if (grupAdi == null || grupAdi.isBlank()) {
            throw new IllegalArgumentException("Grup adı boş olamaz");
        }
        this.grupAdi = grupAdi.trim();
    }

    /** Görevler eklenme sırasıyla (bağlı liste sırası). */
    public List<Gorev> getGorevler() {
        return gorevler.listeyeDonustur();
    }

    public List<GrupUyesi> getUyeler() {
        return uyeler.listeyeDonustur();
    }

    public int gorevSayisi() {
        return gorevler.boyut();
    }

    public int uyeSayisi() {
        return uyeler.boyut();
    }

    public int getGorevNoSayac() {
        return gorevNoSayac;
    }

    public int getUyeNoSayac() {
        return uyeNoSayac;
    }

    // =====================================================================
    //  YARDIMCI METOTLAR
    // =====================================================================

    private void islemKaydet(String aciklama, Runnable geriAl) {
        geriAlYigini.push(GeriAlinabilirIslem.of(aciklama, geriAl));
    }

    private Gorev gorevGetirVeyaHata(int gorevNo) {
        Gorev g = gorevIndeksi.ara(gorevNo);
        if (g == null) {
            throw new IllegalArgumentException("Görev bulunamadı: #" + gorevNo);
        }
        return g;
    }

    private void sorumluGecerliMi(Integer sorumluNo) {
        if (sorumluNo != null && !uyeIndeksi.anahtarVarMi(sorumluNo)) {
            throw new IllegalArgumentException("Sorumlu üye bulunamadı: " + sorumluNo);
        }
    }

    private void indekslereEkle(Gorev g) {
        gorevIndeksi.ekle(g.getGorevNo(), g);
        sorumluIndeksineEkle(g);
    }

    private void indekslerdenCikar(Gorev g) {
        gorevIndeksi.sil(g.getGorevNo());
        sorumluIndeksindenCikar(g);
    }

    private void sorumluIndeksineEkle(Gorev g) {
        if (g.getSorumluNo() == null) return;
        CiftYonluBagliListe<Gorev> liste = sorumluIndeksi.ara(g.getSorumluNo());
        if (liste == null) {
            liste = new CiftYonluBagliListe<>();
            sorumluIndeksi.ekle(g.getSorumluNo(), liste);
        }
        liste.sonaEkle(g);
    }

    private void sorumluIndeksindenCikar(Gorev g) {
        if (g.getSorumluNo() == null) return;
        CiftYonluBagliListe<Gorev> liste = sorumluIndeksi.ara(g.getSorumluNo());
        if (liste != null) {
            liste.ilkiniSil(x -> x == g);
            if (liste.bosMu()) sorumluIndeksi.sil(g.getSorumluNo());
        }
    }

    private void sorumluDegistir(Gorev g, Integer yeniSorumlu) {
        sorumluIndeksindenCikar(g);
        g.setSorumluNo(yeniSorumlu);
        sorumluIndeksineEkle(g);
    }

    private void alanlariUygula(Gorev hedef, Gorev kaynak) {
        sorumluIndeksindenCikar(hedef);
        hedef.alanlariKopyala(kaynak);
        sorumluIndeksineEkle(hedef);
    }

    /** Sorumluluğu verilen üyeye taşır (null ise kimse sorumlu olmaz). Geri alma kaydı tutmaz. */
    private void sorumluyuDegistir(Integer yeniSorumluNo) {
        GrupSorumlusu eski = getSorumlu();
        if (eski != null) {
            uyeNesnesiniDegistir(eski, new GrupUyesi(eski.getUyeNo(), eski.getUyeAdi()));
        }
        if (yeniSorumluNo != null) {
            GrupUyesi hedef = uyeIndeksi.ara(yeniSorumluNo);
            if (hedef != null) {
                uyeNesnesiniDegistir(hedef, new GrupSorumlusu(hedef.getUyeNo(), hedef.getUyeAdi()));
            }
        }
    }

    private void uyeNesnesiniDegistir(GrupUyesi eski, GrupUyesi yeni) {
        int konum = uyeler.indeksBul(u -> u == eski);
        uyeler.degistir(konum, yeni);
        uyeIndeksi.ekle(yeni.getUyeNo(), yeni);
    }

    private static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(TR);
    }
}
