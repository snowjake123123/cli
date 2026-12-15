package com.huake.erp.product.service.imports;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.file.service.ServerFileService;
import com.huake.erp.file.util.ImageDownloadException;
import com.huake.erp.file.util.SafeImageDownloader;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * 产品导入的图片：找到每个产品主图、细节图的来源（链接或插入的图片），下载或取出后存成正式文件（DES-0005 6.8）。
 * 在业务事务之外执行；存好的文件在事务里再关联到产品，事务失败时没有关联的文件由孤儿清理回收。
 * 读取或下载失败只提醒，产品照常导入。
 *
 * @author kian
 * @since 2026-11-30
 */
@Slf4j
@Component
public class PdImportImageStore {

    /**
     * 同时下载、上传的图片数
     */
    private static final int CONCURRENCY = 8;
    /**
     * 来源是插入的图片时加的前缀，和链接区分
     */
    private static final String EMBEDDED = "embedded:";
    private static final List<PdImportColumn> IMAGE_COLUMNS = List.of(PdImportColumn.MAIN_IMAGE, PdImportColumn.DETAIL_IMAGE);

    @Resource
    private ServerFileService serverFileService;

    /**
     * 图片列以外的单元格里插了图片：提醒后忽略
     *
     * @param cellImages    插入的图片
     * @param columnHeaders 列序号 → 表头
     * @param indexByColumn 列 → 列序号
     * @param issues        提醒
     */
    public void warnImagesOutsideImageColumns(PdImportCellImages cellImages, Map<Integer, String> columnHeaders,
                                              Map<PdImportColumn, Integer> indexByColumn, PdImportIssues issues) {
        List<Integer> imageCols = IMAGE_COLUMNS.stream().map(indexByColumn::get).toList();
        cellImages.forEachCell((rowNumber, col) -> {
            if (rowNumber > PdImportReadListener.HEAD_ROW_NUMBER && !imageCols.contains(col)) {
                issues.warn(rowNumber, ImportConstants.PD_IMPORT_IMAGE_OUTSIDE,
                        columnHeaders.getOrDefault(col, String.valueOf(col + 1)));
            }
        });
    }

    /**
     * 存产品图片：结果放进各产品的 {@link PdImportProduct#getImages()}
     *
     * @param products      合并后的产品
     * @param rows          行号 → 行
     * @param cellImages    插入的图片，xls 文件为 null
     * @param indexByColumn 列 → 列序号
     * @param user          当前用户（存文件按它的租户、组织目录）
     * @param issues        提醒
     * @param onStored      每处理完一张图（存好或失败）回调一次，用于进度
     */
    public void store(List<PdImportProduct> products, Map<Integer, PdImportRow> rows, PdImportCellImages cellImages,
                      Map<PdImportColumn, Integer> indexByColumn, SecurityUserInfo user, PdImportIssues issues,
                      Runnable onStored) {
        Map<String, List<Target>> bySource = new LinkedHashMap<>();
        for (PdImportProduct product : products) {
            for (PdImportColumn column : IMAGE_COLUMNS) {
                Integer rowNumber = product.getSourceRows().get(column);
                if (rowNumber != null) {
                    source(rows.get(rowNumber), column, cellImages, indexByColumn, issues)
                            .ifPresent(s -> bySource.computeIfAbsent(s, k -> new ArrayList<>())
                                    .add(new Target(product, column, rowNumber)));
                }
            }
        }
        if (bySource.isEmpty()) {
            return;
        }
        serverFileService.requireCapacity();
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENCY);
        try {
            Map<String, Future<SysFile>> futures = new LinkedHashMap<>();
            bySource.forEach((s, targets) -> futures.put(s, pool.submit(() -> storeOne(s, targets.get(0).column(), cellImages, user))));
            for (Map.Entry<String, Future<SysFile>> entry : futures.entrySet()) {
                collect(entry.getValue(), bySource.get(entry.getKey()), issues);
                onStored.run();
            }
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * 本产品这张图从哪来：单元格里是链接就下载链接，否则取插入在这一格的第一张图片
     *
     * @return 来源：链接，或压缩包内路径（加前缀区分）
     */
    private Optional<String> source(PdImportRow row, PdImportColumn column, PdImportCellImages cellImages,
                                    Map<PdImportColumn, Integer> indexByColumn, PdImportIssues issues) {
        String text = row.get(column);
        if (text != null && (text.regionMatches(true, 0, "http://", 0, 7) || text.regionMatches(true, 0, "https://", 0, 8))) {
            return Optional.of(text);
        }
        List<String> embedded = cellImages == null ? List.of() : cellImages.at(row.getRowNumber(), indexByColumn.get(column));
        if (embedded.size() > 1) {
            issues.warn(row.getRowNumber(), ImportConstants.PD_IMPORT_IMAGE_MULTIPLE, column.getHeader());
        }
        if (!embedded.isEmpty()) {
            return Optional.of(EMBEDDED + embedded.get(0));
        }
        if (text != null) {
            issues.warn(row.getRowNumber(), ImportConstants.PD_IMPORT_IMAGE_FAILED, column.getHeader(),
                    issues.text(ImportConstants.PD_IMPORT_IMAGE_REASON_INVALID_URL));
        }
        return Optional.empty();
    }

    private SysFile storeOne(String source, PdImportColumn column, PdImportCellImages cellImages, SecurityUserInfo user)
            throws ImageDownloadException, IOException {
        HuakeSecurityContextHolder.setContext(user);
        Path local = null;
        try {
            local = source.startsWith(EMBEDDED) ? extract(cellImages, source.substring(EMBEDDED.length()))
                    : SafeImageDownloader.download(source);
            String ext = SafeImageDownloader.detectImageExtension(local)
                    .orElseThrow(() -> new ImageFailure(ImportConstants.PD_IMPORT_IMAGE_REASON_NOT_IMAGE));
            return serverFileService.store(local, column.getHeader() + "." + ext, FileObjTypeEnum.PRODUCT_IMAGE.getObjType());
        } finally {
            HuakeSecurityContextHolder.clearContext();
            if (local != null) {
                Files.deleteIfExists(local);
            }
        }
    }

    /**
     * 从 xlsx 里取出图片到临时文件，单张上限与链接下载相同；按实际解压字节计数，防止压缩炸弹撑满磁盘
     */
    private static Path extract(PdImportCellImages cellImages, String entryName) throws IOException {
        Path local = Files.createTempFile("pd-import-img-", null);
        try (InputStream in = cellImages.openImage(entryName); OutputStream out = Files.newOutputStream(local)) {
            byte[] buffer = new byte[8192];
            long total = 0;
            for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
                total += n;
                if (total > SafeImageDownloader.MAX_BYTES) {
                    throw new ImageFailure(ImportConstants.PD_IMPORT_IMAGE_REASON_TOO_LARGE);
                }
                out.write(buffer, 0, n);
            }
            return local;
        } catch (IOException e) {
            Files.deleteIfExists(local);
            throw e;
        }
    }

