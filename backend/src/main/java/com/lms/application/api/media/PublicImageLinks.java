package com.lms.application.api.media;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/**
 * Link có hạn cho ảnh được công khai, như ảnh bìa khóa học. Module gọi chịu trách nhiệm chỉ hỏi
 * những ảnh được phép cho khách xem; media chỉ bảo đảm đó là ảnh đã sẵn sàng.
 */
public interface PublicImageLinks {

    Optional<URI> linkTo(UUID assetId);
}
