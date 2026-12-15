package com.huake.erp.fms.service.filing;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.file.util.FileUploadUtils;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialFileMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialMapper;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterial;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterialFile;
import com.huake.erp.fms.filing.enums.FilingMaterialStatusEnum;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.fms.filing.vo.req.FilingExportReqVo;
import com.huake.erp.fms.filing.vo.req.FilingPageReqVo;
import com.huake.erp.fms.filing.vo.resp.FilingPageRespVo;
import com.huake.erp.fms.service.workbench.FmsTaxRefundOperationLogService;
import com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.fileupload.FileItem;
import org.apache.commons.fileupload.disk.DiskFileItemFactory;
import org.apache.commons.io.output.CloseShieldOutputStream;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.commons.CommonsMultipartFile;

import javax.annotation.Resource;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** 退税备案库 Excel 列表和异步附件 ZIP 导出。 */
@Slf4j
@Service
public class FmsTaxRefundFilingExportService {

    private static final int PAGE_SIZE = 200;
    private static final List<String> LIST_COLUMNS = List.of("出口日期", "申报日期", "申报批次", "报关单号",
            "合同协议号", "关联销售单号", "销售人员", "客户名称", "系统报关单", "备案进度");
    private static final List<String> MANIFEST_COLUMNS = List.of("报关单号", "目录名", "资料类别", "关联单据编号", "文件名");

    @Resource
    private FmsTaxRefundFilingService filingService;
    @Resource
    private FmsTaxRefundFilingMaterialMapper materialMapper;
    @Resource
    private FmsTaxRefundFilingMaterialFileMapper materialFileMapper;
    @Resource
    private FmsTaxRefundOperationLogService operationLogService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private ImportProgressService importProgressService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor executor;

    public String exportName(FilingExportReqVo req) {
        return "退税备案库_" + ("SELECTED".equals(req.getExportScope()) ? "勾选" : "全部")
                + "_" + DateUtil.format(new Date(), "yyyyMMdd");
    }

