package com.gemstock.demo;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.gemstock.auth.Seller;
import com.gemstock.auth.SellerRepository;
import com.gemstock.catalog.CatalogService;
import com.gemstock.stone.Clarity;
import com.gemstock.stone.Stone;
import com.gemstock.stone.StoneRepository;
import com.gemstock.stone.StoneStatus;
import com.gemstock.storage.FileKind;
import com.gemstock.storage.FileStorageService;
import com.gemstock.storage.StoredFile;

/**
 * Creates a demo seller (demo@gemstock.app / gemstock123) with a realistic
 * collection, so the app can be tried without typing anything in.
 * Runs only when DEMO_DATA=true, and only once.
 */
@Component
@ConditionalOnProperty(prefix = "gemstock.demo", name = "enabled", havingValue = "true")
public class DemoDataLoader implements ApplicationRunner {

    public static final String EMAIL = "demo@gemstock.app";
    public static final String PASSWORD = "gemstock123";

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final SellerRepository sellers;
    private final StoneRepository stones;
    private final PasswordEncoder encoder;
    private final CatalogService catalog;
    private final FileStorageService storage;
    private final DemoProperties props;

    public DemoDataLoader(SellerRepository sellers, StoneRepository stones, PasswordEncoder encoder,
                          CatalogService catalog, FileStorageService storage, DemoProperties props) {
        this.sellers = sellers;
        this.stones = stones;
        this.encoder = encoder;
        this.catalog = catalog;
        this.storage = storage;
        this.props = props;
    }

    private record Demo(String code, String gem, String color, String weight, String shape, Clarity clarity,
                        String origin, String treatment, String lab, String certNo, String price, String cost,
                        StoneStatus status, int soldDaysAgo, String location) {
    }

