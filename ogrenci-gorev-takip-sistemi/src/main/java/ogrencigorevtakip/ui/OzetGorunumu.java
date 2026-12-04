package ogrencigorevtakip.ui;

import ogrencigorevtakip.model.Gorev;
import ogrencigorevtakip.model.GorevDurumu;
import ogrencigorevtakip.model.Grup;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Map;

/**
 * Proje özeti: sayaç kartları, sıradaki görev (Priority Queue'nun tepesi),
 * acil görev sırası (min-heap sırası) ve işlem geçmişi (Undo Stack).
 */
class OzetGorunumu implements Yenilenebilir {

    private final AnaPencere ana;
    private final ScrollPane kok;

    private final Label toplam = new Label();
    private final Label yapilacak = new Label();
    private final Label devam = new Label();
    private final Label biten = new Label();
    private final Label gecikmis = new Label();

    private final VBox siradakiKutu = new VBox(6);
    private final ListView<Gorev> acilListe = new ListView<>();
    private final ListView<String> gecmisListe = new ListView<>();
    private final Button geriAl = new Button("↶ Son işlemi geri al");

    OzetGorunumu(AnaPencere ana) {
        this.ana = ana;

        HBox kartlar = new HBox(12,
                sayacKarti("Toplam Görev", toplam, "sayac-toplam"),
                sayacKarti("Yapılacak", yapilacak, "sayac-baslamadi"),
                sayacKarti("Devam Ediyor", devam, "sayac-yapiliyor"),
                sayacKarti("Tamamlandı", biten, "sayac-bitti"),
                sayacKarti("Gecikmiş", gecikmis, "sayac-gecikmis"));

        siradakiKutu.getStyleClass().addAll("panel", "siradaki");
        siradakiKutu.setPadding(new Insets(16));

        acilListe.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Gorev g, boolean bos) {
                super.updateItem(g, bos);
                if (bos || g == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label sira = new Label((getIndex() + 1) + ".");
                sira.getStyleClass().add("sira-no");
                Label ad = new Label("#" + g.getGorevNo() + "  " + g.getGorevAdi());
                ad.getStyleClass().add("kart-baslik");
                Label kalan = new Label(Bicim.tarih(g.getTeslimTarihi()) + " · " + Bicim.kalanGunMetni(g, ana.bugun())
                        + " · " + Bicim.sorumluAdi(ana.aktifGrup(), g));
                kalan.getStyleClass().addAll("kart-alt", Bicim.kalanGunStili(g, ana.bugun()));
                VBox orta = new VBox(2, ad, kalan);
                HBox.setHgrow(orta, Priority.ALWAYS);
                HBox h = new HBox(10, sira, orta,
                        Bicim.rozet(g.getOncelik().getEtiket(), Bicim.oncelikStili(g.getOncelik())),
                        Bicim.rozet(g.getGorevDurumu().getEtiket(), Bicim.durumStili(g.getGorevDurumu())));
                h.setAlignment(Pos.CENTER_LEFT);
                setText(null);
                setGraphic(h);
            }
        });
        acilListe.setPlaceholder(new Label("Tamamlanmamış görev yok"));
        acilListe.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) ana.gorevDuzenle(acilListe.getSelectionModel().getSelectedItem());
        });
        acilListe.setPrefHeight(320);

        gecmisListe.setPlaceholder(new Label("Henüz işlem yapılmadı"));
        gecmisListe.setId("islemGecmisi");
        gecmisListe.setPrefHeight(320);
        gecmisListe.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(String s, boolean bos) {
                super.updateItem(s, bos);
                getStyleClass().remove("gecmis-tepe");
                if (bos || s == null) {
                    setText(null);
                    return;
                }
                setText((getIndex() == 0 ? "▸ " : "   ") + s);
                if (getIndex() == 0) getStyleClass().add("gecmis-tepe");
            }
        });
        geriAl.setOnAction(e -> ana.geriAl());

        VBox acil = bolum("Acil Görev Sırası",
                "Tamamlanmamış görevler; teslim tarihi ve önceliğe göre min-heap (Priority Queue) sırasıyla.", acilListe);
        VBox gecmis = bolum("İşlem Geçmişi",
                "Geri alma yığını (Stack): en üstteki işlem ilk geri alınır.", gecmisListe, geriAl);

        GridPane izgara = new GridPane();
        izgara.setHgap(14);
        izgara.setVgap(14);
        javafx.scene.layout.ColumnConstraints c1 = new javafx.scene.layout.ColumnConstraints();
        c1.setPercentWidth(60);
        javafx.scene.layout.ColumnConstraints c2 = new javafx.scene.layout.ColumnConstraints();
        c2.setPercentWidth(40);
        izgara.getColumnConstraints().addAll(c1, c2);
        izgara.add(acil, 0, 0);
        izgara.add(gecmis, 1, 0);

        VBox icerik = new VBox(14, kartlar, siradakiKutu, izgara);
        icerik.setPadding(new Insets(14));
        kok = new ScrollPane(icerik);
        kok.setFitToWidth(true);
        kok.getStyleClass().add("ozet-kaydirma");
    }

    Node getKok() {
        return kok;
    }

    @Override
    public void yenile() {
        Grup grup = ana.aktifGrup();
        if (grup == null) return;
        Map<GorevDurumu, Integer> s = grup.durumSayilari();
        toplam.setText(String.valueOf(grup.gorevSayisi()));
        yapilacak.setText(String.valueOf(s.get(GorevDurumu.BASLAMADI)));
        devam.setText(String.valueOf(s.get(GorevDurumu.YAPILIYOR)));
        biten.setText(String.valueOf(s.get(GorevDurumu.BITTI)));
        gecikmis.setText(String.valueOf(grup.gecikmisGorevSayisi(ana.bugun())));

        siradakiGoreviGoster(grup);
        acilListe.getItems().setAll(grup.acilGorevSirasi());
        List<String> gecmis = grup.islemGecmisi();
        gecmisListe.getItems().setAll(gecmis);
        geriAl.setDisable(gecmis.isEmpty());
    }

    private void siradakiGoreviGoster(Grup grup) {
        siradakiKutu.getChildren().clear();
        Label baslik = new Label("SIRADAKİ GÖREV");
        baslik.getStyleClass().add("panel-baslik");
        Gorev g = grup.siradakiGorev();
        if (g == null) {
            Label l = new Label(grup.gorevSayisi() == 0 ? "Henüz görev eklenmedi." : "Tüm görevler tamamlandı!");
            l.getStyleClass().add("siradaki-ad");
            siradakiKutu.getChildren().addAll(baslik, l);
            return;
        }
        Label ad = new Label("#" + g.getGorevNo() + "  " + g.getGorevAdi());
        ad.getStyleClass().add("siradaki-ad");
        ad.setWrapText(true);
        Label bilgi = new Label("Sorumlu: " + Bicim.sorumluAdi(grup, g) + "    Teslim: " + Bicim.tarih(g.getTeslimTarihi())
                + " (" + Bicim.kalanGunMetni(g, ana.bugun()) + ")");
        bilgi.getStyleClass().add(Bicim.kalanGunStili(g, ana.bugun()));
        HBox rozetler = new HBox(6,
                Bicim.rozet(g.getOncelik().getEtiket() + " öncelik", Bicim.oncelikStili(g.getOncelik())),
                Bicim.rozet(g.getGorevDurumu().getEtiket(), Bicim.durumStili(g.getGorevDurumu())));

        Button ilerlet = new Button(g.getGorevDurumu() == GorevDurumu.BASLAMADI ? "▶ Başla" : "✓ Tamamla");
        ilerlet.getStyleClass().add("birincil");
        ilerlet.setOnAction(e -> ana.durumDegistir(g, g.getGorevDurumu().sonraki()));
        Button duzenle = new Button("Düzenle");
        duzenle.setOnAction(e -> ana.gorevDuzenle(g));
        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        HBox alt = new HBox(8, rozetler, bosluk, duzenle, ilerlet);
        alt.setAlignment(Pos.CENTER_LEFT);

        siradakiKutu.getChildren().addAll(baslik, ad, bilgi, alt);
        if (!g.getAciklama().isBlank()) {
            Label ac = new Label(g.getAciklama());
            ac.getStyleClass().add("soluk");
            ac.setWrapText(true);
            siradakiKutu.getChildren().add(2, ac);
        }
    }

    private static VBox sayacKarti(String baslik, Label deger, String stil) {
        Label b = new Label(baslik);
        b.getStyleClass().add("sayac-baslik");
        deger.getStyleClass().add("sayac-deger");
        VBox v = new VBox(4, b, deger);
        v.getStyleClass().addAll("sayac-karti", stil);
        v.setPadding(new Insets(12, 16, 12, 16));
        HBox.setHgrow(v, Priority.ALWAYS);
        v.setMaxWidth(Double.MAX_VALUE);
        return v;
    }

    private static VBox bolum(String baslik, String aciklama, Node... icerik) {
        Label b = new Label(baslik);
        b.getStyleClass().add("bolum-baslik");
        Label a = new Label(aciklama);
        a.getStyleClass().add("soluk");
        a.setWrapText(true);
        VBox v = new VBox(8, b, a);
        v.getChildren().addAll(icerik);
        v.getStyleClass().add("panel");
        v.setPadding(new Insets(14));
        return v;
    }
}