    @Transactional(rollbackFor = Exception.class)
    public byte[] exportList(FilingExportReqVo req) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream(); SXSSFWorkbook workbook = new SXSSFWorkbook(100)) {
            try {
                Sheet sheet = workbook.createSheet("退税备案库");
                List<String> columns = new ArrayList<>(LIST_COLUMNS);
                Arrays.stream(FilingMaterialTypeEnum.values()).map(FilingMaterialTypeEnum::getDesc).forEach(columns::add);
                writeRow(sheet, columns);
                // 埋点数量取实际导出行数：SXSSFWorkbook 在 write() 后内存中已无行，sheet.getLastRowNum() 会返回 -1
                int exported = forEachPage(req, rows -> rows.forEach(row -> writeExportRow(sheet, row)));
                workbook.write(output);
                operationLogService.record(TaxRefundOperationTypeEnum.FILING_LIST_EXPORT, exported);
                return output.toByteArray();
            } finally {
                workbook.dispose();
            }
        } catch (IOException e) {
            throw new ServiceException(FmsErrorCode.E74213, "无法生成列表文件");
        }
    }

    @Transactional(readOnly = true)
    public String exportFiles(FilingExportReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<ArchiveFile> snapshot = new ArrayList<>();
        forEachPage(req, rows -> snapshot.addAll(snapshotFiles(rows, user.getOrgId())));
        ImportProcess process = new ImportProcess(IdWorker.getId());
        JSONObject metadata = new JSONObject();
        metadata.put("filingExportOwner", owner(user));
        process.setParsedData(metadata);
        importProgressService.setProgress(process);
        try {
            executor.execute(() -> runExport(snapshot, exportName(req) + ".zip", user, process));
        } catch (RuntimeException e) {
            metadata.put("resultMsg", "备案文件导出任务启动失败");
            importProgressService.endProgress(process);
            throw e;
        }
        return String.valueOf(process.getTaskId());
    }

    public Map<String, Object> exportProgress(String taskId) {
        ImportProcess process;
        try {
            process = importProgressService.getProgress(Long.valueOf(taskId));
        } catch (NumberFormatException e) {
            throw new ServiceException(FmsErrorCode.E74209);
        }
        if (process == null || process.getParsedData() == null
                || !owner(SecurityUtil.getUser()).equals(process.getParsedData().getString("filingExportOwner"))) {
            throw new ServiceException(FmsErrorCode.E74209);
        }
        Map<String, Object> status = new HashMap<>();
        status.put("taskId", taskId);
        status.put("progress", process.getProgress());
        status.put("finished", process.getIsEnd());
        status.put("success", process.getImportStatus());
        status.put("resultMsg", process.getParsedData().getString("resultMsg"));
        status.put("downloadUrl", process.getUrl());
        status.put("fileName", process.getErrorExcelFileName());
        return status;
    }

    /**
     * 分页遍历导出范围，返回累计行数（供列表导出埋点计数）。
     */
    private int forEachPage(FilingExportReqVo req, Consumer<List<FilingPageRespVo>> consume) {
        int total = 0;
        FilingPageReqVo query = new FilingPageReqVo();
        if ("SELECTED".equals(req.getExportScope())) {
            if (req.getIds() == null || req.getIds().stream().noneMatch(Objects::nonNull)) {
                throw new ServiceException(FmsErrorCode.E74213, "请选择要导出的报关单");
            }
            query.setIds(req.getIds().stream().filter(Objects::nonNull).distinct().toList());
        } else if (StrUtil.isBlank(req.getExportScope()) || "ALL".equals(req.getExportScope())) {
            BeanUtil.copyProperties(req, query, "ids", "exportScope");
        } else {
            throw new ServiceException(FmsErrorCode.E74213, "无效的导出范围");
        }
        query.setPageSize(PAGE_SIZE);
        for (int pageNumber = 1; ; pageNumber++) {
            query.setPageNum(pageNumber);
            var page = filingService.page(query);
            consume.accept(page.getRecords());
            total += page.getRecords().size();
            if (page.getCurrent() >= page.getPages() || page.getRecords().isEmpty()) {
                break;
            }
        }
        return total;
    }

    private void writeExportRow(Sheet sheet, FilingPageRespVo data) {
        List<String> values = new ArrayList<>(Arrays.asList(formatDate(data.getExportDate()),
                formatDate(data.getDeclareDate()), data.getTaxRefundBatchNo(), data.getCustomsNo(), data.getContractNo(),
                data.getSalesOrderNo(), data.getSalesPerson(), data.getCustomerName(), data.getSystemCustomsNo(),
                data.getFilingProgress()));
        for (FilingMaterialTypeEnum type : FilingMaterialTypeEnum.values()) {
            FilingPageRespVo.MaterialCell cell = data.material(type);
            FilingMaterialStatusEnum materialStatus = cell.getStatus();
            String status = switch (materialStatus) {
                case UPLOADED -> type.isOrderBased() ? materialStatus.getDesc() : "已上传";
                case PARTIAL -> materialStatus.getDesc() + " " + cell.getUploadedRowCount() + "/" + cell.getTotalRows();
                case NONE -> materialStatus.getDesc();
            };
            values.add(status);
        }
        writeRow(sheet, values);
    }

    private List<ArchiveFile> snapshotFiles(List<FilingPageRespVo> rows, Long orgId) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, FilingPageRespVo> filings = rows.stream()
                .collect(Collectors.toMap(FilingPageRespVo::getId, Function.identity()));
        List<FmsTaxRefundFilingMaterial> materials = materialMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundFilingMaterial>()
                        .eq(FmsTaxRefundFilingMaterial::getOrgId, orgId)
                        .in(FmsTaxRefundFilingMaterial::getFilingId, filings.keySet())
                        .orderByAsc(FmsTaxRefundFilingMaterial::getFilingId, FmsTaxRefundFilingMaterial::getMaterialType,
                                FmsTaxRefundFilingMaterial::getId));
        Map<Long, List<FmsTaxRefundFilingMaterialFile>> files = materialFileMapper.selectList(
                        new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                                .eq(FmsTaxRefundFilingMaterialFile::getOrgId, orgId)
                                .in(FmsTaxRefundFilingMaterialFile::getFilingId, filings.keySet())
                                .orderByAsc(FmsTaxRefundFilingMaterialFile::getUploadTime, FmsTaxRefundFilingMaterialFile::getId))
                .stream().collect(Collectors.groupingBy(FmsTaxRefundFilingMaterialFile::getMaterialId));
        List<ArchiveFile> snapshot = new ArrayList<>();
        for (FmsTaxRefundFilingMaterial material : materials) {
            FilingPageRespVo filing = filings.get(material.getFilingId());
            FilingMaterialTypeEnum type = FilingMaterialTypeEnum.getByValue(material.getMaterialType());
            if (type == null) {
                continue;
            }
            List<FmsTaxRefundFilingMaterialFile> references = files.getOrDefault(material.getId(), List.of());
            String directory = safeName(filing.getCustomsNo() + "_" + StrUtil.nullToEmpty(filing.getContractNo()));
            String billNo = StrUtil.blankToDefault(material.getRelatedBillNo(), String.valueOf(material.getRelatedBillId()));
            for (int index = 0; index < references.size(); index++) {
                FmsTaxRefundFilingMaterialFile reference = references.get(index);
                String suffix = references.size() > 1 ? String.format(Locale.ROOT, "_%02d", index + 1) : "";
                String baseName = safeName(type.getDesc() + "_" + billNo + suffix);
                String ext = StrUtil.subAfter(StrUtil.nullToEmpty(reference.getFileName()), ".", true);
                snapshot.add(new ArchiveFile(reference.getFileId(), filing.getCustomsNo(), directory, type.getDesc(),
                        billNo, baseName, ext));
            }
        }
        return snapshot;
    }

    private void runExport(List<ArchiveFile> snapshot, String fileName, SecurityUserInfo user, ImportProcess process) {
        FileItem archive = new DiskFileItemFactory().createItem("file", "application/zip", false, fileName);
        try {
            HuakeSecurityContextHolder.setContext(user);
            try (ZipOutputStream zip = new ZipOutputStream(archive.getOutputStream());
                 SXSSFWorkbook workbook = new SXSSFWorkbook(100)) {
                try {
                    Sheet manifest = workbook.createSheet("备案文件清单");
                    writeRow(manifest, MANIFEST_COLUMNS);
                    Set<String> names = new HashSet<>();
                    int done = 0;
                    for (ArchiveFile file : snapshot) {
                        writeAttachment(zip, manifest, names, file);
                        if (++done % 20 == 0) {
                            process.setProgress(90.0 * done / snapshot.size());
                            importProgressService.setProgress(process);
                        }
                    }
                    zip.putNextEntry(new ZipEntry("备案文件清单.xlsx"));
                    workbook.write(CloseShieldOutputStream.wrap(zip));
                    zip.closeEntry();
                } finally {
                    workbook.dispose();
                }
            }
            List<SysFile> uploaded = FileUploadUtils.upload(new MultipartFile[]{new CommonsMultipartFile(archive)},
                    FileObjTypeEnum.IMPORT_ERROR_LOG.getObjType(), List.of(), user.getTenantId(), user.getOrgId());
            if (uploaded.isEmpty()) {
                throw new IOException("ZIP 上传未返回文件");
            }
            sysFileService.saveImportFile(uploaded);
            operationLogService.record(TaxRefundOperationTypeEnum.FILING_MATERIAL_EXPORT, snapshot.size());
            process.setUrl(uploaded.get(0).getFilePath());
            process.setErrorExcelFileName(fileName);
            process.setImportStatus(true);
            process.getParsedData().put("resultMsg", "备案文件导出完成");
        } catch (Exception e) {
            log.error("退税备案文件导出失败, taskId={}", process.getTaskId(), e);
            process.getParsedData().put("resultMsg", "备案文件导出失败");
        } finally {
            try {
                archive.delete();
                importProgressService.endProgress(process);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }
    }

    private void writeAttachment(ZipOutputStream zip, Sheet manifest, Set<String> names, ArchiveFile file) throws Exception {
        SysFile source = sysFileService.getById(file.fileId());
        if (source == null || StrUtil.isBlank(source.getFileStoragePath())) {
            throw new IOException("备案附件不存在: " + file.fileId());
        }
        String extension = StrUtil.blankToDefault(file.extension(), source.getFileExt());
        String suffix = StrUtil.isBlank(extension) ? "" : "." + safeName(extension);
        String name = file.baseName() + suffix;
        for (int i = 2; !names.add(file.directory() + "/" + name); i++) {
            name = file.baseName() + "_" + i + suffix;
        }
        try (InputStream input = FileUploadUtils.loadInputSteamByFilePath(source.getFileStoragePath())) {
            if (input == null) {
                throw new IOException("无法读取备案附件: " + file.fileId());
            }
            zip.putNextEntry(new ZipEntry(file.directory() + "/" + name));
            input.transferTo(zip);
            zip.closeEntry();
        }
        writeRow(manifest, List.of(file.customsNo(), file.directory(), file.category(), file.billNo(), name));
    }

    static String safeName(String name) {
        StringBuilder safe = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            safe.append(Character.isISOControl(c) || "\\/:*?\"<>|".indexOf(c) >= 0 ? '_' : c);
        }
        String value = safe.toString().strip().replaceFirst("[. ]+$", "");
        return StrUtil.blankToDefault(value, "_");
    }

    private String formatDate(Date date) {
        return date == null ? "" : DateUtil.formatDate(date);
    }

    private void writeRow(Sheet sheet, List<String> values) {
        Row row = sheet.createRow(sheet.getPhysicalNumberOfRows() == 0 ? 0 : sheet.getLastRowNum() + 1);
        for (int i = 0; i < values.size(); i++) {
            row.createCell(i).setCellValue(StrUtil.nullToEmpty(values.get(i)));
        }
    }

    private String owner(SecurityUserInfo user) {
        return user.getTenantId() + ":" + user.getOrgId() + ":" + user.getUserId();
    }

    private record ArchiveFile(Long fileId, String customsNo, String directory, String category, String billNo,
                               String baseName, String extension) {
    }
}
