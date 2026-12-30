package com.healthlocker.api;

import com.healthlocker.audit.AuditEvent;
import com.healthlocker.audit.AuditRepository;
import com.healthlocker.patient.PatientRepository;
import com.healthlocker.records.LocalMedicalDocumentStorage;
import com.healthlocker.records.MedicalRecord;
import com.healthlocker.records.MedicalRecordCategory;
import com.healthlocker.records.MedicalRecordRepository;
import com.healthlocker.records.VerificationState;
import com.healthlocker.user.Role;
import com.healthlocker.user.UserAccount;
import com.healthlocker.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/records")
public class RecordController {
    private final PatientRepository patients;
    private final MedicalRecordRepository records;
    private final UserRepository users;
    private final AuditRepository audit;
    private final LocalMedicalDocumentStorage storage;

    public RecordController(PatientRepository patients, MedicalRecordRepository records, UserRepository users,
                            AuditRepository audit, LocalMedicalDocumentStorage storage) {
        this.patients = patients;
        this.records = records;
        this.users = users;
        this.audit = audit;
        this.storage = storage;
    }

    public record CreateRecord(@NotBlank @Size(max = 255) String title,
                               @NotNull MedicalRecordCategory category,
                               @Size(max = 255) String organizationName,
                               @Size(max = 255) String doctorName,
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate documentDate,
                               @Size(max = 2000) String description) {}

    public record RecordResponse(UUID id, String title, String category, String organizationName,
                                 String doctorName, LocalDate documentDate, Instant uploadedAt,
                                 String fileName, String contentType, Long fileSize, String description,
                                 String uploadedBy, String source, VerificationState verificationState) {}

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public RecordResponse create(@Valid @ModelAttribute CreateRecord request,
                                 @RequestPart("file") MultipartFile file,
                                 Authentication authentication) {
        UserAccount user = currentUser(authentication);
        requirePatient(user);
        var patient = patients.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));

        LocalMedicalDocumentStorage.StoredDocument stored;
        try {
            stored = storage.store(file);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "The medical document could not be stored.", exception);
        }

        try {
            var record = new MedicalRecord();
            record.setPatient(patient);
            record.setCreatedBy(user);
            record.setTitle(request.title().trim());
            record.setCategory(request.category().name());
            record.setOrganizationName(clean(request.organizationName()));
            record.setDoctorName(clean(request.doctorName()));
            record.setRecordDate(request.documentDate() == null
                    ? Instant.now()
                    : request.documentDate().atStartOfDay().toInstant(ZoneOffset.UTC));
            record.setDescription(clean(request.description()));
            record.setStorageKey(stored.storageKey());
            record.setFileName(stored.fileName());
            record.setContentType(stored.contentType());
            record.setFileSize(stored.size());
            record.setVerificationState(VerificationState.PATIENT_UPLOADED);
            MedicalRecord saved = records.save(record);
            audit.save(new AuditEvent(user.getEmail(), "MEDICAL_RECORD_UPLOADED", "MEDICAL_RECORD",
                    saved.getId().toString(), "SUCCESS"));
            return toResponse(saved);
        } catch (RuntimeException exception) {
            try {
                storage.delete(stored.storageKey());
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @GetMapping
    public List<RecordResponse> list(Authentication authentication,
                                     @RequestParam(required = false) String q,
                                     @RequestParam(required = false) String category,
                                     @RequestParam(required = false)
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam(required = false)
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                     @RequestParam(defaultValue = "newest") String sort) {
        UserAccount user = currentUser(authentication);
        requirePatient(user);
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The start date must not be after the end date.");
        }
        if (!sort.equals("newest") && !sort.equals("oldest")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sort must be newest or oldest.");
        }

        var patient = patients.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        String query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String requestedCategory = category == null || category.isBlank()
                ? null
                : parseCategory(category).name();
        Comparator<MedicalRecord> byDate = Comparator.comparing(
                MedicalRecord::getRecordDate, Comparator.nullsLast(Comparator.naturalOrder()));
        if (sort.equals("newest")) byDate = byDate.reversed();

        return records.findByPatientIdOrderByCreatedAtDesc(patient.getId()).stream()
                .filter(record -> requestedCategory == null || requestedCategory.equals(record.getCategory()))
                .filter(record -> matchesDate(record, from, to))
                .filter(record -> matchesSearch(record, query))
                .sorted(byDate)
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public RecordResponse get(@PathVariable UUID id, Authentication authentication) {
        return toResponse(ownedRecord(id, currentUser(authentication)));
    }

    @GetMapping("/{id}/content")
    public ResponseEntity<Resource> content(@PathVariable UUID id,
                                            @RequestParam(defaultValue = "false") boolean download,
                                            Authentication authentication) {
        MedicalRecord record = ownedRecord(id, currentUser(authentication));
        if (record.getFileName() == null || record.getContentType() == null || record.getStorageKey() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This record has no stored document.");
        }

        try {
            var resource = new FileSystemResource(storage.load(record.getStorageKey()));
            String disposition = download ? "attachment" : "inline";
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(record.getContentType()))
                    .contentLength(record.getFileSize())
                    .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.builder(disposition)
                            .filename(record.getFileName(), StandardCharsets.UTF_8)
                            .build().toString())
                    .cacheControl(CacheControl.noStore())
                    .body(resource);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The stored medical document is unavailable.", exception);
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable UUID id, Authentication authentication) {
        UserAccount user = currentUser(authentication);
        MedicalRecord record = ownedRecord(id, user);
        if (record.getStorageKey() != null && record.getFileName() != null) {
            try {
                storage.delete(record.getStorageKey());
            } catch (IOException exception) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "The medical document could not be deleted.", exception);
            }
        }
        records.delete(record);
        audit.save(new AuditEvent(user.getEmail(), "MEDICAL_RECORD_DELETED", "MEDICAL_RECORD",
                id.toString(), "SUCCESS"));
    }

    private UserAccount currentUser(Authentication authentication) {
        return users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private void requirePatient(UserAccount user) {
        if (user.getRole() != Role.PATIENT) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    private MedicalRecord ownedRecord(UUID id, UserAccount user) {
        MedicalRecord record = records.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!record.getPatient().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return record;
    }

    private MedicalRecordCategory parseCategory(String category) {
        try {
            return MedicalRecordCategory.valueOf(category.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown medical record category.", exception);
        }
    }

    private boolean matchesDate(MedicalRecord record, LocalDate from, LocalDate to) {
        LocalDate recordDate = record.getRecordDate().atZone(ZoneOffset.UTC).toLocalDate();
        return (from == null || !recordDate.isBefore(from)) && (to == null || !recordDate.isAfter(to));
    }

    private boolean matchesSearch(MedicalRecord record, String query) {
        if (query.isEmpty()) return true;
        return contains(record.getTitle(), query)
                || contains(record.getCategory(), query)
                || contains(record.getOrganizationName(), query)
                || contains(record.getDoctorName(), query)
                || contains(record.getFileName(), query)
                || contains(record.getDescription(), query);
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private RecordResponse toResponse(MedicalRecord record) {
        String source = record.getCreatedBy().getRole() == Role.PATIENT
                ? "PATIENT_UPLOAD"
                : "PROVIDER_SUBMISSION";
        return new RecordResponse(record.getId(), record.getTitle(), record.getCategory(),
                record.getOrganizationName(), record.getDoctorName(),
                record.getRecordDate().atZone(ZoneOffset.UTC).toLocalDate(), record.getCreatedAt(),
                record.getFileName(), record.getContentType(), record.getFileSize(), record.getDescription(),
                record.getCreatedBy().getFullName(), source, record.getVerificationState());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
