package com.gemstock.stone;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.gemstock.auth.CurrentSeller;
import com.gemstock.auth.Seller;
import com.gemstock.auth.SellerRepository;
import com.gemstock.catalog.Catalog.Gem;
import com.gemstock.catalog.CatalogService;
import com.gemstock.common.BadRequestException;
import com.gemstock.common.ConflictException;
import com.gemstock.common.NotFoundException;
import com.gemstock.stone.StoneDtos.NextCodeResponse;
import com.gemstock.stone.StoneDtos.PageResponse;
import com.gemstock.stone.StoneDtos.StatusRequest;
import com.gemstock.stone.StoneDtos.StoneRequest;
import com.gemstock.stone.StoneDtos.StoneResponse;
import com.gemstock.stone.StoneDtos.StoneSuggestion;
import com.gemstock.stone.StoneDtos.Totals;
import com.gemstock.storage.FileKind;
import com.gemstock.storage.FileStorageService;
import com.gemstock.storage.StoredFile;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

@Service
public class StoneService {

    static final int MAX_PAGE_SIZE = 200;

    private final StoneRepository stones;
    private final SellerRepository sellers;
    private final CatalogService catalog;
    private final FileStorageService storage;
    private final EntityManager em;

    public StoneService(StoneRepository stones, SellerRepository sellers, CatalogService catalog,
                        FileStorageService storage, EntityManager em) {
        this.stones = stones;
        this.sellers = sellers;
        this.catalog = catalog;
        this.storage = storage;
        this.em = em;
    }

    // ---------------------------------------------------------------- lookup

    /** The heart of the app: type a code, get the stone. Forgiving about case, spaces and separators. */
    @Transactional(readOnly = true)
    public StoneResponse lookup(CurrentSeller current, String rawCode) {
        String code = StoneCodes.normalize(rawCode);
        Optional<Stone> exact = stones.findBySellerIdAndCode(current.id(), code);
        if (exact.isPresent()) {
            return toResponse(exact.get());
        }
        String key = StoneCodes.key(rawCode);
        if (!key.isEmpty()) {
            List<Stone> loose = stones.findBySellerIdAndCodeKey(current.id(), key, PageRequest.of(0, 2));
            if (loose.size() == 1) {
                return toResponse(loose.get(0));
            }
        }
        throw new NotFoundException("No stone with code " + code);
    }

    @Transactional(readOnly = true)
    public List<StoneSuggestion> suggest(CurrentSeller current, String prefix, int limit) {
        String normalized = StoneCodes.normalize(prefix);
        if (normalized.isEmpty()) {
            return List.of();
        }
        int size = Math.max(1, Math.min(limit, 20));
        return stones.findCodesStartingWith(current.id(), normalized, PageRequest.of(0, size)).stream()
                .map(s -> new StoneSuggestion(s.getId(), s.getCode(), s.getGemName(), s.getColor(), s.getWeightCt(),
                        s.getPrice(), s.getStatus()))
                .toList();
    }

    @Transactional(readOnly = true)
    public NextCodeResponse nextCode(CurrentSeller current, String gemType) {
        String prefix = catalog.gem(gemType).map(Gem::prefix).orElse("GM");
        List<String> existing = stones.findCodesWithPrefix(current.id(), prefix + "-");
        return new NextCodeResponse(StoneCodes.next(prefix, existing));
    }

    // ---------------------------------------------------------------- read

    @Transactional(readOnly = true)
    public StoneResponse get(CurrentSeller current, Long id) {
        return toResponse(load(current, id));
    }

    @Transactional(readOnly = true)
    public PageResponse<StoneResponse> list(CurrentSeller current, StoneFilter filter, int page, int size) {
        int safeSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        int safePage = Math.max(0, page);
        var spec = StoneSpecifications.matching(current.id(), filter);
        Page<Stone> result = stones.findAll(spec,
                PageRequest.of(safePage, safeSize, StoneSpecifications.sort(filter.sort())));
        return new PageResponse<>(result.getContent().stream().map(this::toResponse).toList(),
                safePage, safeSize, result.getTotalElements(), result.getTotalPages(), totals(current, filter));
    }