    private static final List<Demo> STONES = List.of(
            new Demo("BS-0001", "blue-sapphire", "Royal Blue", "3.12", "Oval", Clarity.EYE_CLEAN, "LK", "Unheated",
                    "GRS", "GRS2025-118843", "18500", "11200", StoneStatus.AVAILABLE, 0, "Box A / Row 1"),
            new Demo("BS-0002", "blue-sapphire", "Cornflower Blue", "2.05", "Cushion", Clarity.LOUPE_CLEAN, "LK",
                    "Heated", "GIA", "6245019872", "6400", "3900", StoneStatus.AVAILABLE, 0, "Box A / Row 1"),
            new Demo("BS-0003", "blue-sapphire", "Ceylon Blue", "1.48", "Oval", Clarity.EYE_CLEAN, "LK", "Heated",
                    null, null, "1850", "1100", StoneStatus.SOLD, 64, "Box A / Row 2"),
            new Demo("RB-0001", "ruby", "Pigeon Blood", "1.21", "Cushion", Clarity.EYE_CLEAN, "MZ", "Unheated",
                    "GRS", "GRS2025-097731", "24000", "15500", StoneStatus.PENDING, 0, "Safe / Tray 1"),
            new Demo("RB-0002", "ruby", "Crimson Red", "2.36", "Oval", Clarity.INCLUDED, "TH", "Heated",
                    null, null, "3200", "1900", StoneStatus.SOLD, 33, "Box B / Row 1"),
            new Demo("PD-0001", "padparadscha", "Lotus Pink-Orange", "1.02", "Oval", Clarity.EYE_CLEAN, "LK",
                    "Unheated", "Gübelin", "25-0512-0137", "9800", "6100", StoneStatus.AVAILABLE, 0, "Safe / Tray 1"),
            new Demo("SP-0001", "spinel", "Hot Pink (Mahenge)", "2.70", "Cushion", Clarity.EYE_CLEAN, "TZ",
                    "Unheated", "AGL", "1120554", "7200", "4300", StoneStatus.AVAILABLE, 0, "Box C / Row 1"),
            new Demo("SP-0002", "spinel", "Lavender", "3.88", "Oval", Clarity.LOUPE_CLEAN, "LK", "Unheated",
                    null, null, "2100", "1250", StoneStatus.AVAILABLE, 0, "Box C / Row 2"),
            new Demo("MS-0001", "moonstone", "Blue Sheen", "8.40", "Cabochon", Clarity.EYE_CLEAN, "LK", null,
                    null, null, "950", "420", StoneStatus.AVAILABLE, 0, "Box D / Row 1"),
            new Demo("YS-0001", "yellow-sapphire", "Canary Yellow", "5.15", "Cushion", Clarity.EYE_CLEAN, "LK",
                    "Unheated", "NGJA (Sri Lanka)", "NGJA-61827", "4600", "2800", StoneStatus.SOLD, 12, "Box A / Row 3"),
            new Demo("EM-0001", "emerald", "Colombian Green", "1.95", "Emerald Cut", Clarity.EYE_CLEAN, "CO",
                    "Oiled (minor)", "GIA", "2235118804", "11500", "7600", StoneStatus.AVAILABLE, 0, "Safe / Tray 2"),
            new Demo("AX-0001", "alexandrite", "Strong Change Green to Red", "0.86", "Oval", Clarity.EYE_CLEAN, "LK",
                    "Unheated", "GRS", "GRS2025-071209", "8900", "5200", StoneStatus.AVAILABLE, 0, "Safe / Tray 2"),
            new Demo("CE-0001", "chrysoberyl-cats-eye", "Milk and Honey", "4.10", "Cabochon", Clarity.EYE_CLEAN,
                    "IN", "Unheated", null, null, "3500", "2100", StoneStatus.SOLD, 95, "Box D / Row 2"),
            new Demo("GS-0001", "green-sapphire", "Teal Green", "2.44", "Oval", Clarity.EYE_CLEAN, "AU", "Heated",
                    null, null, "1450", "800", StoneStatus.AVAILABLE, 0, "Box B / Row 2"),
            new Demo("TV-0001", "tsavorite", "Vivid Green", "1.62", "Round", Clarity.LOUPE_CLEAN, "KE", "Unheated",
                    null, null, "2800", "1700", StoneStatus.SOLD, 140, "Box E / Row 1"),
            new Demo("PS-0001", "pink-sapphire", "Hot Pink", "1.30", "Oval", Clarity.EYE_CLEAN, "MG", "Heated",
                    null, null, "1600", "950", StoneStatus.PENDING, 0, "Box B / Row 3"),
            new Demo("SG-0001", "spessartite", "Mandarin Orange", "3.05", "Cushion", Clarity.EYE_CLEAN, "NG",
                    "Unheated", null, null, "1250", "700", StoneStatus.AVAILABLE, 0, "Box E / Row 2"),
            new Demo("TZ-0001", "tanzanite", "AAA Violet-Blue", "4.20", "Cushion", Clarity.LOUPE_CLEAN, "TZ",
                    "Heated", "IGI", "LG612730045", "2400", "1500", StoneStatus.AVAILABLE, 0, "Box C / Row 3"));

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (sellers.existsByEmailIgnoreCase(EMAIL)) {
            return;
        }
        Seller seller = sellers.save(new Seller(EMAIL, encoder.encode(PASSWORD), "Demo Seller",
                "Ceylon Gem Traders", "USD"));
        Instant now = Instant.now();
        for (Demo d : STONES) {
            Stone s = new Stone(seller);
            s.setCode(d.code());
            s.setGemType(d.gem());
            s.setGemName(catalog.gem(d.gem()).orElseThrow().name());
            s.setColor(d.color());
            s.setShape(d.shape());
            s.setClarity(d.clarity());
            s.setOrigin(d.origin());
            s.setTreatment(d.treatment());
            s.setWeightCt(new BigDecimal(d.weight()));
            s.setCertified(d.lab() != null);
            s.setCertLab(d.lab());
            s.setCertNumber(d.certNo());
            s.setPrice(new BigDecimal(d.price()));
            s.setCostPrice(new BigDecimal(d.cost()));
            s.setLocation(d.location());
            if (d.status() == StoneStatus.SOLD) {
                BigDecimal soldFor = new BigDecimal(d.price()).multiply(new BigDecimal("0.95"));
                s.changeStatus(StoneStatus.SOLD, soldFor);
                s.backdateSale(now.minus(Duration.ofDays(d.soldDaysAgo())));
            } else {
                s.changeStatus(d.status(), null);
            }
            attachPhoto(s, d.gem());
            stones.save(s);
        }
        log.info("Demo account ready: {} / {}", EMAIL, PASSWORD);
    }

    private void attachPhoto(Stone stone, String gemType) {
        if (props.photosDir() == null) {
            return;
        }
        for (String ext : List.of("jpg", "png", "webp")) {
            Path file = Path.of(props.photosDir(), gemType + "." + ext);
            if (Files.isRegularFile(file)) {
                String type = switch (ext) {
                    case "png" -> "image/png";
                    case "webp" -> "image/webp";
                    default -> "image/jpeg";
                };
                try (InputStream in = Files.newInputStream(file)) {
                    StoredFile saved = storage.store(in, type, file.getFileName().toString(), FileKind.PHOTO);
                    stone.setPhoto(saved.storedName(), saved.contentType());
                } catch (IOException ex) {
                    log.warn("Could not load demo photo {}", file, ex);
                }
                return;
            }
        }
    }
}
