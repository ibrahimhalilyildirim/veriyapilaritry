package ogrencigorevtakip.ui;

import ogrencigorevtakip.model.Gorev;
import ogrencigorevtakip.model.GorevDurumu;
import ogrencigorevtakip.model.Grup;
import ogrencigorevtakip.model.Proje;
import ogrencigorevtakip.persistence.VeriDeposu;
import ogrencigorevtakip.service.ProjeYoneticisi;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

/** Uygulamanın ana penceresi: sol tarafta projeler, ortada sekmeli görev ekranları. */
public class AnaPencere {

    private final ProjeYoneticisi yonetici;
    private final VeriDeposu depo;
    private final Supplier<LocalDate> bugunSaglayici;

    private final BorderPane kok = new BorderPane();
    private final ListView<Proje> projeListesi = new ListView<>();
    private final TabPane sekmeler = new TabPane();
    private final StackPane icerik = new StackPane();
    private final VBox bosEkran;

    private final Label projeBaslik = new Label();
    private final Label projeAltBaslik = new Label();
    private final Label projeDurumRozeti = new Label();
    private final ProgressBar ilerleme = new ProgressBar(0);
    private final Label ilerlemeYazisi = new Label();
    private final Button geriAlButonu = new Button("↶ Geri Al");

    private final Label durumMesaji = new Label("Hazır");
    private final Label durumOzeti = new Label();
    private final PauseTransition mesajZamanlayici = new PauseTransition(Duration.seconds(5));

    private final OzetGorunumu ozetGorunumu;
    private final GorevListesiGorunumu listeGorunumu;
    private final PanoGorunumu panoGorunumu;
    private final UyelerGorunumu uyelerGorunumu;
    private final List<Yenilenebilir> gorunumler;
    private final Tab listeSekmesi;

    private Proje aktifProje;

    public AnaPencere(ProjeYoneticisi yonetici, VeriDeposu depo, Supplier<LocalDate> bugunSaglayici) {
        this.yonetici = yonetici;
        this.depo = depo;
        this.bugunSaglayici = bugunSaglayici;

        ozetGorunumu = new OzetGorunumu(this);
        listeGorunumu = new GorevListesiGorunumu(this);
        panoGorunumu = new PanoGorunumu(this);
        uyelerGorunumu = new UyelerGorunumu(this);
        gorunumler = List.of(ozetGorunumu, listeGorunumu, panoGorunumu, uyelerGorunumu);

        Tab ozet = new Tab("Özet", ozetGorunumu.getKok());
        listeSekmesi = new Tab("Görev Listesi", listeGorunumu.getKok());
        Tab pano = new Tab("Pano", panoGorunumu.getKok());
        Tab uyeler = new Tab("Grup Üyeleri", uyelerGorunumu.getKok());
        sekmeler.getTabs().addAll(ozet, listeSekmesi, pano, uyeler);
        sekmeler.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        sekmeler.getSelectionModel().select(listeSekmesi);

        bosEkran = bosEkranOlustur();

        VBox merkez = new VBox(projeBasligiOlustur(), sekmeler);
        VBox.setVgrow(sekmeler, Priority.ALWAYS);
        icerik.getChildren().addAll(merkez, bosEkran);

        kok.setTop(ustCubukOlustur());
        kok.setLeft(projePaneliOlustur());
        kok.setCenter(icerik);
        kok.setBottom(durumCubuguOlustur());
        kok.getStyleClass().add("ana-pencere");

        mesajZamanlayici.setOnFinished(e -> durumMesaji.setText("Hazır"));

        projeListesiniYenile(yonetici.getProjeler().isEmpty() ? null : yonetici.getProjeler().get(0));
    }

    public Parent getKok() {
        return kok;
    }

