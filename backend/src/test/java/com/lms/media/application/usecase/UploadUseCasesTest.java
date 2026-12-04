package com.lms.media.application.usecase;

import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.contracts.MediaReady;
import com.lms.media.contracts.MediaUploadPolicy;
import com.lms.media.domain.MediaAsset;
import com.lms.media.domain.MediaStatus;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.IntegrationEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UploadUseCasesTest {

    private static final byte[] PDF = "%PDF-1.7 content".getBytes(StandardCharsets.US_ASCII);

    private final UUID teacher = UUID.randomUUID();
    private final UUID courseId = UUID.randomUUID();
    private final Map<UUID, MediaAsset> saved = new HashMap<>();
    private final MediaAssetRepository assets = new MediaAssetRepository() {
        public Optional<MediaAsset> findById(UUID id) {
            return Optional.ofNullable(saved.get(id));
        }

        public void save(MediaAsset asset) {
            saved.put(asset.id(), asset);
        }
    };
    private final InMemoryStorage storage = new InMemoryStorage();
    private final MediaUploadPolicy policy = (user, course) -> user.equals(teacher) && course.equals(courseId);
    private final List<IntegrationEvent> published = new ArrayList<>();
    private final UnitOfWork unitOfWork = new UnitOfWork() {
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final StartUploadUseCase start = new StartUploadUseCase(assets, storage, policy, (user, course) -> false,
            unitOfWork, 64L * 1024 * 1024);
    private final CompleteUploadUseCase complete = new CompleteUploadUseCase(
            assets, storage, policy, (user, course) -> false, unitOfWork, published::addAll, Clock.systemUTC());

    private StartUpload.Result ticket(String type, long size) {
        return start.execute(new StartUpload.Command(teacher, courseId, "file.bin", type, size));
    }

    private MediaStatus finish(UUID assetId) {
        return MediaStatus.valueOf(
                complete.execute(new CompleteUpload.Command(teacher, assetId)).status());
    }

    private void clientUploads(UUID assetId, byte[] bytes) {
        storage.objects.put(saved.get(assetId).uploadKey(), bytes);
    }

    private static void assertCode(Runnable action, String code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.code()).isEqualTo(code));
    }

    @Test
    void onlyAllowedUsersCanStartAnUpload() {
        assertThatThrownBy(() -> start.execute(new StartUpload.Command(
                UUID.randomUUID(), courseId, "a.pdf", "application/pdf", 10)))
                .isInstanceOf(ForbiddenException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "application/zip, 10, unsupported_file_type",
            "application/pdf, 0, invalid_file_size",
            "application/pdf, 52428801, invalid_file_size",
            "image/png, 10485761, invalid_file_size",
            "video/mp4, 2147483649, invalid_file_size"})
    void typeAndSizeAreLimited(String type, long size, String code) {
        assertCode(() -> ticket(type, size), code);
    }

    @Test
    void verifiedDocumentBecomesReadyAndLeavesTheUploadArea() {
        var id = ticket("application/pdf", PDF.length).assetId();
        clientUploads(id, PDF);

        assertThat(finish(id)).isEqualTo(MediaStatus.READY);

        assertThat(storage.objects.keySet()).containsExactly(saved.get(id).storageKey());
        assertThat(published).singleElement().isInstanceOfSatisfying(MediaReady.class,
                event -> assertThat(event.assetId()).isEqualTo(id));
    }

    @Test
    void videoWaitsForProcessingInsteadOfBeingReady() {
        byte[] mp4 = {0, 0, 0, 24, 'f', 't', 'y', 'p', 'm', 'p', '4', '2'};
        var id = ticket("video/mp4", mp4.length).assetId();
        clientUploads(id, mp4);

        assertThat(finish(id)).isEqualTo(MediaStatus.PROCESSING);
        assertThat(published).isEmpty();
    }

    @Test
    void completingTwiceDoesNothingNew() {
        var id = ticket("application/pdf", PDF.length).assetId();
        clientUploads(id, PDF);
        finish(id);

        assertThat(finish(id)).isEqualTo(MediaStatus.READY);
        assertThat(published).hasSize(1);
    }

    @Test
    void completingBeforeTheFileArrivesFailsButCanBeRetried() {
        var id = ticket("application/pdf", PDF.length).assetId();

        assertCode(() -> finish(id), "file_not_uploaded");
        clientUploads(id, PDF);

        assertThat(finish(id)).isEqualTo(MediaStatus.READY);
    }

    @Test
    void contentThatDoesNotMatchTheDeclaredTypeIsRejectedAndDeleted() {
        var fake = "MZ not a pdf".getBytes(StandardCharsets.US_ASCII);
        var id = ticket("application/pdf", fake.length).assetId();
        clientUploads(id, fake);

        assertThat(finish(id)).isEqualTo(MediaStatus.FAILED);
        assertThat(storage.objects).isEmpty();
        assertThat(published).isEmpty();
    }

    @Test
    void sizeDifferentFromDeclaredIsRejected() {
        var id = ticket("application/pdf", PDF.length + 1).assetId();
        clientUploads(id, PDF);

        assertThat(finish(id)).isEqualTo(MediaStatus.FAILED);
    }

    @Test
    void largeFilesAreSplitIntoParts() {
        var small = new StartUploadUseCase(assets, storage, policy, (user, course) -> false, unitOfWork, 100);

        var ticket = small.execute(new StartUpload.Command(
                teacher, courseId, "a.pdf", "application/pdf", 250));

        assertThat(ticket.uploadUrl()).isNull();
        assertThat(ticket.partSize()).isEqualTo(100);
        assertThat(ticket.partUrls()).hasSize(3);
    }
}
