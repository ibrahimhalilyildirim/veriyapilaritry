package ogrencigorevtakip.ui;

import ogrencigorevtakip.model.Gorev;
import ogrencigorevtakip.model.GorevDurumu;
import ogrencigorevtakip.model.Grup;
import ogrencigorevtakip.model.GrupUyesi;
import ogrencigorevtakip.model.Oncelik;
import ogrencigorevtakip.model.Proje;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.util.Optional;

/** Uygulamadaki tüm diyalog pencereleri. */
final class Diyaloglar {

    /** Görev diyalogundan dönen form verisi. */
    record GorevFormu(String ad, String aciklama, LocalDate teslimTarihi, Oncelik oncelik,
                      GorevDurumu durum, Integer sorumluNo) {
    }

    /** Proje diyalogundan dönen form verisi. */
    record ProjeFormu(String projeAdi, String aciklama, String grupAdi) {
    }

    private static Window sahip;

    private Diyaloglar() {
    }

    static void setSahip(Window pencere) {
        sahip = pencere;
    }

    // ------------------------------------------------------------------ Görev

    static Optional<GorevFormu> gorevDiyalogu(Grup grup, Gorev mevcut, LocalDate bugun) {
        Dialog<GorevFormu> d = new Dialog<>();
        hazirla(d, mevcut == null ? "Yeni Görev" : "Görevi Düzenle (#" + mevcut.getGorevNo() + ")");
        ButtonType kaydet = new ButtonType(mevcut == null ? "Ekle" : "Kaydet", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(kaydet, new ButtonType("İptal", ButtonBar.ButtonData.CANCEL_CLOSE));

        TextField ad = new TextField(mevcut == null ? "" : mevcut.getGorevAdi());
        ad.setPromptText("Örn. Literatür taraması");
        ad.setId("gorevAdiAlani");
        TextArea aciklama = new TextArea(mevcut == null ? "" : mevcut.getAciklama());
        aciklama.setPromptText("İsteğe bağlı açıklama");
        aciklama.setPrefRowCount(3);
        aciklama.setWrapText(true);

        DatePicker tarih = new DatePicker(mevcut == null ? bugun.plusDays(7) : mevcut.getTeslimTarihi());
        tarih.setConverter(tarihCevirici());
        tarih.setPromptText("gg.aa.yyyy");

        ComboBox<Oncelik> oncelik = new ComboBox<>();
        oncelik.getItems().setAll(Oncelik.values());
        oncelik.setValue(mevcut == null ? Oncelik.ORTA : mevcut.getOncelik());

        ComboBox<GorevDurumu> durum = new ComboBox<>();
        durum.getItems().setAll(GorevDurumu.values());
        durum.setValue(mevcut == null ? GorevDurumu.BASLAMADI : mevcut.getGorevDurumu());

        ComboBox<UyeSecimi> sorumlu = new ComboBox<>();
        sorumlu.getItems().add(UyeSecimi.ATANMAMIS);
        for (GrupUyesi u : grup.getUyeler()) {
            sorumlu.getItems().add(new UyeSecimi(u.getUyeNo(), u.getUyeAdi() + (u.sorumluMu() ? " ★" : "")));
        }
        sorumlu.setValue(sorumlu.getItems().stream()
                .filter(s -> mevcut != null && java.util.Objects.equals(s.uyeNo(), mevcut.getSorumluNo()))
                .findFirst().orElse(UyeSecimi.ATANMAMIS));

        for (ComboBox<?> c : new ComboBox<?>[]{oncelik, durum, sorumlu}) c.setMaxWidth(Double.MAX_VALUE);
        tarih.setMaxWidth(Double.MAX_VALUE);

        Label hata = new Label();
        hata.getStyleClass().add("form-hata");

        GridPane g = form();
        g.addRow(0, etiket("Görev adı *"), ad);
        g.addRow(1, etiket("Açıklama"), aciklama);
        g.addRow(2, etiket("Teslim tarihi *"), tarih);
        g.addRow(3, etiket("Öncelik"), oncelik);
        g.addRow(4, etiket("Durum"), durum);
        g.addRow(5, etiket("Sorumlu"), sorumlu);
        g.add(hata, 1, 6);
        d.getDialogPane().setContent(g);

        Node kaydetButonu = d.getDialogPane().lookupButton(kaydet);
        kaydetButonu.disableProperty().bind(Bindings.createBooleanBinding(
                () -> ad.getText().isBlank(), ad.textProperty()));
        // Elle yazılmış tarihi de doğrula.
        kaydetButonu.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            LocalDate t = tarihOku(tarih);
            if (t == null) {
                hata.setText("Geçerli bir teslim tarihi girin (gg.aa.yyyy).");
                e.consume();
            }
        });

