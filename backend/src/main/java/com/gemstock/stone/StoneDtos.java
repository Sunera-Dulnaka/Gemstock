package com.gemstock.stone;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class StoneDtos {

    private StoneDtos() {
    }

    /** What a seller types in when adding or editing a stone. */
    public record StoneRequest(
            @NotBlank(message = "Please enter a stone code") @Size(max = 40, message = "Code is too long") String code,
            @NotBlank(message = "Please choose the gemstone") String gemType,
            @Size(max = 80) String gemName,
            @Size(max = 80) String color,
            @Size(max = 40) String shape,
            Clarity clarity,
            @Pattern(regexp = "^[A-Z]{2}$", message = "Please choose a country of origin") String origin,
            @Size(max = 60) String treatment,
            @NotNull(message = "Please enter the weight in carats")
            @DecimalMin(value = "0.001", message = "Weight must be more than 0 ct")
            @Digits(integer = 7, fraction = 3, message = "Weight can have up to 3 decimals") BigDecimal weightCt,
            @Min(value = 1, message = "Pieces must be at least 1") @Max(10000) Integer pieces,
            @Size(max = 60) String dimensions,
            boolean certified,
            @Size(max = 60) String certLab,
            @Size(max = 80) String certNumber,
            @NotNull(message = "Please enter the price")
            @DecimalMin(value = "0", message = "Price cannot be negative")
            @Digits(integer = 12, fraction = 2, message = "Price can have up to 2 decimals") BigDecimal price,
            @DecimalMin(value = "0", message = "Cost cannot be negative")
            @Digits(integer = 12, fraction = 2, message = "Cost can have up to 2 decimals") BigDecimal costPrice,
            @Size(max = 120) String location,
            @Size(max = 2000, message = "Notes are too long") String notes) {
    }

    public record StatusRequest(
            @NotNull(message = "Please choose a status") StoneStatus status,
            @DecimalMin(value = "0", message = "Sold price cannot be negative") BigDecimal soldPrice) {
    }

    /** Everything about one stone, ready to show. */
    public record StoneResponse(
            Long id, String code,
            String gemType, String gemName, String gemHex,
            String color, String shape, Clarity clarity,
            String origin, String originName, String treatment,
            BigDecimal weightCt, int pieces, String dimensions,
            boolean certified, String certLab, String certNumber,
            boolean hasCertificate, String certificateName, String certificateType,
            boolean hasPhoto,
            BigDecimal price, BigDecimal pricePerCarat, BigDecimal costPrice, BigDecimal soldPrice, String currency,
            StoneStatus status, Instant soldAt,
            String location, String notes,
            Instant createdAt, Instant updatedAt) {

        static BigDecimal perCarat(BigDecimal price, BigDecimal weight) {
            if (price == null || weight == null || weight.signum() == 0) {
                return null;
            }
            return price.divide(weight, 2, RoundingMode.HALF_UP);
        }
    }

    /** A short line for the type-ahead list under the search box. */
    public record StoneSuggestion(Long id, String code, String gemName, String color, BigDecimal weightCt,
                                  BigDecimal price, StoneStatus status) {
    }

    public record NextCodeResponse(String code) {
    }

    public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages,
                                  Totals totals) {
    }

    /** Totals for every stone that matches the current filters, not just this page. */
    public record Totals(long stones, BigDecimal carats, BigDecimal value) {
    }
}
