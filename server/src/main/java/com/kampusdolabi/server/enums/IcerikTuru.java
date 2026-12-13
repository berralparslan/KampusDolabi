package com.kampusdolabi.server.enums;

public enum IcerikTuru {

    ILAN(
        "ilanlar",
        "i.baslik",
        "i.aciklama",
        "i.ilan_durumu",
        "NULL"
    ),

    REELS(
        "reels",
        "NULL",
        "i.aciklama",
        "CASE WHEN i.aktif THEN 'AKTIF' ELSE 'PASIF' END",
        "i.ilan_id"
    ),

    ILAN_YORUM(
        "ilan_yorumlari",
        "NULL",
        "i.yorum",
        "CASE WHEN i.silindi THEN 'SILINDI' WHEN i.gizlendi THEN 'GIZLI' ELSE 'AKTIF' END",
        "i.ilan_id"
    ),

    REELS_YORUM(
        "reels_yorumlari",
        "NULL",
        "i.yorum",
        "CASE WHEN i.silindi THEN 'SILINDI' WHEN i.gizlendi THEN 'GIZLI' ELSE 'AKTIF' END",
        "i.reels_id"
    );

    private final String tablo;
    private final String baslik;
    private final String aciklama;
    private final String durum;
    private final String bagliIcerik;

    IcerikTuru(
            String tablo,
            String baslik,
            String aciklama,
            String durum,
            String bagliIcerik) {

        this.tablo = tablo;
        this.baslik = baslik;
        this.aciklama = aciklama;
        this.durum = durum;
        this.bagliIcerik = bagliIcerik;
    }

    public String tablo() {
        return tablo;
    }

    public String baslik() {
        return baslik;
    }

    public String aciklama() {
        return aciklama;
    }

    public String durum() {
        return durum;
    }

    public String bagliIcerik() {
        return bagliIcerik;
    }
}