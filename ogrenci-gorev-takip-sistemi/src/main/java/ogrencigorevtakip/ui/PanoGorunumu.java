package ogrencigorevtakip.ui;

import ogrencigorevtakip.model.Gorev;
import ogrencigorevtakip.model.GorevDurumu;
import ogrencigorevtakip.model.Grup;
import ogrencigorevtakip.model.SiralamaOlcutu;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Kanban panosu: Yapılacak / Devam Ediyor / Tamamlandı sütunları.
 * Kartlar sürükle-bırak ya da ◀ ▶ butonlarıyla sütunlar arasında taşınır.
 */
class PanoGorunumu implements Yenilenebilir {

    private static final String SURUKLEME_ONEKI = "gorev:";

    private final AnaPencere ana;
    private final HBox kok = new HBox(14);
    private final Map<GorevDurumu, VBox> kartKutulari = new EnumMap<>(GorevDurumu.class);
    private final Map<GorevDurumu, Label> sayaclar = new EnumMap<>(GorevDurumu.class);

    PanoGorunumu(AnaPencere ana) {
        this.ana = ana;
        kok.setPadding(new Insets(14));
        for (GorevDurumu d : GorevDurumu.values()) {
            kok.getChildren().add(sutunOlustur(d));
        }
    }

    Node getKok() {
        return kok;
    }

    @Override
    public void yenile() {
        Grup grup = ana.aktifGrup();
        if (grup == null) return;
        // Her sütun kendi içinde teslim tarihine göre (Priority Queue) sıralı gösterilir.
        List<Gorev> sirali = grup.gorevSirala(SiralamaOlcutu.TESLIM_TARIHI);
        for (GorevDurumu d : GorevDurumu.values()) {
            VBox kutu = kartKutulari.get(d);
            kutu.getChildren().clear();
            int sayi = 0;
            for (Gorev g : sirali) {
                if (g.getGorevDurumu() == d) {
                    kutu.getChildren().add(kartOlustur(grup, g));
                    sayi++;
                }
            }
            if (sayi == 0) {
                Label bos = new Label("Görev yok — kartı buraya sürükleyin");
                bos.getStyleClass().add("pano-bos");
                bos.setMaxWidth(Double.MAX_VALUE);
                kutu.getChildren().add(bos);
            }
            sayaclar.get(d).setText(String.valueOf(sayi));
        }
    }

    private Region sutunOlustur(GorevDurumu durum) {
        Label baslik = new Label(durum.getEtiket());
        baslik.getStyleClass().add("pano-baslik");
        Label sayac = new Label("0");
        sayac.getStyleClass().addAll("rozet", Bicim.durumStili(durum));
        sayaclar.put(durum, sayac);
        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        HBox ust = new HBox(8, baslik, bosluk, sayac);
        ust.setAlignment(Pos.CENTER_LEFT);

        VBox kartlar = new VBox(10);
        kartlar.setPadding(new Insets(2, 4, 8, 2));
        kartKutulari.put(durum, kartlar);
        ScrollPane kaydirma = new ScrollPane(kartlar);
        kaydirma.setFitToWidth(true);
        kaydirma.getStyleClass().add("pano-kaydirma");
        VBox.setVgrow(kaydirma, Priority.ALWAYS);

        VBox sutun = new VBox(10, ust, kaydirma);
        sutun.getStyleClass().addAll("pano-sutun", "sutun-" + durum.name().toLowerCase(java.util.Locale.ROOT));
        sutun.setPadding(new Insets(12));
        HBox.setHgrow(sutun, Priority.ALWAYS);
        sutun.setPrefWidth(300);

        // Sürükle-bırak hedefi
        sutun.setOnDragOver(e -> {
            if (e.getDragboard().hasString() && e.getDragboard().getString().startsWith(SURUKLEME_ONEKI)) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });
        sutun.setOnDragEntered(e -> sutun.getStyleClass().add("surukle-hedef"));
        sutun.setOnDragExited(e -> sutun.getStyleClass().remove("surukle-hedef"));
        sutun.setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
            boolean tamam = false;
            if (db.hasString() && db.getString().startsWith(SURUKLEME_ONEKI)) {
                int no = Integer.parseInt(db.getString().substring(SURUKLEME_ONEKI.length()));
                Gorev g = ana.aktifGrup().gorevAra(no);
                if (g != null) {
                    ana.durumDegistir(g, durum);
                    tamam = true;
                }
            }
            e.setDropCompleted(tamam);
            e.consume();
        });
        return sutun;
    }

    private Node kartOlustur(Grup grup, Gorev g) {
        Label no = new Label("#" + g.getGorevNo());
        no.getStyleClass().add("kart-no");
        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        HBox ust = new HBox(6, no, bosluk, Bicim.rozet(g.getOncelik().getEtiket(), Bicim.oncelikStili(g.getOncelik())));
        ust.setAlignment(Pos.CENTER_LEFT);

        Label ad = new Label(g.getGorevAdi());
        ad.getStyleClass().add("kart-baslik");
        ad.setWrapText(true);

        Label sorumlu = new Label("Sorumlu: " + Bicim.sorumluAdi(grup, g));
        sorumlu.getStyleClass().add("kart-alt");
        Label tarih = new Label(Bicim.tarih(g.getTeslimTarihi()) + "  ·  " + Bicim.kalanGunMetni(g, ana.bugun()));
        tarih.getStyleClass().addAll("kart-alt", Bicim.kalanGunStili(g, ana.bugun()));

        Button geri = new Button("◀");
        geri.getStyleClass().add("kart-buton");
        geri.setTooltip(new Tooltip(g.getGorevDurumu().onceki().getEtiket() + " sütununa taşı"));
        geri.setVisible(g.getGorevDurumu() != GorevDurumu.BASLAMADI);
        geri.setOnAction(e -> ana.durumDegistir(g, g.getGorevDurumu().onceki()));
        Button ileri = new Button("▶");
        ileri.getStyleClass().add("kart-buton");
        ileri.setTooltip(new Tooltip(g.getGorevDurumu().sonraki().getEtiket() + " sütununa taşı"));
        ileri.setVisible(g.getGorevDurumu() != GorevDurumu.BITTI);
        ileri.setOnAction(e -> ana.durumDegistir(g, g.getGorevDurumu().sonraki()));
        Region b2 = new Region();
        HBox.setHgrow(b2, Priority.ALWAYS);
        HBox alt = new HBox(6, tarih, b2, geri, ileri);
        alt.setAlignment(Pos.CENTER_LEFT);

        VBox kart = new VBox(6, ust, ad, sorumlu, alt);
        kart.getStyleClass().add("kart");
        if (g.gecikmisMi(ana.bugun())) kart.getStyleClass().add("kart-gecikmis");
        if (!g.getAciklama().isBlank()) Tooltip.install(kart, new Tooltip(g.getAciklama()));

        kart.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) ana.gorevDuzenle(g);
        });
        kart.setOnDragDetected(e -> {
            Dragboard db = kart.startDragAndDrop(TransferMode.MOVE);
            db.setDragView(kart.snapshot(null, null));
            ClipboardContent c = new ClipboardContent();
            c.putString(SURUKLEME_ONEKI + g.getGorevNo());
            db.setContent(c);
            e.consume();
        });
        return kart;
    }
}