        d.setResultConverter(bt -> bt == kaydet
                ? new GorevFormu(ad.getText().trim(), aciklama.getText(), tarihOku(tarih),
                oncelik.getValue(), durum.getValue(), sorumlu.getValue().uyeNo())
                : null);
        Platform.runLater(ad::requestFocus);
        return d.showAndWait();
    }

    /** Sorumlu seçim kutusu öğesi. */
    record UyeSecimi(Integer uyeNo, String ad) {
        static final UyeSecimi ATANMAMIS = new UyeSecimi(null, "— Atanmamış —");

        @Override
        public String toString() {
            return ad;
        }
    }

    // ------------------------------------------------------------------ Proje

    static Optional<ProjeFormu> projeDiyalogu(Proje mevcut) {
        Dialog<ProjeFormu> d = new Dialog<>();
        hazirla(d, mevcut == null ? "Yeni Proje" : "Projeyi Düzenle");
        ButtonType kaydet = new ButtonType(mevcut == null ? "Oluştur" : "Kaydet", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(kaydet, new ButtonType("İptal", ButtonBar.ButtonData.CANCEL_CLOSE));

        TextField ad = new TextField(mevcut == null ? "" : mevcut.getProjeAdi());
        ad.setPromptText("Örn. Veri Yapıları Dönem Projesi");
        TextField grupAdi = new TextField(mevcut == null ? "" : mevcut.getGrup().getGrupAdi());
        grupAdi.setPromptText("Örn. Grup 6");
        TextArea aciklama = new TextArea(mevcut == null ? "" : mevcut.getAciklama());
        aciklama.setPrefRowCount(3);
        aciklama.setWrapText(true);

        GridPane g = form();
        g.addRow(0, etiket("Proje adı *"), ad);
        g.addRow(1, etiket("Grup adı *"), grupAdi);
        g.addRow(2, etiket("Açıklama"), aciklama);
        d.getDialogPane().setContent(g);

        d.getDialogPane().lookupButton(kaydet).disableProperty().bind(Bindings.createBooleanBinding(
                () -> ad.getText().isBlank() || grupAdi.getText().isBlank(),
                ad.textProperty(), grupAdi.textProperty()));
        d.setResultConverter(bt -> bt == kaydet
                ? new ProjeFormu(ad.getText().trim(), aciklama.getText(), grupAdi.getText().trim())
                : null);
        Platform.runLater(ad::requestFocus);
        return d.showAndWait();
    }

    // ------------------------------------------------------------------ Genel

    static Optional<String> metinGir(String baslik, String etiketMetni, String varsayilan) {
        Dialog<String> d = new Dialog<>();
        hazirla(d, baslik);
        ButtonType tamam = new ButtonType("Tamam", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(tamam, new ButtonType("İptal", ButtonBar.ButtonData.CANCEL_CLOSE));
        TextField alan = new TextField(varsayilan == null ? "" : varsayilan);
        GridPane g = form();
        g.addRow(0, etiket(etiketMetni), alan);
        d.getDialogPane().setContent(g);
        d.getDialogPane().lookupButton(tamam).disableProperty()
                .bind(Bindings.createBooleanBinding(() -> alan.getText().isBlank(), alan.textProperty()));
        d.setResultConverter(bt -> bt == tamam ? alan.getText().trim() : null);
        Platform.runLater(alan::requestFocus);
        return d.showAndWait();
    }

    static boolean onayla(String baslik, String mesaj) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        ButtonType evet = new ButtonType("Evet", ButtonBar.ButtonData.OK_DONE);
        ButtonType hayir = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        a.getButtonTypes().setAll(evet, hayir);
        hazirla(a, baslik);
        a.setHeaderText(null);
        a.setContentText(mesaj);
        return a.showAndWait().orElse(hayir) == evet;
    }

    static void hata(String mesaj) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        hazirla(a, "İşlem yapılamadı");
        a.setHeaderText(null);
        a.setContentText(mesaj);
        a.getButtonTypes().setAll(new ButtonType("Tamam", ButtonBar.ButtonData.OK_DONE));
        a.showAndWait();
    }

    // ------------------------------------------------------------------ Yardımcılar

    static StringConverter<LocalDate> tarihCevirici() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate t) {
                return Bicim.tarih(t);
            }

            @Override
            public LocalDate fromString(String s) {
                if (s == null || s.isBlank()) return null;
                try {
                    return LocalDate.parse(s.trim(), Bicim.TARIH);
                } catch (java.time.format.DateTimeParseException e) {
                    return null;
                }
            }
        };
    }

    private static LocalDate tarihOku(DatePicker p) {
        // Editördeki metin esas alınır; takvimden seçim yapıldığında editör de güncellenir.
        return p.getConverter().fromString(p.getEditor().getText());
    }

    private static void hazirla(Dialog<?> d, String baslik) {
        d.setTitle(baslik);
        d.setHeaderText(baslik);
        if (sahip != null) d.initOwner(sahip);
        var css = Diyaloglar.class.getResource("/ogrencigorevtakip/ui/stil.css");
        if (css != null) d.getDialogPane().getStylesheets().add(css.toExternalForm());
    }

    private static GridPane form() {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(10);
        g.getStyleClass().add("form");
        g.setPrefWidth(460);
        javafx.scene.layout.ColumnConstraints c1 = new javafx.scene.layout.ColumnConstraints();
        c1.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        javafx.scene.layout.ColumnConstraints c2 = new javafx.scene.layout.ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        g.getColumnConstraints().addAll(c1, c2);
        return g;
    }

    private static Label etiket(String s) {
        Label l = new Label(s);
        l.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        l.getStyleClass().add("form-etiket");
        return l;
    }
}
