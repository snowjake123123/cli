package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.dao.inq.InqSaleInquiryProductSpuMapper;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.model.base.enums.YesNoEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryStatusEnum;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.InqErrorCode;
import org.springframework.core.task.TaskRejectedException;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.print.enity.InputStreamCache;
import com.huake.erp.business.util.ReadExcelImageUtil;
import com.huake.erp.business.vo.ExcelImageInfo;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductSpuImportVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryPdCountRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductImportRespVo;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.ExcelMergeListener;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysMeteringUnitPageVo;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import com.huake.erp.system.service.SysMeteringUnitService;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import io.netty.util.internal.StringUtil;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.util.Pair;
import org.apache.fory.util.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.ImportConstants.ANALYZING;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_DATA_FAILED;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_FAILED_NO_DATA;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_CODE_NOT_EXISTS;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_CUSTOMER_IMG_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_CUSTOMER_IMG_VERIFICATION_FAILED;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_DISCONTINUED;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_MODEL_LENGTH_WARN;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_NAME_LENGTH_WARN;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_PD_CODE_REPEAT;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_PD_COUNT_CANNOT_LESS_THAN_ZERO;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_PD_COUNT_DATA_ERROR_NOT_EMPTY;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_PD_COUNT_DATA_FORMAT_INCORRECT;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_PD_COUNT_NOT_EMPTY;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_PD_METER_UNIT_NAME_NOT_EMPTY;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_PD_NAME_NOT_EMPTY;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_SALE_REMARK_LENGTH_WARN;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_SPECS_LENGTH_WARN;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_INQ_PRODUCT_UNREGISTERED_METER_UNIT_NAME_NOT_EXISTS;

/**
 * 销售询价单产品导入
 *
 * @author kimi
 * @since 2026-01-07
 */
@Slf4j
@Service
public class InqSaleInquiryProductSpuImportService extends ServiceImpl<InqSaleInquiryProductSpuMapper, InqSaleInquiryProductSpu> {

    @Resource
    private InqSaleInquiryPermissionService inqSaleInquiryPermissionService;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private InqSaleInquiryProductSpuImportService selfService;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private InqSaleInquiryProductSpuService inqSaleInquiryProductSpuService;
    @Resource
    private InqSaleInquiryPdCountService inqSaleInquiryPdCountService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileService fileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;
    @Resource
    private InqInquiryDataMapper inquiryDataMapper;

    /**
     * 销售询价单产品导入
     *
     * @param inquiryId 销售询价单id
     * @param file      上传的文件
     * @return 上传的结果
     */
    @SneakyThrows
    public BaseResult<ImportProcess> importProduct(Long inquiryId, MultipartFile file) {
        Long targetInquiryId = JHLongUtil.isNotNullOrZero(inquiryId) && inquiryId > 0 ? inquiryId : null;
        if (targetInquiryId != null) {
            InqSaleInquiry current = inqSaleInquiryPermissionService.getInqSaleInquiryById(targetInquiryId);
        }
        int startRowIndex = 3;
        ImportProcess importProcess = importProgressService.start();
        List<ImportValidatorResult> irList = new ArrayList<>();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(InqSaleInquiryProductSpuImportVo.class);
        importVo.setDataRowIndex(startRowIndex);
        importVo.setHeadRowIndex(startRowIndex);
        importVo.setFileName(file.getOriginalFilename());
        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());
        InputStreamCache inputStreamCache = new InputStreamCache(inputStream);
        // 读取excel数据
        ExcelMergeListener<InqSaleInquiryProductSpuImportVo> readListener = ExcelImportUtil.readListener(inputStreamCache.getInputStream(), importVo);

        List<InqSaleInquiryProductSpuImportVo> dataList = readListener.getDataList();

