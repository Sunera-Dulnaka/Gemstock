package com.gemstock.stone;

import java.math.BigDecimal;
import java.time.Instant;

import com.gemstock.auth.Seller;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "stones")
public class Stone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private Seller seller;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(name = "gem_type", nullable = false)
    private String gemType;

    @Column(name = "gem_name", nullable = false)
    private String gemName;

    private String color;
    private String shape;

    @Enumerated(EnumType.STRING)
    private Clarity clarity;

    @Column(length = 2)
    private String origin;

    private String treatment;

    @Column(name = "weight_ct", nullable = false, precision = 10, scale = 3)
    private BigDecimal weightCt;

    @Column(nullable = false)
    private int pieces = 1;

    private String dimensions;

    @Column(nullable = false)
    private boolean certified;

    @Column(name = "cert_lab")
    private String certLab;

    @Column(name = "cert_number")
    private String certNumber;

    @Column(name = "certificate_file")
    private String certificateFile;

    @Column(name = "certificate_name")
    private String certificateName;

    @Column(name = "certificate_type")
    private String certificateType;

    @Column(name = "photo_file")
    private String photoFile;

    @Column(name = "photo_type")
    private String photoType;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal price;

    @Column(name = "cost_price", precision = 14, scale = 2)
    private BigDecimal costPrice;

    @Column(name = "sold_price", precision = 14, scale = 2)
    private BigDecimal soldPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StoneStatus status = StoneStatus.AVAILABLE;

    @Column(name = "sold_at")
    private Instant soldAt;

    private String location;

    @Column(length = 2000)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Stone() {
    }

    public Stone(Seller seller) {
        this.seller = seller;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Seller getSeller() { return seller; }
    public String getCode() { return code; }
    public String getGemType() { return gemType; }
    public String getGemName() { return gemName; }
    public String getColor() { return color; }
    public String getShape() { return shape; }
    public Clarity getClarity() { return clarity; }
    public String getOrigin() { return origin; }
    public String getTreatment() { return treatment; }
    public BigDecimal getWeightCt() { return weightCt; }
    public int getPieces() { return pieces; }
    public String getDimensions() { return dimensions; }
    public boolean isCertified() { return certified; }
    public String getCertLab() { return certLab; }
    public String getCertNumber() { return certNumber; }
    public String getCertificateFile() { return certificateFile; }
    public String getCertificateName() { return certificateName; }
    public String getCertificateType() { return certificateType; }
    public String getPhotoFile() { return photoFile; }
    public String getPhotoType() { return photoType; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getCostPrice() { return costPrice; }
    public BigDecimal getSoldPrice() { return soldPrice; }
    public StoneStatus getStatus() { return status; }
    public Instant getSoldAt() { return soldAt; }
    public String getLocation() { return location; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setCode(String code) { this.code = code; }
    public void setGemType(String gemType) { this.gemType = gemType; }
    public void setGemName(String gemName) { this.gemName = gemName; }
    public void setColor(String color) { this.color = color; }
    public void setShape(String shape) { this.shape = shape; }
    public void setClarity(Clarity clarity) { this.clarity = clarity; }
    public void setOrigin(String origin) { this.origin = origin; }
    public void setTreatment(String treatment) { this.treatment = treatment; }
    public void setWeightCt(BigDecimal weightCt) { this.weightCt = weightCt; }
    public void setPieces(int pieces) { this.pieces = pieces; }
    public void setDimensions(String dimensions) { this.dimensions = dimensions; }
    public void setCertified(boolean certified) { this.certified = certified; }
    public void setCertLab(String certLab) { this.certLab = certLab; }
    public void setCertNumber(String certNumber) { this.certNumber = certNumber; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public void setCostPrice(BigDecimal costPrice) { this.costPrice = costPrice; }
    public void setLocation(String location) { this.location = location; }
    public void setNotes(String notes) { this.notes = notes; }

    public void setCertificate(String file, String name, String type) {
        this.certificateFile = file;
        this.certificateName = name;
        this.certificateType = type;
    }

    public void setPhoto(String file, String type) {
        this.photoFile = file;
        this.photoType = type;
    }

    /** Sets when a sold stone was sold; used for demo data and imports of past sales. */
    public void backdateSale(Instant at) {
        if (status == StoneStatus.SOLD) {
            this.soldAt = at;
        }
    }

    /** Moves the stone to a new status, recording when and for how much it sold. */
    public void changeStatus(StoneStatus newStatus, BigDecimal soldFor) {
        this.status = newStatus;
        if (newStatus == StoneStatus.SOLD) {
            this.soldPrice = soldFor != null ? soldFor : price;
            if (soldAt == null) {
                this.soldAt = Instant.now();
            }
        } else {
            this.soldPrice = null;
            this.soldAt = null;
        }
    }
}
