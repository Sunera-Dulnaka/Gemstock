package com.gemstock.speech;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;

import com.gemstock.stone.Clarity;
import com.gemstock.stone.StoneDtos.StoneResponse;
import com.gemstock.stone.StoneStatus;

/** Turns a stone into a short sentence a seller can listen to while holding the stone. */
public final class SpeechText {

    private SpeechText() {
    }

    public static String describe(StoneResponse s) {
        List<String> parts = new ArrayList<>();
        parts.add("Stone " + spellCode(s.code()) + ".");
        StringBuilder gem = new StringBuilder(s.gemName());
        if (s.color() != null) {
            gem.append(", ").append(s.color());
        }
        parts.add(gem + ".");
        parts.add(carats(s.weightCt()) + (s.shape() != null ? ", " + s.shape().toLowerCase(Locale.ROOT) : "") + ".");
        if (s.clarity() != null) {
            parts.add(clarity(s.clarity()) + ".");
        }
        if (s.originName() != null) {
            parts.add("Origin " + s.originName() + ".");
        }
        if (s.treatment() != null) {
            parts.add(s.treatment() + ".");
        }
        if (s.certified()) {
            parts.add(s.certLab() != null ? "Certified by " + s.certLab() + "." : "Certified.");
        } else {
            parts.add("No certificate.");
        }
        parts.add("Price " + money(s.price(), s.currency()) + ".");
        if (s.status() == StoneStatus.SOLD) {
            parts.add("This stone is sold.");
        } else if (s.status() == StoneStatus.PENDING) {
            parts.add("This stone is on hold.");
        }
        return String.join(" ", parts);
    }

    /** Reads "BS-0012" as "B S 0 0 1 2" so letters are not pronounced as a word. */
    static String spellCode(String code) {
        StringBuilder out = new StringBuilder();
        for (char c : code.toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                if (!out.isEmpty()) {
                    out.append(' ');
                }
                out.append(c);
            }
        }
        return out.toString();
    }

    static String carats(BigDecimal weight) {
        String w = weight.stripTrailingZeros().toPlainString();
        return w + (weight.compareTo(BigDecimal.ONE) == 0 ? " carat" : " carats");
    }

    static String clarity(Clarity clarity) {
        return switch (clarity) {
            case LOUPE_CLEAN -> "Loupe clean";
            case EYE_CLEAN -> "Eye clean";
            case INCLUDED -> "Included";
        };
    }

    static String money(BigDecimal amount, String currencyCode) {
        NumberFormat number = NumberFormat.getNumberInstance(Locale.US);
        number.setMaximumFractionDigits(amount.stripTrailingZeros().scale() > 0 ? 2 : 0);
        number.setMinimumFractionDigits(0);
        String name;
        try {
            name = Currency.getInstance(currencyCode).getDisplayName(Locale.ENGLISH);
        } catch (IllegalArgumentException | NullPointerException ex) {
            name = currencyCode == null ? "" : currencyCode;
        }
        if (amount.compareTo(BigDecimal.ONE) != 0 && !name.endsWith("s") && !name.isEmpty()) {
            name = name + "s";
        }
        return (number.format(amount) + " " + name).trim();
    }
}