    @Transactional(readOnly = true)
    public List<Stone> all(CurrentSeller current, StoneFilter filter) {
        return stones.findAll(StoneSpecifications.matching(current.id(), filter),
                StoneSpecifications.sort(filter.sort() == null ? "code" : filter.sort()));
    }

    @Transactional(readOnly = true)
    public String exportCsv(CurrentSeller current, StoneFilter filter) {
        return CsvExporter.write(all(current, filter));
    }

    private Totals totals(CurrentSeller current, StoneFilter filter) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Tuple> q = cb.createTupleQuery();
        Root<Stone> root = q.from(Stone.class);
        q.multiselect(
                cb.count(root),
                cb.coalesce(cb.sum(root.<BigDecimal>get("weightCt")), BigDecimal.ZERO),
                cb.coalesce(cb.sum(root.<BigDecimal>get("price")), BigDecimal.ZERO));
        q.where(StoneSpecifications.matching(current.id(), filter).toPredicate(root, q, cb));
        Tuple t = em.createQuery(q).getSingleResult();
        return new Totals(t.get(0, Long.class), toDecimal(t.get(1)), toDecimal(t.get(2)));
    }

    private static BigDecimal toDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value instanceof BigDecimal bd ? bd : new BigDecimal(value.toString());
    }

    // ---------------------------------------------------------------- write

    @Transactional
    public StoneResponse create(CurrentSeller current, StoneRequest request) {
        Seller seller = sellers.getReferenceById(current.id());
        String code = validCode(request.code());
        if (stones.existsBySellerIdAndCode(current.id(), code)) {
            throw new ConflictException("You already have a stone with code " + code);
        }
        Stone stone = new Stone(seller);
        apply(stone, code, request);
        return toResponse(stones.save(stone));
    }

    @Transactional
    public StoneResponse update(CurrentSeller current, Long id, StoneRequest request) {
        Stone stone = load(current, id);
        String code = validCode(request.code());
        if (!code.equals(stone.getCode()) && stones.existsBySellerIdAndCode(current.id(), code)) {
            throw new ConflictException("You already have a stone with code " + code);
        }
        apply(stone, code, request);
        return toResponse(stone);
    }

    @Transactional
    public StoneResponse changeStatus(CurrentSeller current, Long id, StatusRequest request) {
        Stone stone = load(current, id);
        stone.changeStatus(request.status(), request.soldPrice());
        return toResponse(stone);
    }

    @Transactional
    public void delete(CurrentSeller current, Long id) {
        Stone stone = load(current, id);
        String photo = stone.getPhotoFile();
        String certificate = stone.getCertificateFile();
        stones.delete(stone);
        stones.flush();
        storage.delete(photo);
        storage.delete(certificate);
    }

    private void apply(Stone stone, String code, StoneRequest r) {
        Gem gem = catalog.gem(r.gemType())
                .orElseThrow(() -> new BadRequestException("Unknown gemstone type: " + r.gemType()));
        String gemName = "other".equals(gem.id()) ? trimToNull(r.gemName()) : gem.name();
        if (gemName == null) {
            throw new BadRequestException("Please type the name of the gemstone");
        }
        if (r.origin() != null && !catalog.isCountry(r.origin())) {
            throw new BadRequestException("Unknown country of origin: " + r.origin());
        }
        stone.setCode(code);
        stone.setGemType(gem.id());
        stone.setGemName(gemName);
        stone.setColor(trimToNull(r.color()));
        stone.setShape(trimToNull(r.shape()));
        stone.setClarity(r.clarity());
        stone.setOrigin(r.origin());
        stone.setTreatment(trimToNull(r.treatment()));
        stone.setWeightCt(r.weightCt());
        stone.setPieces(r.pieces() == null ? 1 : r.pieces());
        stone.setDimensions(trimToNull(r.dimensions()));
        stone.setCertified(r.certified());
        if (r.certified()) {
            stone.setCertLab(trimToNull(r.certLab()));
            stone.setCertNumber(trimToNull(r.certNumber()));
        } else {
            stone.setCertLab(null);
            stone.setCertNumber(null);
            storage.delete(stone.getCertificateFile());
            stone.setCertificate(null, null, null);
        }
        stone.setPrice(r.price());
        stone.setCostPrice(r.costPrice());
        stone.setLocation(trimToNull(r.location()));
        stone.setNotes(trimToNull(r.notes()));
    }

    // ---------------------------------------------------------------- files

    @Transactional
    public StoneResponse uploadPhoto(CurrentSeller current, Long id, MultipartFile file) {
        Stone stone = load(current, id);
        StoredFile saved = storage.store(file, FileKind.PHOTO);
        storage.delete(stone.getPhotoFile());
        stone.setPhoto(saved.storedName(), saved.contentType());
        return toResponse(stone);
    }

    @Transactional
    public StoneResponse deletePhoto(CurrentSeller current, Long id) {
        Stone stone = load(current, id);
        storage.delete(stone.getPhotoFile());
        stone.setPhoto(null, null);
        return toResponse(stone);
    }

    @Transactional
    public StoneResponse uploadCertificate(CurrentSeller current, Long id, MultipartFile file) {
        Stone stone = load(current, id);
        StoredFile saved = storage.store(file, FileKind.CERTIFICATE);
        storage.delete(stone.getCertificateFile());
        stone.setCertificate(saved.storedName(), saved.originalName(), saved.contentType());
        stone.setCertified(true);
        return toResponse(stone);
    }

    @Transactional
    public StoneResponse deleteCertificate(CurrentSeller current, Long id) {
        Stone stone = load(current, id);
        storage.delete(stone.getCertificateFile());
        stone.setCertificate(null, null, null);
        return toResponse(stone);
    }

    public record FileDownload(Resource resource, String contentType, String fileName) {
    }

    @Transactional(readOnly = true)
    public FileDownload photo(CurrentSeller current, Long id) {
        Stone stone = load(current, id);
        if (stone.getPhotoFile() == null) {
            throw new NotFoundException("This stone has no photo");
        }
        return new FileDownload(storage.load(stone.getPhotoFile()), stone.getPhotoType(), stone.getPhotoFile());
    }

    @Transactional(readOnly = true)
    public FileDownload certificate(CurrentSeller current, Long id) {
        Stone stone = load(current, id);
        if (stone.getCertificateFile() == null) {
            throw new NotFoundException("This stone has no certificate file");
        }
        return new FileDownload(storage.load(stone.getCertificateFile()), stone.getCertificateType(),
                stone.getCertificateName());
    }

    // ---------------------------------------------------------------- helpers

    Stone load(CurrentSeller current, Long id) {
        return stones.findByIdAndSellerId(id, current.id())
                .orElseThrow(() -> new NotFoundException("Stone not found"));
    }

    private static String validCode(String raw) {
        String code = StoneCodes.normalize(raw);
        if (!StoneCodes.isValid(code)) {
            throw new BadRequestException(
                    "Stone code can only use letters, numbers and - _ / . # (for example BS-0012)");
        }
        return code;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    StoneResponse toResponse(Stone s) {
        String hex = catalog.gem(s.getGemType()).map(Gem::hex).orElse(null);
        String originName = catalog.country(s.getOrigin()).map(c -> c.name()).orElse(null);
        String currency = s.getSeller().getCurrency();
        return new StoneResponse(
                s.getId(), s.getCode(),
                s.getGemType(), s.getGemName(), hex,
                s.getColor(), s.getShape(), s.getClarity(),
                s.getOrigin(), originName, s.getTreatment(),
                s.getWeightCt(), s.getPieces(), s.getDimensions(),
                s.isCertified(), s.getCertLab(), s.getCertNumber(),
                s.getCertificateFile() != null, s.getCertificateName(), s.getCertificateType(),
                s.getPhotoFile() != null,
                s.getPrice(), StoneResponse.perCarat(s.getPrice(), s.getWeightCt()), s.getCostPrice(),
                s.getSoldPrice(), currency,
                s.getStatus(), s.getSoldAt(),
                s.getLocation(), s.getNotes(),
                s.getCreatedAt(), s.getUpdatedAt());
    }
}