    /** Klavye kısayollarını sahneye bağlar. */
    public void kisayollariBagla(Scene sahne) {
        sahne.getAccelerators().put(new KeyCodeCombination(KeyCode.Z, KeyCombination.SHORTCUT_DOWN), () -> {
            if (!(sahne.getFocusOwner() instanceof TextInputControl)) geriAl();
        });
        sahne.getAccelerators().put(new KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN), this::yeniGorev);
        sahne.getAccelerators().put(new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN), () -> {
            if (aktifProje == null) return;
            sekmeler.getSelectionModel().select(listeSekmesi);
            listeGorunumu.aramayaOdaklan();
        });
    }

    // =====================================================================
    //  Görünümlerin kullandığı ortak işlemler
    // =====================================================================

    Grup aktifGrup() {
        return aktifProje == null ? null : aktifProje.getGrup();
    }

    LocalDate bugun() {
        return bugunSaglayici.get();
    }

    /**
     * Bir veri değişikliğini çalıştırır: hata olursa kullanıcıya gösterir, başarılıysa
     * dosyaya kaydeder, tüm ekranları yeniler ve durum çubuğuna mesaj yazar.
     */
    boolean islem(String basariMesaji, Runnable degisiklik) {
        try {
            degisiklik.run();
        } catch (RuntimeException e) {
            Diyaloglar.hata(e.getMessage() == null ? e.toString() : e.getMessage());
            return false;
        }
        kaydet();
        yenile();
        if (basariMesaji != null) bildir(basariMesaji);
        return true;
    }

    void bildir(String mesaj) {
        durumMesaji.setText(mesaj);
        mesajZamanlayici.playFromStart();
    }

    void yeniGorev() {
        Grup grup = aktifGrup();
        if (grup == null) return;
        Diyaloglar.gorevDiyalogu(grup, null, bugun()).ifPresent(f -> islem("Görev eklendi: " + f.ad(),
                () -> grup.gorevEkle(f.ad(), f.aciklama(), f.teslimTarihi(), f.oncelik(), f.durum(), f.sorumluNo())));
    }

    void gorevDuzenle(Gorev g) {
        Grup grup = aktifGrup();
        if (grup == null || g == null) return;
        Diyaloglar.gorevDiyalogu(grup, g, bugun()).ifPresent(f -> islem("Görev #" + g.getGorevNo() + " güncellendi",
                () -> grup.gorevGuncelle(g.getGorevNo(), f.ad(), f.aciklama(), f.teslimTarihi(), f.oncelik(),
                        f.durum(), f.sorumluNo())));
    }

    void gorevSil(Gorev g) {
        Grup grup = aktifGrup();
        if (grup == null || g == null) return;
        if (Diyaloglar.onayla("Görevi sil", "\"" + g.getGorevAdi() + "\" görevi silinsin mi?\n(Geri Al ile geri getirebilirsiniz.)")) {
            islem("Görev silindi: " + g.getGorevAdi(), () -> grup.gorevSil(g.getGorevNo()));
        }
    }

    void durumDegistir(Gorev g, GorevDurumu yeni) {
        Grup grup = aktifGrup();
        if (grup == null || g == null || g.getGorevDurumu() == yeni) return;
        islem("#" + g.getGorevNo() + " → " + yeni.getEtiket(), () -> grup.gorevDurumuGuncelle(g.getGorevNo(), yeni));
    }

    void geriAl() {
        Grup grup = aktifGrup();
        if (grup == null || !grup.geriAlinabilirMi()) {
            bildir("Geri alınacak işlem yok");
            return;
        }
        String[] aciklama = new String[1];
        islem(null, () -> aciklama[0] = grup.geriAl());
        bildir("Geri alındı: " + aciklama[0]);
    }

    // =====================================================================
    //  Yenileme ve kaydetme
    // =====================================================================

    void yenile() {
        boolean projeVar = aktifProje != null;
        bosEkran.setVisible(!projeVar);
        icerik.getChildren().get(0).setVisible(projeVar);
        if (projeVar) {
            Grup g = aktifProje.getGrup();
            projeBaslik.setText(aktifProje.getProjeAdi());
            String aciklama = aktifProje.getAciklama().isBlank() ? "" : "  ·  " + aktifProje.getAciklama();
            projeAltBaslik.setText(g.getGrupAdi() + "  ·  " + g.uyeSayisi() + " üye" + aciklama);
            projeDurumRozeti.setText(aktifProje.getProjeDurumu().getEtiket());
            projeDurumRozeti.getStyleClass().setAll("rozet", "proje-" + aktifProje.getProjeDurumu().name().toLowerCase(java.util.Locale.ROOT));
            ilerleme.setProgress(g.ilerlemeYuzdesi() / 100.0);
            ilerlemeYazisi.setText("%" + g.ilerlemeYuzdesi() + " tamamlandı");
            geriAlButonu.setDisable(!g.geriAlinabilirMi());
            geriAlButonu.setTooltip(new Tooltip(g.geriAlinabilirMi()
                    ? "Geri al: " + g.islemGecmisi().get(0) + "  (Ctrl+Z)" : "Geri alınacak işlem yok"));
            int gecikmis = g.gecikmisGorevSayisi(bugun());
            durumOzeti.setText(g.gorevSayisi() + " görev  ·  " + g.durumSayilari().get(GorevDurumu.BITTI)
                    + " tamamlandı  ·  " + gecikmis + " gecikmiş");
            for (Yenilenebilir y : gorunumler) y.yenile();
        } else {
            geriAlButonu.setDisable(true);
            durumOzeti.setText("");
        }
        projeListesi.refresh();
    }

    private void kaydet() {
        try {
            depo.kaydet(yonetici);
        } catch (IOException e) {
            bildir("Kaydedilemedi: " + e.getMessage());
        }
    }

    private void projeListesiniYenile(Proje secilecek) {
        projeListesi.getItems().setAll(yonetici.getProjeler());
        if (secilecek != null) {
            projeListesi.getSelectionModel().select(secilecek);
        } else if (!projeListesi.getItems().isEmpty()) {
            projeListesi.getSelectionModel().selectFirst();
        } else {
            aktifProje = null;
            yenile();
        }
    }

    // =====================================================================
    //  Proje işlemleri
    // =====================================================================

    private void yeniProje() {
        Diyaloglar.projeDiyalogu(null).ifPresent(f -> {
            Proje[] p = new Proje[1];
            if (islem("Proje oluşturuldu: " + f.projeAdi(),
                    () -> p[0] = yonetici.projeOlustur(f.projeAdi(), f.aciklama(), f.grupAdi()))) {
                projeListesiniYenile(p[0]);
            }
        });
    }

    private void projeDuzenle() {
        Proje p = aktifProje;
        if (p == null) return;
        Diyaloglar.projeDiyalogu(p).ifPresent(f -> islem("Proje güncellendi", () -> {
            p.setProjeAdi(f.projeAdi());
            p.setAciklama(f.aciklama());
            p.getGrup().setGrupAdi(f.grupAdi());
        }));
    }

    private void projeSil() {
        Proje p = aktifProje;
        if (p == null) return;
        if (Diyaloglar.onayla("Projeyi sil", "\"" + p.getProjeAdi() + "\" projesi ve tüm görevleri kalıcı olarak silinsin mi?\nBu işlem geri alınamaz.")) {
            if (islem("Proje silindi: " + p.getProjeAdi(), () -> yonetici.projeSil(p.getProjeNo()))) {
                aktifProje = null;
                projeListesiniYenile(null);
            }
        }
    }

    // =====================================================================
    //  Arayüz parçaları
    // =====================================================================

    private Region ustCubukOlustur() {
        Label logo = new Label("✓");
        logo.getStyleClass().add("logo");
        Label baslik = new Label("Öğrenci Görev Takip Sistemi");
        baslik.getStyleClass().add("uygulama-baslik");
        Label tarih = new Label(Bicim.UZUN_TARIH.format(bugun()));
        tarih.getStyleClass().add("ust-tarih");

        Button yeniGorevButonu = new Button("+ Yeni Görev");
        yeniGorevButonu.getStyleClass().add("birincil");
        yeniGorevButonu.setTooltip(new Tooltip("Yeni görev ekle (Ctrl+N)"));
        yeniGorevButonu.setOnAction(e -> yeniGorev());
        yeniGorevButonu.disableProperty().bind(projeListesi.getSelectionModel().selectedItemProperty().isNull());

        geriAlButonu.setOnAction(e -> geriAl());
        geriAlButonu.setId("geriAlButonu");

        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        HBox cubuk = new HBox(10, logo, baslik, bosluk, tarih, geriAlButonu, yeniGorevButonu);
        cubuk.setAlignment(Pos.CENTER_LEFT);
        cubuk.getStyleClass().add("ust-cubuk");
        return cubuk;
    }

    private Region projePaneliOlustur() {
        Label baslik = new Label("PROJELER");
        baslik.getStyleClass().add("panel-baslik");

        projeListesi.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Proje p, boolean bos) {
                super.updateItem(p, bos);
                if (bos || p == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label ad = new Label(p.getProjeAdi());
                ad.getStyleClass().add("proje-adi");
                ad.setWrapText(true);
                Grup g = p.getGrup();
                Label alt = new Label(g.gorevSayisi() + " görev · %" + g.ilerlemeYuzdesi() + " tamamlandı");
                alt.getStyleClass().add("proje-alt");
                ProgressBar pb = new ProgressBar(g.ilerlemeYuzdesi() / 100.0);
                pb.setMaxWidth(Double.MAX_VALUE);
                pb.getStyleClass().add("ince-ilerleme");
                VBox kutu = new VBox(3, ad, alt, pb);
                kutu.setMaxWidth(190);
                setText(null);
                setGraphic(kutu);
            }
        });
        projeListesi.getSelectionModel().selectedItemProperty().addListener((obs, eski, yeni) -> {
            aktifProje = yeni;
            yenile();
        });
        projeListesi.setPlaceholder(new Label("Henüz proje yok"));
        VBox.setVgrow(projeListesi, Priority.ALWAYS);

        Button ekle = new Button("+ Yeni Proje");
        ekle.setMaxWidth(Double.MAX_VALUE);
        ekle.setOnAction(e -> yeniProje());
        Button duzenle = new Button("Düzenle");
        duzenle.setOnAction(e -> projeDuzenle());
        Button sil = new Button("Sil");
        sil.getStyleClass().add("tehlike");
        sil.setOnAction(e -> projeSil());
        duzenle.disableProperty().bind(projeListesi.getSelectionModel().selectedItemProperty().isNull());
        sil.disableProperty().bind(projeListesi.getSelectionModel().selectedItemProperty().isNull());
        duzenle.setMaxWidth(Double.MAX_VALUE);
        sil.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(duzenle, Priority.ALWAYS);
        HBox.setHgrow(sil, Priority.ALWAYS);
        HBox alt = new HBox(6, duzenle, sil);

        VBox panel = new VBox(10, baslik, projeListesi, ekle, alt);
        panel.setPadding(new Insets(14));
        panel.setPrefWidth(240);
        panel.getStyleClass().add("proje-paneli");
        return panel;
    }

    private Region projeBasligiOlustur() {
        projeBaslik.getStyleClass().add("proje-baslik");
        projeAltBaslik.getStyleClass().add("proje-alt-baslik");
        HBox baslikSatiri = new HBox(10, projeBaslik, projeDurumRozeti);
        baslikSatiri.setAlignment(Pos.CENTER_LEFT);
        VBox sol = new VBox(4, baslikSatiri, projeAltBaslik);
        HBox.setHgrow(sol, Priority.ALWAYS);

        ilerleme.setPrefWidth(200);
        ilerlemeYazisi.getStyleClass().add("ilerleme-yazisi");
        VBox sag = new VBox(4, ilerlemeYazisi, ilerleme);
        sag.setAlignment(Pos.CENTER_RIGHT);

        HBox kutu = new HBox(20, sol, sag);
        kutu.setAlignment(Pos.CENTER_LEFT);
        kutu.getStyleClass().add("proje-basligi");
        return kutu;
    }

    private VBox bosEkranOlustur() {
        Label simge = new Label("✓");
        simge.getStyleClass().add("bos-simge");
        Label yazi = new Label("Başlamak için bir proje oluşturun");
        yazi.getStyleClass().add("bos-yazi");
        Button b = new Button("+ Yeni Proje");
        b.getStyleClass().add("birincil");
        b.setOnAction(e -> yeniProje());
        VBox v = new VBox(14, simge, yazi, b);
        v.setAlignment(Pos.CENTER);
        v.getStyleClass().add("bos-ekran");
        return v;
    }

    private Region durumCubuguOlustur() {
        durumMesaji.setId("durumMesaji");
        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        Label dosya = new Label("Veri: " + depo.getDosya());
        dosya.getStyleClass().add("soluk");
        HBox h = new HBox(16, durumMesaji, bosluk, durumOzeti, dosya);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("durum-cubugu");
        return h;
    }
}
