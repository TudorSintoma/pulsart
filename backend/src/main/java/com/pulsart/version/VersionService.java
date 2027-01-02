package com.pulsart.version;

import com.pulsart.commission.Commission;
import com.pulsart.commission.CommissionRepository;
import com.pulsart.storage.FileStorage;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

/** The steps of an upload. The file itself goes from the browser straight to the storage. */
@Service
public class VersionService {

    private final VersionRepository versions;
    private final CommissionRepository commissions;
    private final FileStorage storage;

    VersionService(VersionRepository versions, CommissionRepository commissions, FileStorage storage) {
        this.versions = versions;
        this.commissions = commissions;
        this.storage = storage;
    }

    /** Newest first. */
    List<VersionDTO> list(Long commissionId, Long creativeId) {
        findOwnCommission(commissionId, creativeId);
        return versions.findByCommissionIdOrderByNumberDesc(commissionId).stream()
                .map(this::toDTO)
                .toList();
    }

    /** For a client whose share link has already been checked. Empty before the first upload. */
    public Optional<SharedVersionDTO> findLatestForClient(Long commissionId) {
        return versions.findFirstByCommissionIdOrderByNumberDesc(commissionId)
                .map(version -> new SharedVersionDTO(version, storage.createDownloadUrl(version.getFileKey())));
    }

    /** For code that has already checked who may see this commission. */
    public Version findVersion(Long commissionId, int number) {
        return versions.findByCommissionIdAndNumber(commissionId, number)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found"));
    }

    /** For code that has already checked who may see this commission. 0 before the first upload. */
    public int findLatestNumber(Long commissionId) {
        return versions.findFirstByCommissionIdOrderByNumberDesc(commissionId)
                .map(Version::getNumber)
                .orElse(0);
    }

    /** Before the upload: check the file and give permission. Nothing is saved yet. */
    UploadUrlDTO startUpload(Long commissionId, Long creativeId, StartUploadDTO request) {
        Commission commission = findOwnCommission(commissionId, creativeId);
        checkNotApproved(commission);
        FileRules.check(commission.getType(), request.getContentType(), request.getSizeBytes());

        String fileKey = keyPrefix(commissionId) + UUID.randomUUID()
                + "." + FileRules.extension(request.getContentType());
        String uploadUrl = storage.createUploadUrl(fileKey, request.getContentType(), request.getSizeBytes());
        return new UploadUrlDTO(uploadUrl, fileKey);
    }

    /**
     * After the upload: make sure the file arrived, then save it as the next version.
     * The lock makes the client's approval wait, so a new version never slips in behind it.
     */
    @Transactional
    VersionDTO finishUpload(Long commissionId, Long creativeId, FinishUploadDTO request) {
        Commission commission = commissions.findLockedByIdAndCreativeId(commissionId, creativeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commission not found"));
        checkNotApproved(commission);
        String fileKey = request.getFileKey();
        if (!fileKey.startsWith(keyPrefix(commissionId))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This file belongs to another commission");
        }

        // Ask the storage instead of believing the browser
        OptionalLong size = storage.findSize(fileKey);
        if (size.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The file has not arrived. Please upload it again");
        }
        FileRules.check(commission.getType(), request.getContentType(), size.getAsLong());

        Version version = new Version(commissionId, findLatestNumber(commissionId) + 1, fileKey,
                request.getFileName().strip(), request.getContentType(), size.getAsLong(),
                toWaveform(commission, request.getWaveform()));
        try {
            return toDTO(versions.saveAndFlush(version));
        } catch (DataIntegrityViolationException e) {
            // The unique constraints decide, so the same file or number can never be saved twice
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This version could not be saved. Please reload and try again", e);
        }
    }

    /** Only audio has a wave. The browser may leave it out if it could not read the file. */
    private static int[] toWaveform(Commission commission, List<Integer> numbers) {
        if (commission.getType() != Commission.Type.AUDIO || numbers == null || numbers.isEmpty()) {
            return null;
        }
        return numbers.stream().mapToInt(Integer::intValue).toArray();
    }

    private VersionDTO toDTO(Version version) {
        return new VersionDTO(version, storage.createDownloadUrl(version.getFileKey()));
    }

    /** Approving is final, so the approved version has to stay the latest one. */
    private static void checkNotApproved(Commission commission) {
        if (commission.getStatus() == Commission.Status.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The client already approved this commission");
        }
    }

    private static String keyPrefix(Long commissionId) {
        return "commissions/" + commissionId + "/";
    }

    private Commission findOwnCommission(Long commissionId, Long creativeId) {
        return commissions.findByIdAndCreativeId(commissionId, creativeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commission not found"));
    }
}
