package com.example.backend.entity;

public enum Status {
    PENDING("Onay bekliyor"),
    APPROVED("Onaylandı"),
    REJECTED("Reddedildi"),
    CANCELLED("İptal edildi"),
    IN_PROGRESS("Şarj ediliyor"),
    COMPLETED("Tamamlandı"),
    NO_SHOW("Gelinmedi"),
    EXPIRED("Süresi doldu");

    private final String label;

    Status(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