        importProcess.setProcessWithResult(5, new ArrayList<>());
        // 加锁
        SecurityUserInfo user = SecurityUtil.getUser();
        String key = Objects.isNull(inquiryId) ? "" : "" + inquiryId;
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), "inquiry" + key, user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();
        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            try {
                threadPoolTaskExecutor.execute(() -> {
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    UserLocaleContextHolder.setLocale(locale);

                    // 在这里可以处理包含图片的数据列表
                    selfService.doImportInquiryProduct(dataList, importProcess, irList, importMessageMap, targetInquiryId);

                    importProcess.setImportStatus(true);
                    importProcess.setProgress(100.0);
                    importProgressService.setProgress(importProcess);
                } catch (Exception e) {
                    log.error("销售询价单产品导入异常", e);
                    // 设置错误文件
                    if (importProcess.getImportResultList().stream().anyMatch(r -> Objects.nonNull(r.getRowNumber())
                            && ImportResult.containErrorResult(r.getResults()))) {
                        importProcess.setIsNeedErrorFile(Boolean.TRUE);
                        importProcess.setErrorExcelFileName(file.getOriginalFilename());
                        importProcess.setHeadRowIndex(startRowIndex - 1);
                        importProgressService.setProgress(importProcess);
                        try {
                            excelExportUtil.writeErrorExcel1(7, importProcess, bos.toByteArray(), user.getTenantId(), user.getOrgId());
                            importProcess.setProgress(75.0);
                            importProgressService.setProgress(importProcess);
                        } catch (IOException ex) {
                            log.error("导出错误文件失败", ex);
                        }
                    }
                } finally {
                    RedisUtil.unlock(processKey, 1);
                    HuakeSecurityContextHolder.clearContext();
                    UserLocaleContextHolder.clear();
                    importProgressService.endProgress(importProcess);
                }
                });
            } catch (TaskRejectedException exception) {
                RedisUtil.unlock(processKey, 1);
                importProgressService.endProgress(importProcess);
                throw exception;
            }
        } else {
            //没有拿到锁就返回
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 销售询价单产品导入
     *
     * @param dataList             读监听器
     * @param importProcess        导入结果
     * @param irList               导入验证结果列表
     * @param importI18nMessageMap 导入提示信息
     * @param inquiryId            销售询价单主键，空时仅解析模板
     */
    @Transactional(rollbackFor = Exception.class)
    public void doImportInquiryProduct(List<InqSaleInquiryProductSpuImportVo> dataList,
                                       ImportProcess importProcess, List<ImportValidatorResult> irList,
                                       Map<String, String> importI18nMessageMap, Long inquiryId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 工作线程只携带主键；在统一头锁之后重新检查状态和真实权限。
        InqSaleInquiry inqSaleInquiry = inquiryId == null ? null : inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryId);
        if (inqSaleInquiry != null && Objects.equals(inqSaleInquiry.getSheetStatus(), BizInquiryStatusEnum.COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92098);
        }
        if (CollUtil.isEmpty(dataList)) {
            ImportValidatorResult result = ImportValidatorResult.error(importI18nMessageMap.get(IMPORT_FAILED_NO_DATA));
            irList.add(result);
            importProcess.setImportResultList(irList);
            throw new ServiceException(CustomerErrorCode.E26711);
        }
        irList.add(ImportValidatorResult.normal(importI18nMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        irList.add(ImportValidatorResult.normal(importI18nMessageMap.get(ANALYZING)));
        handlerSpaces(dataList);
        // 当前模板仍不解析图片，避免把远程上传放进持头锁事务。
//        List<ExcelImageInfo> pictureInfo = getPictureInfo(inputStreamCache, dataList);
//        Pair<Map<Integer, ExcelImageInfo>, Map<Integer, ImportResult>> picturePair = getPicture(pictureInfo, importI18nMessageMap);
//        setProductImg(picturePair.getKey(), dataList);
        Pair<Map<Integer, ExcelImageInfo>, Map<Integer, ImportResult>> picturePair = Pair.create(new HashMap<>(), new HashMap<>());

        // 已有档案产品信息
        List<PdInfoSpu> pdInfoSpuList = getArchivePdInfoSpu(dataList, user);
        Map<Integer, List<ImportResult>> pdInfoSpuMap = getErrorArchivePdInfoSpu(dataList, pdInfoSpuList, importI18nMessageMap);
        importProcess.setProcessWithResult(15, irList);
        importProgressService.setProgress(importProcess);
        // 获取重复的产品数据
        Map<Integer, ImportResult> duplicateProductMap = getDuplicateProductMap(dataList, importI18nMessageMap);
        // 校验基本信息以及汇总所有的错误数据
        Map<Integer, List<ImportResult>> checkErrorMap = getPdCountErrorResult(dataList, importI18nMessageMap);
        // 校验必填项
        Map<Integer, List<ImportResult>> pdInfoLengthMapErrorMap = checkRequired(dataList, importI18nMessageMap);
        importProcess.setProcessWithResult(30, irList);
        importProgressService.setProgress(importProcess);
        // 获取全量数据以及组装数据
        summaryResult(irList, dataList, picturePair.getValue(), pdInfoSpuMap, duplicateProductMap, checkErrorMap, pdInfoLengthMapErrorMap);
        // 校验是否有误
        checkContainErrorResult(importProcess, irList, importI18nMessageMap);
        importProcess.setProcessWithResult(50, irList);
        importProgressService.setProgress(importProcess);
        if (Objects.isNull(inqSaleInquiry)) {
            // 封装获取新增的数据
            importProcess.setParsedData(getInsertData(dataList, pdInfoSpuList, user));
        } else {
            // 封装获取编辑修改产品的数据
            upsertInquiryProduct(dataList, inqSaleInquiry, pdInfoSpuList, user);
        }
        importProcess.setProcessWithResult(80, irList);
        importProgressService.setProgress(importProcess);
    }

    /**
     * 获取图片信息
     *
     * @param inputStreamCache 获取图片信息
     * @param dataList         数据列表
     * @return
     */
    private List<ExcelImageInfo> getPictureInfo(InputStreamCache inputStreamCache, List<InqSaleInquiryProductSpuImportVo> dataList) {
        try {
            return ReadExcelImageUtil.getAllImages(inputStreamCache);
        } catch (IOException e) {
            log.error("获取图片信息失败", e);
        }
        return Lists.newArrayList();
    }

    /**
     * 获取图片信息
     * 一个单元格存在多张图片截断
     * 一张图片在多个单元格中截断
     * 图片不在第6列中截断
     *
     * @param pictureInfoList      图片信息
     * @param importI18nMessageMap 错误信息
     * @return 图片信息
     */
    private Pair<Map<Integer, ExcelImageInfo>, Map<Integer, ImportResult>> getPicture(List<ExcelImageInfo> pictureInfoList, Map<String, String> importI18nMessageMap) {
        Map<Integer, ExcelImageInfo> map = new HashMap<>();
        Map<Integer, ImportResult> importResultMap = new HashMap<>();
        if (CollUtil.isEmpty(pictureInfoList)) {
            return Pair.create(map, importResultMap);
        }

        for (ExcelImageInfo imageInfo : pictureInfoList) {
            if (isInvalidImage(imageInfo, map)) {
                importResultMap.put(imageInfo.getActualRow(), ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_CUSTOMER_IMG_VERIFICATION_FAILED)));
                continue;
            }
            // 使用左上角行列作为 key，注意：POI 行列从0开始
            map.put(imageInfo.getActualRow(), imageInfo);
        }
        return Pair.create(map, importResultMap);
    }

    /**
     * 设置图片信息
     *
     * @param picture  图片信息
     * @param dataList 数据列表
     */
    private void setProductImg(Map<Integer, ExcelImageInfo> picture, List<InqSaleInquiryProductSpuImportVo> dataList) {
        if (CollUtil.isEmpty(picture) || CollUtil.isEmpty(dataList)) {
            return;
        }
        for (InqSaleInquiryProductSpuImportVo spuImportVo : dataList) {
            spuImportVo.setPictureData(picture.get(spuImportVo.getRowIndex()));
        }
    }

    /**
     * 处理空格
     *
     * @param dataList 数据列表
     */
    private void handlerSpaces(List<InqSaleInquiryProductSpuImportVo> dataList) {
        dataList.forEach(data -> {
            data.setPdCode(CharSequenceUtil.trim(data.getPdCode()));
            data.setPdCnName(CharSequenceUtil.trim(data.getPdCnName()));
            data.setPdCnModel(CharSequenceUtil.trim(data.getPdCnModel()));
            data.setSpecsCnName(CharSequenceUtil.trim(data.getSpecsCnName()));
            data.setMeterUnitName(CharSequenceUtil.trim(data.getMeterUnitName()));
            data.setCustomerImgUpload(CharSequenceUtil.trim(data.getCustomerImgUpload()));
            data.setSaleRemark(CharSequenceUtil.trim(data.getSaleRemark()));
        });
    }

    /**
     * 封装获取编辑修改产品的数据
     *
     * @param dataList       数据列表
     * @param inqSaleInquiry 销售询价单
     * @param pdInfoSpuList  产品档案信息
     * @param user           当前操作用户
     */
    private void upsertInquiryProduct(List<InqSaleInquiryProductSpuImportVo> dataList,
                                      InqSaleInquiry inqSaleInquiry,
                                      List<PdInfoSpu> pdInfoSpuList, SecurityUserInfo user) {
        // 新增产品信息
        List<InqSaleInquiryProductSpu> addProductList = new ArrayList<>();
        // 新增产品数量信息
        List<InqSaleInquiryPdCount> addPdCountList = new ArrayList<>();
        List<InqSaleInquiryProductSpu> updatedProducts = new ArrayList<>();
        List<Long> replacedDemandProductIds = new ArrayList<>();

        // 获取已询价单已有的产品数据
        List<InqSaleInquiryProductSpu> inqProductList = getInqPdInfoSpu(inqSaleInquiry);

        // 如果是首次的空行询价查询需要进行删除操作
        handlerNullEmptyProduct(inqProductList);

        // 获取档案产品信息
        Map<String, PdInfoSpu> pdInfoMap = pdInfoSpuList.stream().collect(Collectors.toMap(PdInfoSpu::getPdCode, Function.identity()));
        // 获取产品详细信息
        Map<Long, PdInfoDetail> pdInfoDetailMap = getPdInfoDetail(pdInfoSpuList);

        Map<String, InqSaleInquiryProductSpu> pdIdCodeMap = inqProductList.stream()
                .filter(product -> pdInfoDetailMap.containsKey(product.getPdId()))
                .collect(Collectors.toMap(InqSaleInquiryProductSpu::getPdCode, Function.identity(), (first, second) -> {
                    throw new ServiceException(InqErrorCode.E92097);
                }));
        for (InqSaleInquiryProductSpuImportVo spuImportVo : dataList) {
            InqSaleInquiryProductSpu inqSaleInquiryProductSpu = pdIdCodeMap.get(spuImportVo.getPdCode());
            if (Objects.nonNull(inqSaleInquiryProductSpu)) {
                if (StringUtils.isNotBlank(spuImportVo.getSaleRemark())) {
                    inqSaleInquiryProductSpu.setSaleRemark(spuImportVo.getSaleRemark());
                    updatedProducts.add(inqSaleInquiryProductSpu);
                }
                if (CollUtil.isNotEmpty(spuImportVo.getPdCountList())) {
                    replacedDemandProductIds.add(inqSaleInquiryProductSpu.getInquiryProductId());
                    spuImportVo.getPdCountList().forEach(count -> addPdCountList.add(getPdCount(inqSaleInquiryProductSpu, count)));
                }
                continue;
            }
            InqSaleInquiryProductSpu spu = new InqSaleInquiryProductSpu();
            BeanUtil.copyProperties(spuImportVo, spu);
            spu.setSaleInquiryId(inqSaleInquiry.getInquiryId());
            spu.setPurInquiryId(inqSaleInquiry.getPurInquiryId());
            spu.setIsInquired(false);
            spu.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
            spu.setInquiryProductId(IdWorker.getId());
            spu.setCreateTime(new Date());
            spu.setOrgId(inqSaleInquiry.getOrgId());
            spu.setTenantId(inqSaleInquiry.getTenantId());

            addProductList.add(spu);
            // 产品数量信息
            List<InqSaleInquiryPdCountRespVo> pdCountList = new ArrayList<>();
            for (BigDecimal count : spuImportVo.getPdCountList()) {
                InqSaleInquiryPdCountRespVo pdCount = new InqSaleInquiryPdCountRespVo();
                pdCount.setInquiryId(inqSaleInquiry.getInquiryId());
                pdCount.setInquiryProductId(spu.getInquiryProductId());
                pdCount.setMeterUnitName(spu.getMeterUnitName());
                pdCount.setCount(count);
                pdCount.setOrgId(spu.getOrgId());
                pdCount.setTenantId(spu.getTenantId());
                pdCountList.add(pdCount);
            }
            addPdCountList.addAll(pdCountList);

            PdInfoSpu pdInfoSpu = pdInfoMap.get(spuImportVo.getPdCode());
            if (Objects.isNull(pdInfoSpu)) {

                continue;
            }
            spu.setPdId(pdInfoSpu.getPdId());
            spu.setPdCode(pdInfoSpu.getPdCode());
            spu.setPdCnName(pdInfoSpu.getPdCnName());
            spu.setPdCnModel(pdInfoSpu.getPdCnModel());
            spu.setSpecsCnName(pdInfoSpu.getSpecsCnName());

            PdInfoDetail pdInfoDetail = pdInfoDetailMap.get(pdInfoSpu.getPdId());
            if (Objects.nonNull(pdInfoDetail)) {
                spu.setMeterUnitName(pdInfoDetail.getMeterUnitName());
                spu.setMeterUnitEnName(pdInfoDetail.getMeterUnitEnName());
                spu.setMeterUnitSymbol(pdInfoDetail.getMeterUnitSymbol());
            }
        }

        if (CollUtil.isNotEmpty(addProductList)) {
            // 导入新增行未建档产品无英文名，按「中文名+英文名」复合键解析兜底回填（自建优先、内置兜底）
            sysMeteringUnitService.enrichMeterUnit(addProductList,
                    InqSaleInquiryProductSpu::getMeterUnitName, InqSaleInquiryProductSpu::getMeterUnitEnName,
                    InqSaleInquiryProductSpu::setMeterUnitEnName, InqSaleInquiryProductSpu::setMeterUnitSymbol);
            // 使用批量插入提高性能
            inqSaleInquiryProductSpuService.saveBatch(addProductList);
        }
        if (!updatedProducts.isEmpty()) {
            inquiryDataMapper.updateProductRemarks(updatedProducts);
        }
        if (!replacedDemandProductIds.isEmpty()) {
            inqSaleInquiryPdCountService.deleteByInquiryProductId(replacedDemandProductIds);
        }
        if (!addPdCountList.isEmpty()) {
            inqSaleInquiryPdCountService.getBaseMapper().insertBatchSomeColumn(addPdCountList);
        }

        // 增加日志
        addImportLog(inqSaleInquiry, dataList, user);
    }

    /**
     * 获取产品数量信息
     *
     * @param inqSaleInquiryProductSpu 销售询价单产品信息
     * @param bigDecimal               数量
     * @return 产品数量信息
     */
    private static @NotNull InqSaleInquiryPdCount getPdCount(InqSaleInquiryProductSpu inqSaleInquiryProductSpu, BigDecimal bigDecimal) {
        InqSaleInquiryPdCount inqSaleInquiryPdCount = new InqSaleInquiryPdCount();
        inqSaleInquiryPdCount.setInquiryId(inqSaleInquiryProductSpu.getSaleInquiryId());
        inqSaleInquiryPdCount.setInquiryProductId(inqSaleInquiryProductSpu.getInquiryProductId());
        inqSaleInquiryPdCount.setCount(bigDecimal);
        inqSaleInquiryPdCount.setOrgId(inqSaleInquiryProductSpu.getOrgId());
        inqSaleInquiryPdCount.setTenantId(inqSaleInquiryProductSpu.getTenantId());
        return inqSaleInquiryPdCount;
    }

    /**
     * 获取新增的数据
     *
     * @param dataList      数据列表
     * @param pdInfoSpuList 档案产品信息
     * @param user          当前用户
     * @return 新增的数据
     */
    private JSONObject getInsertData(List<InqSaleInquiryProductSpuImportVo> dataList,
                                     List<PdInfoSpu> pdInfoSpuList, SecurityUserInfo user) {
        List<InqSaleInquiryProductImportRespVo> insertData = new ArrayList<>();
        // 获取档案产品信息
        Map<String, PdInfoSpu> pdInfoMap = pdInfoSpuList.stream().collect(Collectors.toMap(PdInfoSpu::getPdCode, Function.identity()));
        // 获取产品详细信息
        Map<Long, PdInfoDetail> pdInfoDetailMap = getPdInfoDetail(pdInfoSpuList);

        for (InqSaleInquiryProductSpuImportVo spuImportVo : dataList) {
            InqSaleInquiryProductImportRespVo insert = new InqSaleInquiryProductImportRespVo();
            BeanUtil.copyProperties(spuImportVo, insert);
            insertData.add(insert);
            insert.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
            insert.setIsInquired(false);
            insert.setCreateTime(new Date());
            insert.setOrgId(user.getOrgId());
            insert.setTenantId(user.getTenantId());

            List<InqSaleInquiryPdCountRespVo> pdCountList = new ArrayList<>();
            for (BigDecimal count : spuImportVo.getPdCountList()) {
                InqSaleInquiryPdCountRespVo pdCount = new InqSaleInquiryPdCountRespVo();
                pdCount.setMeterUnitName(insert.getMeterUnitName());
                pdCount.setCount(count);
                pdCount.setOrgId(user.getOrgId());
                pdCount.setTenantId(user.getTenantId());
                pdCountList.add(pdCount);
            }
            insert.setInquiryPdCountList(pdCountList);

            // 图片处理
            if (Objects.nonNull(spuImportVo.getPictureData())) {
                // 默认使用JPEG类型，可以根据实际需求调整
                MultipartFile inqProduct = convertPictureDataToMultipartFile(spuImportVo.getPictureData());
                List<SysFileVo> sysFileVos = fileService.batchUploadFile(new MultipartFile[]{inqProduct},
                        FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType(), null, false, user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName());
                if (CollUtil.isNotEmpty(sysFileVos)) {
                    insert.setCustomerImg(sysFileVos.get(0));
                }
            }

            PdInfoSpu pdInfoSpu = pdInfoMap.get(spuImportVo.getPdCode());
            if (Objects.isNull(pdInfoSpu)) {
                continue;
            }
            insert.setPdId(pdInfoSpu.getPdId());
            insert.setPdCode(pdInfoSpu.getPdCode());
            insert.setPdCnName(pdInfoSpu.getPdCnName());
            insert.setPdCnModel(pdInfoSpu.getPdCnModel());
            insert.setSpecsCnName(pdInfoSpu.getSpecsCnName());

            PdInfoDetail pdInfoDetail = pdInfoDetailMap.get(pdInfoSpu.getPdId());
            if (Objects.nonNull(pdInfoDetail)) {
                insert.setMeterUnitName(pdInfoDetail.getMeterUnitName());
                insert.setMeterUnitEnName(pdInfoDetail.getMeterUnitEnName());
                insert.setMeterUnitSymbol(pdInfoDetail.getMeterUnitSymbol());
            }
            // 同步更新数量列表中的计量单位名称
            for (InqSaleInquiryPdCountRespVo pdCount : pdCountList) {
                pdCount.setMeterUnitName(insert.getMeterUnitName());
            }

        }
        List<InqSaleInquiryProductImportRespVo> list = insertData.stream().filter(inster -> Objects.nonNull(inster.getPdId())).toList();
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(list, InqSaleInquiryProductImportRespVo::getPdId, "pdMainPath");

        JSONObject jsonObject = new JSONObject();
        jsonObject.put("productArray", insertData);
        return jsonObject;
    }

    /**
     * 校验是否存在异常
     *
     * @param importProcess        导入结果
     * @param irList               验证结果列表
     * @param importI18nMessageMap 导入提示信息
     */
    private void checkContainErrorResult(ImportProcess importProcess, List<ImportValidatorResult> irList, Map<String, String> importI18nMessageMap) {
        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResultList = irList.stream()
                    .filter(i -> ImportResultTypeEnum.ERROR.getValue().equals(i.getState()) && Objects.nonNull(i.getRowNumber()))
                    .toList();
            if (CollUtil.isNotEmpty(validatorResultList)) {
                irList.add(ImportValidatorResult.error(importI18nMessageMap.get(IMPORT_DATA_FAILED), validatorResultList.size()));
                importProcess.setImportResultList(irList);
                importProgressService.setProgress(importProcess);
            }
            throw new ServiceException(CustomerErrorCode.E26711);
        }
    }


    /**
     * 获取全量数据
     *
     * @param irList                  验证结果列表
     * @param dataList                数据列表
     * @param imgResultMap            图片信息
     * @param pdInfoSpuMap            已有档案产品信息
     * @param duplicateProductMap     重复产品信息
     * @param checkErrorMap           校验错误信息
     * @param pdInfoLengthMapErrorMap 长度校验错误信息
     */
    private void summaryResult(List<ImportValidatorResult> irList,
                               List<InqSaleInquiryProductSpuImportVo> dataList,
                               Map<Integer, ImportResult> imgResultMap,
                               Map<Integer, List<ImportResult>> pdInfoSpuMap,
                               Map<Integer, ImportResult> duplicateProductMap,
                               Map<Integer, List<ImportResult>> checkErrorMap,
                               Map<Integer, List<ImportResult>> pdInfoLengthMapErrorMap) {

        for (InqSaleInquiryProductSpuImportVo product : dataList) {
            Integer rowIndex = product.getRowIndex();
            List<ImportResult> result = new ArrayList<>();
            if (imgResultMap.containsKey(rowIndex)) {
                result.add(imgResultMap.get(rowIndex));
                imgResultMap.remove(rowIndex);
            }
            if (pdInfoSpuMap.containsKey(rowIndex)) {
                result.addAll(pdInfoSpuMap.get(rowIndex));
            }
            if (duplicateProductMap.containsKey(rowIndex)) {
                result.add(duplicateProductMap.get(rowIndex));
            }
            if (checkErrorMap.containsKey(rowIndex)) {
                result.addAll(checkErrorMap.get(rowIndex));
            }
            if (pdInfoLengthMapErrorMap.containsKey(rowIndex)) {
                result.addAll(pdInfoLengthMapErrorMap.get(rowIndex));
            }
            if (CollUtil.isNotEmpty(result)) {
                ImportValidatorResult validatorResult = new ImportValidatorResult();
                validatorResult.setResults(result);
                validatorResult.setRowNumber(rowIndex);
                irList.add(validatorResult);
            }
        }

        int index = 0;
        for (Map.Entry<Integer, ImportResult> entry : imgResultMap.entrySet()) {
            ImportValidatorResult validatorResult = new ImportValidatorResult();
            validatorResult.setResults(Collections.singletonList(entry.getValue()));
            validatorResult.setRowNumber(entry.getKey());
            irList.add(index++, validatorResult);
        }
    }

    /**
     * 校验必填项信息
     *
     * @param dateList             数据列表
     * @param importI18nMessageMap 导入提示信息
     */
    private Map<Integer, List<ImportResult>> checkRequired(List<InqSaleInquiryProductSpuImportVo> dateList, Map<String, String> importI18nMessageMap) {
        Map<Integer, List<ImportResult>> resultMap = new HashMap<>();
        // 查询计量单位
        Map<String, SysMeteringUnitPageVo> meterUnitMap = sysMeteringUnitService.getUnitMap();
        for (InqSaleInquiryProductSpuImportVo product : dateList) {
            List<ImportResult> rowResult = new ArrayList<>();
            resultMap.put(product.getRowIndex(), rowResult);
            if (StrUtil.isBlankIfStr(product.getPdCount())) {
                rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_PD_COUNT_NOT_EMPTY)));
            }
            if (CharSequenceUtil.isNotBlank(product.getSaleRemark()) && product.getSaleRemark().length() > NumberConstants.THREE_HUNDRED) {
                rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_SALE_REMARK_LENGTH_WARN)));
            }
            if (StringUtils.isNotBlank(product.getCustomerImgUpload()) && Objects.isNull(product.getPictureData())) {
                rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_CUSTOMER_IMG_ERROR)));
            }

            // 如果是建档产品不进行数据校验
            if (StringUtils.isNotBlank(product.getPdCode())) {
                continue;
            }
            if (StrUtil.isBlankIfStr(product.getPdCnName())) {
                rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_PD_NAME_NOT_EMPTY)));
            }
            if (StrUtil.isBlankIfStr(product.getMeterUnitName())) {
                rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_PD_METER_UNIT_NAME_NOT_EMPTY)));
            }
            if (StringUtils.isNotBlank(product.getMeterUnitName()) && !meterUnitMap.containsKey(product.getMeterUnitName())) {
                rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_UNREGISTERED_METER_UNIT_NAME_NOT_EXISTS)));
            }
            // 长度校验
            if (CharSequenceUtil.isNotBlank(product.getPdCnName()) && product.getPdCnName().length() > NumberConstants.FIFTY) {
                rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_NAME_LENGTH_WARN)));
            }
            if (CharSequenceUtil.isNotBlank(product.getPdCnModel()) && product.getPdCnModel().length() > NumberConstants.FIFTY) {
                rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_MODEL_LENGTH_WARN)));
            }
            if (CharSequenceUtil.isNotBlank(product.getSpecsCnName()) && product.getSpecsCnName().length() > NumberConstants.FIVE_HUNDRED) {
                rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_SPECS_LENGTH_WARN)));
            }
            if (CollUtil.isNotEmpty(rowResult)) {
                resultMap.put(product.getRowIndex(), rowResult);
            }

        }
        return resultMap;
    }

    /**
     * 获取档案信息
     *
     * @param dataList 数据列表
     * @param user     当前用户信息
     * @return 档案信息列表
     */
    private List<PdInfoSpu> getArchivePdInfoSpu(List<InqSaleInquiryProductSpuImportVo> dataList, SecurityUserInfo user) {
        List<String> pdCodeList = dataList.stream().map(InqSaleInquiryProductSpuImportVo::getPdCode).filter(StringUtils::isNotBlank).distinct().toList();
        if (CollUtil.isEmpty(pdCodeList)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<PdInfoSpu> queryWrapper = new LambdaQueryWrapper<PdInfoSpu>()
                .eq(PdInfoSpu::getOrgId, user.getOrgId())
                .in(PdInfoSpu::getPdCode, pdCodeList)
                .eq(PdInfoSpu::getDeleteFlag, 0)
                .in(PdInfoSpu::getPdType, Arrays.asList(0, 1));
        return pdInfoSpuService.list(queryWrapper);
    }

    /**
     * 获取销售询价单产品信息
     *
     * @param inqSaleInquiry 销售询价单
     * @return 销售询价单产品信息
     */
    private List<InqSaleInquiryProductSpu> getInqPdInfoSpu(InqSaleInquiry inqSaleInquiry) {
        if (Objects.isNull(inqSaleInquiry)) {
            return Lists.newArrayList();
        }

        LambdaQueryWrapper<InqSaleInquiryProductSpu> queryWrapper = new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                .eq(InqSaleInquiryProductSpu::getSaleInquiryId, inqSaleInquiry.getInquiryId())
                .ne(InqSaleInquiryProductSpu::getIsQuoted, 2);
        return inqSaleInquiryProductSpuService.list(queryWrapper);
    }

    /**
     * 获取重复的产品数据
     *
     * @param dataList         数据列表
     * @param importMessageMap 导入提示信息
     * @return 重复产品数据
     */
    private Map<Integer, ImportResult> getDuplicateProductMap(List<InqSaleInquiryProductSpuImportVo> dataList, Map<String, String> importMessageMap) {
        Map<Integer, ImportResult> resultMap = Maps.newHashMap();

        // 校验产品编码是否重复
        Map<String, List<InqSaleInquiryProductSpuImportVo>> collect = dataList.stream()
                .filter(product -> CharSequenceUtil.isNotBlank(product.getPdCode())).collect(Collectors.groupingBy(InqSaleInquiryProductSpuImportVo::getPdCode));
        collect.forEach((pdCode, products) -> {
            if (products.size() > 1) {
                String repeatLine = products.stream().map(RowIndex::getRowIndex).map(String::valueOf).collect(Collectors.joining(", "));
                for (InqSaleInquiryProductSpuImportVo product : products) {
                    resultMap.put(product.getRowIndex(), ImportResult.error(importMessageMap.get(IMPORT_INQ_PRODUCT_PD_CODE_REPEAT), repeatLine));
                }
            }
        });
        return resultMap;
    }

    private static final String PD_COUNT_SPLIT_REGEX = "[，,、;；]+";

    /**
     * 询价数量错误数据调整
     *
     * @param dataList             数据列表
     * @param importI18nMessageMap 导入提示信息
     * @return 询价数量错误数据
     */
    private Map<Integer, List<ImportResult>> getPdCountErrorResult(List<InqSaleInquiryProductSpuImportVo> dataList, Map<String, String> importI18nMessageMap) {
        Map<Integer, List<ImportResult>> resultMap = Maps.newHashMap();
        for (InqSaleInquiryProductSpuImportVo product : dataList) {
            Set<ImportResult> rowResult = new HashSet<>();
            if (StringUtils.isBlank(product.getPdCount())) {
                continue;
            }
            // 分割字符串
            List<String> parts = Arrays.stream(product.getPdCount().split(PD_COUNT_SPLIT_REGEX)).map(String::trim).distinct().toList();
            // 转换为BigDecimal列表
            List<BigDecimal> pdCountList = new ArrayList<>();
            for (String part : parts) {
                String pdCount = part.trim();
                if (!NumberUtil.isNumber(pdCount)) {
                    rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_PD_COUNT_DATA_ERROR_NOT_EMPTY)));
                    continue;
                }
                BigDecimal value = new BigDecimal(pdCount);
                if (!isValidBigDecimalFormat(value)) {
                    rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_PD_COUNT_DATA_FORMAT_INCORRECT)));
                    break;
                } else if (value.compareTo(BigDecimal.ZERO) <= 0) {
                    rowResult.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_PD_COUNT_CANNOT_LESS_THAN_ZERO)));
                }
                pdCountList.add(value);
            }
            if (CollUtil.isNotEmpty(rowResult)) {
                resultMap.put(product.getRowIndex(), new ArrayList<>(rowResult));
            } else {
                product.setPdCountList(pdCountList);
            }
        }
        return resultMap;
    }

    /**
     * 校验BigDecimal数值格式是否符合要求
     * 总位数不超过20位（整数部分最多14位 + 小数部分最多6位），小数位不超过6位
     *
     * @param value 待校验的数值
     * @return 是否符合格式要求
     */
    private boolean isValidBigDecimalFormat(BigDecimal value) {
        if (value == null) {
            return false;
        }

        // 获取数值的字符串表示（去掉尾部零）
        String valueStr = value.stripTrailingZeros().toPlainString();

        // 如果包含小数点
        if (valueStr.contains(".")) {
            int dotIndex = valueStr.indexOf('.');
            int fractionalDigits = valueStr.length() - dotIndex - 1;  // 小数位数

            // 检查小数位数是否超过6位
            if (fractionalDigits > 6) {
                return false;
            }

            // 检查总位数（不含小数点）是否超过20位
            int totalDigits = dotIndex + fractionalDigits;
            return totalDigits <= 20;
        } else {
            // 如果是整数，检查整数位数是否超过14位
            return valueStr.length() <= 14;
        }
    }

    /**
     * 获取错误的档案产品信息
     *
     * @param dataList             数据列表
     * @param pdInfoSpuList        档案产品信息列表
     * @param importI18nMessageMap 国际化消息提示
     * @return 错误的档案产品信息
     */
    private Map<Integer, List<ImportResult>> getErrorArchivePdInfoSpu(List<InqSaleInquiryProductSpuImportVo> dataList, List<PdInfoSpu> pdInfoSpuList,
                                                                      Map<String, String> importI18nMessageMap) {
        Map<Integer, List<ImportResult>> resultMap = Maps.newHashMap();
        Map<String, Integer> pdTypeMap = pdInfoSpuList.stream().collect(Collectors.toMap(PdInfoSpu::getPdCode, PdInfoSpu::getPdType));
        for (InqSaleInquiryProductSpuImportVo productSpu : dataList) {
            List<ImportResult> importResultList = new ArrayList<>();
            resultMap.put(productSpu.getRowIndex(), importResultList);
            if (StringUtils.isBlank(productSpu.getPdCode())) {
                continue;
            }
            Integer pdType = pdTypeMap.get(productSpu.getPdCode());
            if (Objects.isNull(pdType)) {
                importResultList.add(ImportResult.warn(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_CODE_NOT_EXISTS)));
                productSpu.setPdCode(StringUtil.EMPTY_STRING);
            } else if (pdType.equals(1)) {
                importResultList.add(ImportResult.error(importI18nMessageMap.get(IMPORT_INQ_PRODUCT_DISCONTINUED)));
            }

        }
        return resultMap;
    }

    /**
     * 获取档案产品信息
     *
     * @param pdInfoSpuList 档案产品信息列表
     * @return 档案产品信息
     */
    private Map<Long, PdInfoDetail> getPdInfoDetail(List<PdInfoSpu> pdInfoSpuList) {
        Map<Long, PdInfoDetail> pdInfoDetailMap = new HashMap<>();
        if (CollUtil.isEmpty(pdInfoSpuList)) {
            return pdInfoDetailMap;
        }
        List<Long> pdIdList = pdInfoSpuList.stream().map(PdInfoSpu::getPdId).toList();
        List<PdInfoDetail> pdInfoDetailList = pdInfoDetailService.getPdInfoDetailByPdIds(pdIdList);
        pdInfoDetailMap = pdInfoDetailList.stream().collect(Collectors.toMap(PdInfoDetail::getPdId, i -> i));
        return pdInfoDetailMap;
    }

    /**
     * 将byte[]图片数据转换为MultipartFile
     *
     * @param pictureData 图片信息
     * @return MultipartFile
     */
    public MultipartFile convertPictureDataToMultipartFile(ExcelImageInfo pictureData) {

        String fileName = "inqProduct";
        // 创建自定义MultipartFile实现
        return new MultipartFile() {
            @NotNull
            @Override
            public String getName() {
                return fileName;
            }

            @Override
            public String getOriginalFilename() {
                return fileName + ".png";
            }

            @Override
            public String getContentType() {
                return pictureData.getMimeType();
            }

            @Override
            public boolean isEmpty() {
                return pictureData.getData() == null || pictureData.getData().length == 0;
            }

            @Override
            public long getSize() {
                return pictureData.getData() == null ? 0 : pictureData.getData().length;
            }

            @NotNull
            @Override
            public byte[] getBytes() throws IOException {
                return pictureData.getData() == null ? new byte[0] : pictureData.getData();
            }

            @NotNull
            @Override
            public InputStream getInputStream() throws IOException {
                return new ByteArrayInputStream(pictureData.getData() == null ? new byte[0] : pictureData.getData());
            }

            @Override
            public void transferTo(@NotNull File dest) throws IOException, IllegalStateException {
                try (FileOutputStream fos = new FileOutputStream(dest)) {
                    if (pictureData.getData() != null) {
                        fos.write(pictureData.getData());
                    }
                }
            }
        };
    }

    /**
     * 验证图片是否有效
     *
     * @param imageInfo 图片信息
     * @param map       已存在的图片映射
     * @return 是否无效图片
     */
    private boolean isInvalidImage(ExcelImageInfo imageInfo, Map<Integer, ExcelImageInfo> map) {
        // 检查行号是否小于3（前3行为固定模板数据）
        if (imageInfo.getActualRow() < 3) {
            return true;
        }

        if (imageInfo.getActualRow() != imageInfo.getActualEndRow()) {
            return true;
        }

        // 检查图片是否跨越多个列（图片应在单一单元格内）
        if (imageInfo.getActualCol() != imageInfo.getActualEndCol()) {
            return true;
        }

        // 检查图片是否在第6列
        if (imageInfo.getActualCol() != 7) {
            return true;
        }

        // 检查该行是否已存在图片
        return map.containsKey(imageInfo.getActualRow());
    }

    /**
     * 处理空行数据 如果没有任何的信息，需要进行删除操作
     *
     * @param inqProductList 询价产品列表
     */
    private void handlerNullEmptyProduct(List<InqSaleInquiryProductSpu> inqProductList) {
        if (CollUtil.isEmpty(inqProductList) || CollUtil.size(inqProductList) != 1) {
            return;
        }

        InqSaleInquiryProductSpu product = inqProductList.get(0);
        if (!CharSequenceUtil.isAllBlank(product.getPdCnName(), product.getPdCnModel(), product.getSpecsCnName(),
                product.getMeterUnitName(), product.getMeterUnitEnName(), product.getMeterUnitSymbol(), product.getSaleRemark())) {
            return;
        }

        if (Boolean.TRUE.equals(product.getIsInquired())
                || Objects.equals(product.getMergeFlag(), YesNoEnum.YES.getValue())) {
            return;
        }

        List<Integer> objTypeList = Arrays.asList(FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType(),
                FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType(), FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType());
        List<BizFileResp> files = fileRelatedSearchService.queryFileResp(Collections.singletonList(product.getInquiryProductId()), objTypeList);
        if (CollUtil.isNotEmpty(files)) {
            return;
        }
        inqSaleInquiryProductSpuService.removeById(product.getInquiryProductId());
    }

    /**
     * 添加导入日志
     *
     * @param inqSaleInquiry 销售询价单信息
     * @param dataList       导入的数据
     * @param user           用户信息
     */
    private void addImportLog(InqSaleInquiry inqSaleInquiry, List<InqSaleInquiryProductSpuImportVo> dataList, SecurityUserInfo user) {
        if (CollUtil.isEmpty(dataList)) {
            return;
        }
        // 手动记录操作日志（使用动态参数）
        String actionTitle = "action.InqSaleInquiryProductSpu.import";
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(inqSaleInquiry.getInquiryId());
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_SALE_INQUIRY.getEntityName());
        changeLog.setActionType(FieldChangeActionType.IMPORT.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.setActionTitleParams(dataList.size() + "");
        fieldChangeLogService.recordOperationLog(SimpleUserInfo.from(user.getOriginalUser()), changeLog);

    }

}
