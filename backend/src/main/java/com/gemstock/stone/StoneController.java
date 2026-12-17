package com.gemstock.stone;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.gemstock.auth.CurrentSeller;
import com.gemstock.stone.StoneDtos.NextCodeResponse;
import com.gemstock.stone.StoneDtos.PageResponse;
import com.gemstock.stone.StoneDtos.StatusRequest;
import com.gemstock.stone.StoneDtos.StoneRequest;
import com.gemstock.stone.StoneDtos.StoneResponse;
import com.gemstock.stone.StoneDtos.StoneSuggestion;
import com.gemstock.stone.StoneService.FileDownload;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/stones")
public class StoneController {

    private final StoneService service;

    public StoneController(StoneService service) {
        this.service = service;
    }

    /** Instant lookup by code - what the big search box calls. */
    @GetMapping("/lookup")
    public StoneResponse lookup(@AuthenticationPrincipal CurrentSeller seller, @RequestParam String code) {
        return service.lookup(seller, code);
    }

    @GetMapping("/suggest")
    public List<StoneSuggestion> suggest(@AuthenticationPrincipal CurrentSeller seller,
                                         @RequestParam String prefix,
                                         @RequestParam(defaultValue = "8") int limit) {
        return service.suggest(seller, prefix, limit);
    }

    @GetMapping("/next-code")
    public NextCodeResponse nextCode(@AuthenticationPrincipal CurrentSeller seller, @RequestParam String gemType) {
        return service.nextCode(seller, gemType);
    }

    @GetMapping
    public PageResponse<StoneResponse> list(@AuthenticationPrincipal CurrentSeller seller,
                                            @ModelAttribute StoneFilter filter,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "24") int size) {
        return service.list(seller, filter, page, size);
    }

    @GetMapping(value = "/export.csv", produces = "text/csv")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal CurrentSeller seller,
                                         @ModelAttribute StoneFilter filter) {
        byte[] body = service.exportCsv(seller, filter).getBytes(StandardCharsets.UTF_8);
        String name = "gemstock-inventory-" + LocalDate.now() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }

    @GetMapping("/{id}")
    public StoneResponse get(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id) {
        return service.get(seller, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StoneResponse create(@AuthenticationPrincipal CurrentSeller seller, @Valid @RequestBody StoneRequest request) {
        return service.create(seller, request);
    }

    @PutMapping("/{id}")
    public StoneResponse update(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id,
                                @Valid @RequestBody StoneRequest request) {
        return service.update(seller, id, request);
    }

    @PatchMapping("/{id}/status")
    public StoneResponse status(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id,
                                @Valid @RequestBody StatusRequest request) {
        return service.changeStatus(seller, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id) {
        service.delete(seller, id);
    }

    // ------------------------------------------------------------ photo

    @PostMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StoneResponse uploadPhoto(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id,
                                     @RequestPart("file") MultipartFile file) {
        return service.uploadPhoto(seller, id, file);
    }

    @GetMapping("/{id}/photo")
    public ResponseEntity<?> photo(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id) {
        return serve(service.photo(seller, id), true);
    }

    @DeleteMapping("/{id}/photo")
    public StoneResponse deletePhoto(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id) {
        return service.deletePhoto(seller, id);
    }

    // ------------------------------------------------------------ certificate

    @PostMapping(value = "/{id}/certificate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StoneResponse uploadCertificate(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id,
                                           @RequestPart("file") MultipartFile file) {
        return service.uploadCertificate(seller, id, file);
    }

    @GetMapping("/{id}/certificate")
    public ResponseEntity<?> certificate(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id) {
        return serve(service.certificate(seller, id), false);
    }

    @DeleteMapping("/{id}/certificate")
    public StoneResponse deleteCertificate(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id) {
        return service.deleteCertificate(seller, id);
    }

    private static ResponseEntity<?> serve(FileDownload file, boolean inline) {
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(file.fileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .header("X-Content-Type-Options", "nosniff")
                .body(file.resource());
    }
}
