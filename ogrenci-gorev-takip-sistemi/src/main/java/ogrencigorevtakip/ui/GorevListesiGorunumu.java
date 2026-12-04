package ogrencigorevtakip.ui;

import ogrencigorevtakip.model.Gorev;
import ogrencigorevtakip.model.GorevDurumu;
import ogrencigorevtakip.model.Grup;
import ogrencigorevtakip.model.GrupUyesi;
import ogrencigorevtakip.model.SiralamaOlcutu;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/** Görevlerin filtrelenip sıralanabildiği tablo görünümü. */
class GorevListesiGorunumu implements Yenilenebilir {

    private static final String TUM_DURUMLAR = "Tüm durumlar";

    private final AnaPencere ana;
    private final VBox kok = new VBox(10);

    private final TextField aramaAlani = new TextField();
    private final ComboBox<String> durumFiltresi = new ComboBox<>();
    private final ComboBox<Diyaloglar.UyeSecimi> sorumluFiltresi = new ComboBox<>();
    private final ComboBox<SiralamaOlcutu> siralama = new ComboBox<>();
    private final CheckBox tamamlananlariGizle = new CheckBox("Tamamlananları gizle");
    private final TableView<Gorev> tablo = new TableView<>();
    private final Label detay = new Label();
    private final Label sonucSayisi = new Label();

    private static final Diyaloglar.UyeSecimi TUM_UYELER = new Diyaloglar.UyeSecimi(-1, "Tüm üyeler");

    private boolean yenileniyor;

    GorevListesiGorunumu(AnaPencere ana) {
        this.ana = ana;
        kok.setPadding(new Insets(14));
        kok.getChildren().addAll(filtreCubuguOlustur(), tabloOlustur(), altCubukOlustur());
        VBox.setVgrow(tablo, Priority.ALWAYS);
    }

    Node getKok() {
        return kok;
    }

    void aramayaOdaklan() {
        aramaAlani.requestFocus();
        aramaAlani.selectAll();
    }

    @Override
    public void yenile() {
        Grup grup = ana.aktifGrup();
        if (grup == null) return;
        yenileniyor = true;
        try {
            sorumluFiltresiniGuncelle(grup);
        } finally {
            yenileniyor = false;
        }
        Gorev secili = tablo.getSelectionModel().getSelectedItem();
        tablo.getItems().setAll(filtrelenmisGorevler(grup));
        if (secili != null && tablo.getItems().contains(secili)) {
            tablo.getSelectionModel().select(secili);
        }
        tablo.refresh();
        sonucSayisi.setText(tablo.getItems().size() + " / " + grup.gorevSayisi() + " görev gösteriliyor");
        detayiGuncelle();
    }

    /**
     * Filtreleme sırası: önce Priority Queue ile sıralanmış liste alınır; metin araması Hash Table
     * (numara) + içerik araması ile, sorumlu filtresi sorumlu indeksinden (Hash Table) yapılır.
     */
    private List<Gorev> filtrelenmisGorevler(Grup grup) {
        List<Gorev> liste = grup.gorevSirala(siralama.getValue());

        String metin = aramaAlani.getText();
        if (metin != null && !metin.isBlank()) {
            Set<Gorev> eslesen = new HashSet<>(grup.gorevAra(metin));
            liste.removeIf(g -> !eslesen.contains(g));
        }
        int durumIndeks = durumFiltresi.getSelectionModel().getSelectedIndex();
        if (durumIndeks > 0) {
            GorevDurumu d = GorevDurumu.values()[durumIndeks - 1];
            liste.removeIf(g -> g.getGorevDurumu() != d);
        }
        Diyaloglar.UyeSecimi uye = sorumluFiltresi.getValue();
        if (uye != null && uye != TUM_UYELER) {
            if (uye.uyeNo() == null) {
                liste.removeIf(g -> g.getSorumluNo() != null);
            } else {
                Set<Gorev> uyeninki = new HashSet<>(grup.sorumluyaGoreGorevler(uye.uyeNo()));
                liste.removeIf(g -> !uyeninki.contains(g));
            }
        }
        if (tamamlananlariGizle.isSelected()) {
            liste.removeIf(g -> g.getGorevDurumu() == GorevDurumu.BITTI);
        }
        return liste;
    }

    private void sorumluFiltresiniGuncelle(Grup grup) {
        Diyaloglar.UyeSecimi onceki = sorumluFiltresi.getValue();
        sorumluFiltresi.getItems().setAll(TUM_UYELER, Diyaloglar.UyeSecimi.ATANMAMIS);
        for (GrupUyesi u : grup.getUyeler()) {
            sorumluFiltresi.getItems().add(new Diyaloglar.UyeSecimi(u.getUyeNo(), u.getUyeAdi()));
        }
        sorumluFiltresi.setValue(sorumluFiltresi.getItems().stream()
                .filter(s -> onceki != null && Objects.equals(s.uyeNo(), onceki.uyeNo()))
                .findFirst().orElse(TUM_UYELER));
    }