    private static void collect(Future<SysFile> future, List<Target> targets, PdImportIssues issues) {
        try {
            SysFile file = future.get();
            targets.forEach(t -> t.product().getImages().put(t.column(), file));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException(e);
        } catch (ExecutionException e) {
            String reason = reasonKey(e.getCause());
            targets.forEach(t -> issues.warn(t.rowNumber(), ImportConstants.PD_IMPORT_IMAGE_FAILED,
                    t.column().getHeader(), issues.text(reason)));
        }
    }

    private static String reasonKey(Throwable cause) {
        if (cause instanceof ServiceException serviceException) {
            // 存储空间不足等业务异常：整批失败，提示照原样给用户
            throw serviceException;
        }
        if (cause instanceof ImageFailure failure) {
            return failure.reasonKey;
        }
        if (cause instanceof ImageDownloadException download) {
            return switch (download.getReason()) {
                case INVALID_URL -> ImportConstants.PD_IMPORT_IMAGE_REASON_INVALID_URL;
                case BLOCKED_ADDRESS -> ImportConstants.PD_IMPORT_IMAGE_REASON_BLOCKED_ADDRESS;
                case TIMEOUT -> ImportConstants.PD_IMPORT_IMAGE_REASON_TIMEOUT;
                case TOO_LARGE -> ImportConstants.PD_IMPORT_IMAGE_REASON_TOO_LARGE;
                case HTTP_ERROR -> ImportConstants.PD_IMPORT_IMAGE_REASON_HTTP_ERROR;
                case NOT_IMAGE -> ImportConstants.PD_IMPORT_IMAGE_REASON_NOT_IMAGE;
                case IO_ERROR -> ImportConstants.PD_IMPORT_IMAGE_REASON_IO_ERROR;
            };
        }
        log.warn("产品导入存图片失败", cause);
        return ImportConstants.PD_IMPORT_IMAGE_REASON_IO_ERROR;
    }

    /**
     * 一张图要放到哪个产品的哪一列
     *
     * @param product   产品
     * @param column    图片列
     * @param rowNumber 图片所在行
     */
    private record Target(PdImportProduct product, PdImportColumn column, int rowNumber) {
    }

    /**
     * 取到了文件但不是支持的图片
     */
    private static final class ImageFailure extends IOException {
        private final String reasonKey;

        ImageFailure(String reasonKey) {
            super(reasonKey);
            this.reasonKey = reasonKey;
        }
    }
}
