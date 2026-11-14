package com.lvtn.common.event;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.zip.CRC32;

/**
 * Tiện ích tính toán shard_id cho bảng outbox_events của enrollment_db (từ 0 đến 15)
 * theo công thức quy định: shard_id = Math.abs(CRC32(requestId)) % 16.
 */
public final class OutboxShardUtils {

    public static final int TOTAL_SHARDS = 16;

    private OutboxShardUtils() {
        // Utility class, không thể khởi tạo
    }

    /**
     * Tính shard_id (0..15) dựa trên requestId.
     *
     * @param requestId Chuỗi requestId (UUID)
     * @return Giá trị shard_id từ 0 đến 15
     */
    public static int calculateShardId(String requestId) {
        Objects.requireNonNull(requestId, "requestId must not be null");
        CRC32 crc32 = new CRC32();
        crc32.update(requestId.getBytes(StandardCharsets.UTF_8));
        return (int) (crc32.getValue() % TOTAL_SHARDS);
    }
}
