package com.huake.erp.file.util;

import com.aliyun.oss.event.ProgressEvent;
import com.aliyun.oss.event.ProgressEventType;
import com.aliyun.oss.event.ProgressListener;
import lombok.extern.slf4j.Slf4j;

/**
 * 获取上传进度回调
 *
 * @author xiaokang
 * @since 2023-01-14
 */
@Slf4j
public class PutObjectProgressListener implements ProgressListener {

    private long bytesWritten = 0;
    private long totalBytes = -1;
    private boolean succeed = false;

    private static final int PROCESS = 100;

    @Override
    public void progressChanged(ProgressEvent progressEvent) {
        long bytes = progressEvent.getBytes();
        ProgressEventType eventType = progressEvent.getEventType();
        switch (eventType) {
            case TRANSFER_STARTED_EVENT -> log.info("Start to upload......");
            case REQUEST_CONTENT_LENGTH_EVENT -> {
                this.totalBytes = bytes;
                log.info(this.totalBytes + " bytes in total will be uploaded to OSS");
            }
            case REQUEST_BYTE_TRANSFER_EVENT -> {
                this.bytesWritten += bytes;
                if (this.totalBytes != -1) {
                    int percent = (int) (this.bytesWritten * PROCESS / this.totalBytes);
                    log.info(bytes + " bytes have been written at this time, upload progress: "
                            + percent + "%(" + this.bytesWritten + "/" + this.totalBytes + ")");
                } else {
                    log.info(bytes + " bytes have been written at this time, upload ratio: unknown"
                            + "(" + this.bytesWritten + "/...)");
                }
            }
            case TRANSFER_COMPLETED_EVENT -> {
                this.succeed = true;
                log.info("Succeed to upload, " + this.bytesWritten + " bytes have been transferred in total");
            }
            case TRANSFER_FAILED_EVENT -> log.info("Failed to upload, " + this.bytesWritten + " bytes have been transferred");
            default -> {
            }
        }
    }

    public boolean isSucceed() {
        return succeed;
    }
}