    // ------------------------------------------------------------------ Arayüz

    private Region filtreCubuguOlustur() {
        aramaAlani.setPromptText("Ara: görev adı, açıklama veya #numara  (Ctrl+F)");
        aramaAlani.setId("aramaAlani");
        HBox.setHgrow(aramaAlani, Priority.ALWAYS);
        aramaAlani.textProperty().addListener((o, a, b) -> yenile());
        aramaAlani.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) aramaAlani.clear();
        });

        durumFiltresi.getItems().add(TUM_DURUMLAR);
        for (GorevDurumu d : GorevDurumu.values()) durumFiltresi.getItems().add(d.getEtiket());
        durumFiltresi.getSelectionModel().selectFirst();
        durumFiltresi.setOnAction(e -> yenile());

        sorumluFiltresi.setOnAction(e -> {
            if (!yenileniyor) yenile();
        });

        siralama.getItems().setAll(SiralamaOlcutu.values());
        siralama.setValue(SiralamaOlcutu.TESLIM_TARIHI);
        siralama.setOnAction(e -> yenile());

        tamamlananlariGizle.setOnAction(e -> yenile());

        Label sirala = new Label("Sırala:");
        sirala.getStyleClass().add("soluk");
        HBox h = new HBox(8, aramaAlani, durumFiltresi, sorumluFiltresi, sirala, siralama, tamamlananlariGizle);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("filtre-cubugu");
        return h;
    }

    private TableView<Gorev> tabloOlustur() {
        tablo.setId("gorevTablosu");
        tablo.setPlaceholder(new Label("Gösterilecek görev yok. \"+ Yeni Görev\" ile ekleyin."));
        tablo.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Gorev, Number> no = new TableColumn<>("No");
        no.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getGorevNo()));
        no.setCellFactory(c -> metinHucresi(n -> "#" + n, null));
        no.setPrefWidth(55);
        no.setMaxWidth(70);

        TableColumn<Gorev, String> ad = new TableColumn<>("Görev");
        ad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getGorevAdi()));
        ad.setPrefWidth(300);

        TableColumn<Gorev, String> sorumlu = new TableColumn<>("Sorumlu");
        sorumlu.setCellValueFactory(c -> new SimpleStringProperty(Bicim.sorumluAdi(ana.aktifGrup(), c.getValue())));
        sorumlu.setPrefWidth(170);

        TableColumn<Gorev, Gorev> oncelik = new TableColumn<>("Öncelik");
        oncelik.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        oncelik.setCellFactory(c -> rozetHucresi(g -> Bicim.rozet(g.getOncelik().getEtiket(), Bicim.oncelikStili(g.getOncelik()))));
        oncelik.setPrefWidth(90);

        TableColumn<Gorev, LocalDate> teslim = new TableColumn<>("Teslim Tarihi");
        teslim.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTeslimTarihi()));
        teslim.setCellFactory(c -> metinHucresi(Bicim::tarih, null));
        teslim.setPrefWidth(110);

        TableColumn<Gorev, Gorev> kalan = new TableColumn<>("Kalan");
        kalan.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        kalan.setCellFactory(c -> metinHucresi(g -> Bicim.kalanGunMetni(g, ana.bugun()),
                g -> Bicim.kalanGunStili(g, ana.bugun())));
        kalan.setPrefWidth(120);

        TableColumn<Gorev, Gorev> durum = new TableColumn<>("Durum");
        durum.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        durum.setCellFactory(c -> rozetHucresi(g -> Bicim.rozet(g.getGorevDurumu().getEtiket(), Bicim.durumStili(g.getGorevDurumu()))));
        durum.setPrefWidth(120);

        List<TableColumn<Gorev, ?>> kolonlar = List.of(no, ad, sorumlu, oncelik, teslim, kalan, durum);
        for (TableColumn<Gorev, ?> k : kolonlar) {
            k.setSortable(false); // sıralama Priority Queue ile yapılır
            k.setReorderable(false);
        }
        tablo.getColumns().setAll(kolonlar);

        tablo.setRowFactory(tv -> {
            TableRow<Gorev> satir = new TableRow<>() {
                @Override
                protected void updateItem(Gorev g, boolean bos) {
                    super.updateItem(g, bos);
                    getStyleClass().removeAll("satir-gecikmis", "satir-bitti");
                    if (!bos && g != null) {
                        if (g.gecikmisMi(ana.bugun())) getStyleClass().add("satir-gecikmis");
                        if (g.getGorevDurumu() == GorevDurumu.BITTI) getStyleClass().add("satir-bitti");
                    }
                }
            };
            satir.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !satir.isEmpty()) {
                    ana.gorevDuzenle(satir.getItem());
                }
            });
            satir.emptyProperty().addListener((o, a, bos) -> satir.setContextMenu(bos ? null : satirMenusu(satir)));
            return satir;
        });

        tablo.setOnKeyPressed(e -> {
            Gorev g = tablo.getSelectionModel().getSelectedItem();
            if (g == null) return;
            if (e.getCode() == KeyCode.DELETE) ana.gorevSil(g);
            else if (e.getCode() == KeyCode.ENTER) ana.gorevDuzenle(g);
        });
        tablo.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> detayiGuncelle());
        return tablo;
    }

    private ContextMenu satirMenusu(TableRow<Gorev> satir) {
        MenuItem duzenle = new MenuItem("Düzenle…");
        duzenle.setOnAction(e -> ana.gorevDuzenle(satir.getItem()));
        Menu durumMenusu = new Menu("Durumu değiştir");
        for (GorevDurumu d : GorevDurumu.values()) {
            MenuItem mi = new MenuItem(d.getEtiket());
            mi.setOnAction(e -> ana.durumDegistir(satir.getItem(), d));
            durumMenusu.getItems().add(mi);
        }
        MenuItem sil = new MenuItem("Sil");
        sil.setOnAction(e -> ana.gorevSil(satir.getItem()));
        return new ContextMenu(duzenle, durumMenusu, new SeparatorMenuItem(), sil);
    }

    private Region altCubukOlustur() {
        Button ekle = new Button("+ Ekle");
        ekle.getStyleClass().add("birincil");
        ekle.setOnAction(e -> ana.yeniGorev());
        Button duzenle = new Button("Düzenle");
        duzenle.setOnAction(e -> ana.gorevDuzenle(tablo.getSelectionModel().getSelectedItem()));
        Button sil = new Button("Sil");
        sil.getStyleClass().add("tehlike");
        sil.setOnAction(e -> ana.gorevSil(tablo.getSelectionModel().getSelectedItem()));
        Button geri = new Button("◀ Önceki durum");
        geri.setOnAction(e -> {
            Gorev g = tablo.getSelectionModel().getSelectedItem();
            if (g != null) ana.durumDegistir(g, g.getGorevDurumu().onceki());
        });
        Button ileri = new Button("Sonraki durum ▶");
        ileri.setId("ilerletButonu");
        ileri.setOnAction(e -> {
            Gorev g = tablo.getSelectionModel().getSelectedItem();
            if (g != null) ana.durumDegistir(g, g.getGorevDurumu().sonraki());
        });
        for (Button b : List.of(duzenle, sil, geri, ileri)) {
            b.disableProperty().bind(tablo.getSelectionModel().selectedItemProperty().isNull());
        }

        detay.getStyleClass().add("detay");
        detay.setWrapText(true);
        detay.setMaxWidth(Double.MAX_VALUE);
        sonucSayisi.getStyleClass().add("soluk");

        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        HBox butonlar = new HBox(8, ekle, duzenle, sil, bosluk, sonucSayisi, geri, ileri);
        butonlar.setAlignment(Pos.CENTER_LEFT);
        return new VBox(8, detay, butonlar);
    }

    private void detayiGuncelle() {
        Gorev g = tablo.getSelectionModel().getSelectedItem();
        if (g == null) {
            detay.setText("Ayrıntı için bir görev seçin. Çift tıklayarak düzenleyebilir, sağ tıklayarak durumunu değiştirebilirsiniz.");
            detay.getStyleClass().add("soluk");
            return;
        }
        detay.getStyleClass().remove("soluk");
        String aciklama = g.getAciklama().isBlank() ? "(açıklama yok)" : g.getAciklama();
        detay.setText("#" + g.getGorevNo() + " " + g.getGorevAdi() + " — " + aciklama);
    }

    // ------------------------------------------------------------------ Hücre fabrikaları

    private static <T> TableCell<Gorev, T> metinHucresi(Function<T, String> metin, Function<T, String> stil) {
        return new TableCell<>() {
            private String eskiStil;

            @Override
            protected void updateItem(T deger, boolean bos) {
                super.updateItem(deger, bos);
                if (eskiStil != null) getStyleClass().remove(eskiStil);
                eskiStil = null;
                if (bos || deger == null) {
                    setText(null);
                    return;
                }
                setText(metin.apply(deger));
                if (stil != null) {
                    eskiStil = stil.apply(deger);
                    getStyleClass().add(eskiStil);
                }
            }
        };
    }

    private static TableCell<Gorev, Gorev> rozetHucresi(Function<Gorev, Label> rozet) {
        return new TableCell<>() {
            @Override
            protected void updateItem(Gorev g, boolean bos) {
                super.updateItem(g, bos);
                setText(null);
                setGraphic(bos || g == null ? null : rozet.apply(g));
            }
        };
    }
}
