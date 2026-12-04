package ogrencigorevtakip.ui;

import ogrencigorevtakip.model.Gorev;
import ogrencigorevtakip.model.GorevDurumu;
import ogrencigorevtakip.model.Grup;
import ogrencigorevtakip.model.GrupUyesi;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/** Grup üyelerinin yönetildiği ekran. Seçili üyenin görevleri sorumlu indeksinden (Hash Table) gelir. */
class UyelerGorunumu implements Yenilenebilir {

    private final AnaPencere ana;
    private final HBox kok = new HBox(14);
    private final TableView<GrupUyesi> tablo = new TableView<>();
    private final ListView<Gorev> gorevListesi = new ListView<>();
    private final Label gorevBasligi = new Label();
    private final Label uyari = new Label();
    private final Button ekle = new Button("+ Üye Ekle");

    UyelerGorunumu(AnaPencere ana) {
        this.ana = ana;
        kok.setPadding(new Insets(14));

        Label baslik = new Label("Grup Üyeleri");
        baslik.getStyleClass().add("bolum-baslik");
        Label bilgi = new Label("Bir grupta " + Grup.MIN_UYE + "–" + Grup.MAKS_UYE + " üye bulunur; biri grup sorumlusudur (★).");
        bilgi.getStyleClass().add("soluk");
        uyari.getStyleClass().add("uyari");
        uyari.setWrapText(true);

        tabloyuHazirla();
        VBox.setVgrow(tablo, Priority.ALWAYS);

        ekle.getStyleClass().add("birincil");
        ekle.setOnAction(e -> uyeEkle());
        Button adDegistir = new Button("Adını Düzenle");
        adDegistir.setOnAction(e -> adDuzenle());
        Button sorumluYap = new Button("★ Sorumlu Yap");
        sorumluYap.setOnAction(e -> sorumluYap());
        Button sil = new Button("Sil");
        sil.getStyleClass().add("tehlike");
        sil.setOnAction(e -> uyeSil());
        for (Button b : List.of(adDegistir, sorumluYap, sil)) {
            b.disableProperty().bind(tablo.getSelectionModel().selectedItemProperty().isNull());
        }
        HBox butonlar = new HBox(8, ekle, adDegistir, sorumluYap, sil);

        VBox sol = new VBox(10, baslik, bilgi, uyari, tablo, butonlar);
        HBox.setHgrow(sol, Priority.ALWAYS);
        sol.setPrefWidth(560);

        gorevBasligi.getStyleClass().add("bolum-baslik");
        gorevListesi.setPlaceholder(new Label("Bu üyeye atanmış görev yok"));
        gorevListesi.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Gorev g, boolean bos) {
                super.updateItem(g, bos);
                if (bos || g == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label ad = new Label("#" + g.getGorevNo() + "  " + g.getGorevAdi());
                ad.setWrapText(true);
                ad.getStyleClass().add("kart-baslik");
                Label alt = new Label(Bicim.tarih(g.getTeslimTarihi()) + " · " + Bicim.kalanGunMetni(g, ana.bugun()));
                alt.getStyleClass().addAll("kart-alt", Bicim.kalanGunStili(g, ana.bugun()));
                Region bosluk = new Region();
                HBox.setHgrow(bosluk, Priority.ALWAYS);
                HBox satir2 = new HBox(6, alt, bosluk, Bicim.rozet(g.getGorevDurumu().getEtiket(), Bicim.durumStili(g.getGorevDurumu())));
                satir2.setAlignment(Pos.CENTER_LEFT);
                VBox v = new VBox(4, ad, satir2);
                v.setMaxWidth(320);
                setText(null);
                setGraphic(v);
            }
        });
        gorevListesi.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) ana.gorevDuzenle(gorevListesi.getSelectionModel().getSelectedItem());
        });
        VBox.setVgrow(gorevListesi, Priority.ALWAYS);
        VBox sag = new VBox(10, gorevBasligi, gorevListesi);
        sag.setPrefWidth(360);
        sag.setMinWidth(300);

        kok.getChildren().addAll(sol, sag);
        tablo.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> gorevleriGoster());
    }

    Node getKok() {
        return kok;
    }

    @Override
    public void yenile() {
        Grup grup = ana.aktifGrup();
        if (grup == null) return;
        Integer seciliNo = tablo.getSelectionModel().getSelectedItem() == null ? null
                : tablo.getSelectionModel().getSelectedItem().getUyeNo();
        tablo.getItems().setAll(grup.getUyeler());
        if (seciliNo != null) {
            tablo.getItems().stream().filter(u -> u.getUyeNo() == seciliNo).findFirst()
                    .ifPresent(u -> tablo.getSelectionModel().select(u));
        }
        tablo.refresh();
        ekle.setDisable(grup.uyeSayisi() >= Grup.MAKS_UYE);

        if (grup.uyeSayisi() < Grup.MIN_UYE) {
            uyari.setText("⚠ Grupta en az " + Grup.MIN_UYE + " üye olmalı (şu an " + grup.uyeSayisi() + ").");
        } else if (grup.getSorumlu() == null) {
            uyari.setText("⚠ Grup sorumlusu atanmamış. Bir üyeyi seçip \"Sorumlu Yap\"a tıklayın.");
        } else if (grup.uyeSayisi() >= Grup.MAKS_UYE) {
            uyari.setText("Grup dolu (en fazla " + Grup.MAKS_UYE + " üye).");
        } else {
            uyari.setText("");
        }
        uyari.setManaged(!uyari.getText().isEmpty());
        gorevleriGoster();
    }

    private void tabloyuHazirla() {
        tablo.setId("uyeTablosu");
        tablo.setPlaceholder(new Label("Henüz üye yok"));
        tablo.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<GrupUyesi, String> no = new TableColumn<>("No");
        no.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getUyeNo())));
        no.setMaxWidth(60);
        TableColumn<GrupUyesi, String> ad = new TableColumn<>("Ad Soyad");
        ad.setCellValueFactory(c -> new SimpleStringProperty((c.getValue().sorumluMu() ? "★ " : "") + c.getValue().getUyeAdi()));
        ad.setPrefWidth(220);
        TableColumn<GrupUyesi, String> rol = new TableColumn<>("Rol");
        rol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRol()));
        rol.setPrefWidth(130);
        TableColumn<GrupUyesi, Number> toplam = new TableColumn<>("Görev");
        toplam.setCellValueFactory(c -> new SimpleObjectProperty<>(gorevleri(c.getValue()).size()));
        toplam.setPrefWidth(70);
        TableColumn<GrupUyesi, String> biten = new TableColumn<>("Tamamlanan");
        biten.setCellValueFactory(c -> {
            List<Gorev> l = gorevleri(c.getValue());
            long b = l.stream().filter(g -> g.getGorevDurumu() == GorevDurumu.BITTI).count();
            return new SimpleStringProperty(b + " / " + l.size());
        });
        biten.setPrefWidth(100);
        List<TableColumn<GrupUyesi, ?>> kolonlar = List.of(no, ad, rol, toplam, biten);
        kolonlar.forEach(k -> {
            k.setSortable(false);
            k.setReorderable(false);
        });
        tablo.getColumns().setAll(kolonlar);
        tablo.setRowFactory(tv -> {
            TableRow<GrupUyesi> r = new TableRow<>() {
                @Override
                protected void updateItem(GrupUyesi u, boolean bos) {
                    super.updateItem(u, bos);
                    getStyleClass().remove("satir-sorumlu");
                    if (!bos && u != null && u.sorumluMu()) getStyleClass().add("satir-sorumlu");
                }
            };
            r.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !r.isEmpty()) adDuzenle();
            });
            return r;
        });
    }

    private List<Gorev> gorevleri(GrupUyesi u) {
        return ana.aktifGrup().sorumluyaGoreGorevler(u.getUyeNo());
    }

    private void gorevleriGoster() {
        GrupUyesi u = tablo.getSelectionModel().getSelectedItem();
        if (u == null || ana.aktifGrup() == null) {
            gorevBasligi.setText("Üyenin görevleri");
            gorevListesi.getItems().clear();
            return;
        }
        gorevBasligi.setText(u.getUyeAdi() + " — görevleri");
        gorevListesi.getItems().setAll(gorevleri(u));
    }

    private void uyeEkle() {
        Grup g = ana.aktifGrup();
        Diyaloglar.metinGir("Üye Ekle", "Ad Soyad", "").ifPresent(ad ->
                ana.islem("Üye eklendi: " + ad, () -> {
                    GrupUyesi yeni = g.uyeEkle(ad);
                    if (g.getSorumlu() == null) {
                        // Grubun henüz sorumlusu yoksa eklenen üye otomatik olarak sorumlu olur.
                        g.sorumluAta(yeni.getUyeNo());
                    }
                }));
    }

    private void adDuzenle() {
        GrupUyesi u = tablo.getSelectionModel().getSelectedItem();
        if (u == null) return;
        Diyaloglar.metinGir("Üye Adını Düzenle", "Ad Soyad", u.getUyeAdi()).ifPresent(ad ->
                ana.islem("Üye adı güncellendi", () -> ana.aktifGrup().uyeAdiGuncelle(u.getUyeNo(), ad)));
    }

    private void sorumluYap() {
        GrupUyesi u = tablo.getSelectionModel().getSelectedItem();
        if (u == null || u.sorumluMu()) return;
        ana.islem(u.getUyeAdi() + " grup sorumlusu yapıldı", () -> ana.aktifGrup().sorumluAta(u.getUyeNo()));
    }

    private void uyeSil() {
        GrupUyesi u = tablo.getSelectionModel().getSelectedItem();
        if (u == null) return;
        int gorevSayisi = gorevleri(u).size();
        String ek = gorevSayisi > 0 ? "\nÜyenin " + gorevSayisi + " görevi sorumlusuz kalacak." : "";
        if (Diyaloglar.onayla("Üyeyi sil", u.getUyeAdi() + " gruptan çıkarılsın mı?" + ek)) {
            ana.islem("Üye silindi: " + u.getUyeAdi(), () -> ana.aktifGrup().uyeSil(u.getUyeNo()));
        }
    }
}
