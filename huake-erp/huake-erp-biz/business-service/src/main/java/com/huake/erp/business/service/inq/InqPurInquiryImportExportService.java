package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.dao.inq.InqPurInquirySheetMapper;
import com.huake.erp.business.entity.inq.InqInquiryPerson;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.business.vo.req.inq.InqPurInquiryExportReq;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryQuotationImportExportListVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryQuotationImportTempVo;
import com.huake.erp.business.vo.resp.inq.SupplierCheckParamVo;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.resp.SysMeteringUnitPageVo;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.product.enums.SupplierTypeEnum;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.resp.PdSkuRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import com.huake.erp.system.service.SysMeteringUnitService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.system.util.SystemConfigCache;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.resp.SysDecimalRespVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购询价单信息表(InqPurInquirySheet)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Slf4j
@Service
public class InqPurInquiryImportExportService extends ServiceImpl<InqPurInquirySheetMapper, InqPurInquirySheet> {
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private InqPurInquiryProductSpuService inqPurInquiryProductSpuService;
    @Resource
    private InqPurInquiryQuotationLadderService inqPurInquiryQuotationLadderService;
    @Resource
    private InqPurInquiryQuotationPackageService inqPurInquiryQuotationPackageService;
    @Resource
    private InqChatGroupMessageService inqChatGroupMessageService;
    @Resource
    private InqPurInquiryDutyRelationService inqPurInquiryDutyRelationService;
    @Resource
    private InqInquiryPersonService inqInquiryPersonService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private ObjectProvider<InqPurInquiryImportExportService> importExportServiceProxy;
    @Resource
    private InqLegacyWriteTransactionService legacyWriteTransactionService;
    @Resource
    private InqPurInquirySheetPermissionQueryService inquiryAccessService;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private BpSupplierArchivesService bpSupplierArchivesService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private InqQuotationHistoryService inqQuotationHistoryService;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;

    private static void validityDateAndDeliveryCycle(Map<String, String> importMessageMap, InqPurInquiryQuotationImportExportListVo importVo,
                                                     InqPurInquiryProductQuotation inquiryProductQuotation, Date now, List<ImportResult> results) {
        //    ○ 报价有效期：报价有效期不能为空 ；报价有效期填写有误
        if (CharSequenceUtil.isNotBlank(importVo.getQuotationValidityDateCountStr()) && CharSequenceUtil.isNotBlank(importVo.getQuotationValidityDateCountStr().trim())) {
            if (NumberUtil.isInteger(importVo.getQuotationValidityDateCountStr())) {
                inquiryProductQuotation.setQuotationValidity(DateUtil.offsetDay(now, Integer.parseInt(importVo.getQuotationValidityDateCountStr())));
            } else {
                //报价有效期填写有误
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_QUOTATION_VALIDITY_DATE_COUNT_ERROR)));
            }
        }
        if (CharSequenceUtil.isNotBlank(importVo.getDeliveryCycleStr()) && CharSequenceUtil.isNotBlank(importVo.getDeliveryCycleStr().trim())) {
            //    ○ 交货周期：交货周期不能为空 ；交货周期填写有误
            if (NumberUtil.isInteger(importVo.getDeliveryCycleStr())) {
                inquiryProductQuotation.setDeliveryCycle(Integer.parseInt(importVo.getDeliveryCycleStr()));
            } else {
                //交货周期填写有误
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_DELIVERY_CYCLE_ERROR)));
            }
        }
    }

    private static InqSaleInquiryProductSpu getProductSpu(Map<String, String> importMessageMap,
                                                          InqPurInquiryQuotationImportTempVo tempVo,
                                                          InqPurInquiryQuotationImportExportListVo importVo,
                                                          long inquiryProductId,
                                                          InqPurInquiryQuotationImportExportListVo tablePd,
                                                          List<ImportResult> results, Map<String, SysMeteringUnitPageVo> unitMap) {
        InqSaleInquiryProductSpu inquiryProduct = new InqSaleInquiryProductSpu();
        inquiryProduct.setInquiryProductId(inquiryProductId);
        if (Objects.isNull(tablePd.getPdId())) {
            // 未建档产品名称不能为空
            if (CharSequenceUtil.isBlank(importVo.getPdCnName()) || CharSequenceUtil.isBlank(importVo.getPdCnName().trim())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_UN_FIEL_PD_NAME_EMPTY)));
            }
            // 未建档产品计量单位不能为空
            if (CharSequenceUtil.isBlank(importVo.getMeterUnitName()) || CharSequenceUtil.isBlank(importVo.getMeterUnitName().trim())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_UN_FIEL_PD_METER_UNIT_EMPTY)));
            } else {
                if (!unitMap.containsKey(importVo.getMeterUnitName())) {
                    // 计量单位不存在
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_UN_FIEL_PD_METER_UNIT_NOT_EXIST)));
                } else {
                    inquiryProduct.setMeterUnitName(importVo.getMeterUnitName());
                    inquiryProduct.setMeterUnitSymbol(unitMap.get(importVo.getMeterUnitName()).getUnitSymbol());
                    inquiryProduct.setMeterUnitEnName(unitMap.get(importVo.getMeterUnitName()).getUnitNameEn());
                }
            }
            inquiryProduct.setPdCnName(importVo.getPdCnName());
            inquiryProduct.setPdCnModel(importVo.getPdCnModel());
            inquiryProduct.setSpecsCnName(importVo.getSpecsCnName());
            tempVo.getProductMap().put(inquiryProductId, inquiryProduct);
        } else {
            inquiryProduct.setPdCnName(tablePd.getPdCnName());
            inquiryProduct.setPdCnModel(tablePd.getPdCnModel());
            inquiryProduct.setSpecsCnName(tablePd.getSpecsCnName());
            inquiryProduct.setPdCode(tablePd.getPdCode());
        }
        return inquiryProduct;
    }

    private static void guidancePrice(Map<String, String> importMessageMap, InqPurInquiryQuotationImportExportListVo importVo, InqPurInquiryProductQuotation inquiryProductQuotation,
                                      List<ImportResult> results, SysDecimalRespVo config) {
        //    ○ 销售指导价：销售指导价不能为空
        if (CharSequenceUtil.isNotBlank(importVo.getSaleGuidancePriceStr()) && CharSequenceUtil.isNotBlank(importVo.getSaleGuidancePriceStr().trim())) {
            if (NumberUtil.isNumber(importVo.getSaleGuidancePriceStr())) {
                //判断小数位数不能超过6位，总长度不超过20位
                BigDecimal saleGuidancePrice = new BigDecimal(importVo.getSaleGuidancePriceStr());
                // 3. 校验小数位数不超过6位（注意：BigDecimal的scale是小数位数，负数表示整数位）
                int scale = saleGuidancePrice.stripTrailingZeros().scale(); // 去掉末尾零后的小数位数（更精准）
                if (scale > 6) {
                    // 小数位数超过6位
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_SALE_GUIDANCE_PRICE_SCALE_ERROR)));
                } else {
                    // 所有校验通过，赋值
                    inquiryProductQuotation.setSaleGuidancePrice(DecimalFormatUtil.setBigDecimalScale(saleGuidancePrice, config));
                }
            } else {
                //销售指导价填写有误
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_SALE_GUIDANCE_PRICE_ERROR)));
            }
        }
        if (CharSequenceUtil.isNotBlank(importVo.getPurchaseGuidancePriceStr()) && CharSequenceUtil.isNotBlank(importVo.getPurchaseGuidancePriceStr().trim())) {
            if (NumberUtil.isNumber(importVo.getPurchaseGuidancePriceStr())) {
                //判断小数位数不能超过6位，总长度不超过20位
                BigDecimal purchaseGuidancePrice = new BigDecimal(importVo.getPurchaseGuidancePriceStr());
                // 3. 校验小数位数不超过6位（注意：BigDecimal的scale是小数位数，负数表示整数位）
                int scale = purchaseGuidancePrice.stripTrailingZeros().scale(); // 去掉末尾零后的小数位数（更精准）
                if (scale > 6) {
                    // 小数位数超过6位
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PURCHASE_GUIDANCE_PRICE_SCALE_ERROR)));
                } else {
                    // 所有校验通过，赋值
                    inquiryProductQuotation.setPurchaseGuidancePrice(DecimalFormatUtil.setBigDecimalScale(purchaseGuidancePrice, config));
                }
            } else {
                //供货商报价填写有误
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PURCHASE_GUIDANCE_PRICE_ERROR)));
            }
            if (Objects.nonNull(inquiryProductQuotation.getPurchaseGuidancePrice())
                    && Objects.nonNull(inquiryProductQuotation.getSaleGuidancePrice())) {
                inquiryProductQuotation.setGrossMargin(inquiryProductQuotation.getSaleGuidancePrice().signum() == 0
                        ? BigDecimal.ZERO : AmountUtil.grossMarginCalculation(inquiryProductQuotation.getSaleGuidancePrice(),
                        inquiryProductQuotation.getPurchaseGuidancePrice()));
            }
        }
    }

    private static boolean supplierCheckAndIsSync(SupplierCheckParamVo param, SecurityUserInfo user, Long purchaseQuoterId) {
        InqPurInquiryQuotationImportExportListVo importVo = param.getImportVo();
        if (CharSequenceUtil.isBlank(importVo.getSupplierName()) || CharSequenceUtil.isBlank(importVo.getSupplierName().trim())) {
            return false;
        }
        boolean isSync = false;
        // 从DTO中获取所有参数（保持原逻辑不变，仅取值方式改变）
        Map<String, String> importMessageMap = param.getImportMessageMap();
        InqPurInquiryQuotationImportTempVo tempVo = param.getTempVo();
        Map<String, BpSupplierArchivesBase> supplierArchivesBaseMap = param.getSupplierArchivesBaseMap();
        List<ImportResult> results = param.getResults();
        InqPurInquiryProductQuotation inquiryProductQuotation = param.getInquiryProductQuotation();
        Map<String, InqPurInquiryQuotationImportExportListVo> supplierQuotationMap = param.getSupplierQuotationMap();
        List<InqPurInquiryQuotationImportExportListVo> maybeDuplicatePdQuotations = param.getMaybeDuplicatePdQuotations();
        InqSaleInquiryProductSpu inquiryProduct = param.getInquiryProduct();
        long inquiryProductId = inquiryProduct.getInquiryProductId();
        boolean isAllAuth = param.isAllAuth();
        Long userId = user.getUserId();
        Map<String, PdSkuRespVo> skuInfoByPdIdsMap = param.getSkuInfoByPdIdsMap();
        InqPurInquiryQuotationImportExportListVo tablePd = param.getTablePd();
        List<Integer> duplicateRowIndexs = maybeDuplicatePdQuotations.stream()
                .map(RowIndex::getRowIndex).filter(rowIndex ->
                        !Objects.equals(rowIndex, importVo.getRowIndex())).toList();
        if (CollUtil.isNotEmpty(duplicateRowIndexs)) {
            // 本行与{}行供货商重复
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PD_QUOTATION_DUPLICATE),
                    CollUtil.join(duplicateRowIndexs, StrPool.COMMA)));
        }
        boolean isOther = !isAllAuth && !CharSequenceUtil.equals(importVo.getPurchaseQuoterName(), user.getRealName())
                && !Objects.equals(purchaseQuoterId, user.getUserId());

        //●供货商名称不存在：导入失败，红色拦截提示→供货商不存在
        if (!supplierArchivesBaseMap.containsKey(importVo.getSupplierName())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_SUPPLIER_NOT_EXIST)));
            if (Objects.isNull(purchaseQuoterId)
                    && CharSequenceUtil.isNotBlank(importVo.getPurchaseQuoterName())
                    && CharSequenceUtil.isNotBlank(importVo.getPurchaseQuoterName().trim())) {
                //报价人不存在
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PURCHASE_QUOTER_NOT_EXIST)));
            }
        } else {
            BpSupplierArchivesBase bpSupplierArchivesBase = supplierArchivesBaseMap.get(importVo.getSupplierName());
            inquiryProductQuotation.setSupplierId(bpSupplierArchivesBase.getSupplierId());
            inquiryProductQuotation.setSupplierName(bpSupplierArchivesBase.getSupplierName());
            inquiryProductQuotation.setSupplierCode(bpSupplierArchivesBase.getSupplierCode());

            if (supplierQuotationMap.containsKey(inquiryProductId + importVo.getSupplierName())) {
                InqPurInquiryQuotationImportExportListVo tableQuotation = supplierQuotationMap.get(inquiryProductId + importVo.getSupplierName());
                // 报价人为空的系统行视同可认领，不判"他人已选供货商"
                if ((!Objects.equals(tableQuotation.getPurchaseQuoterId(), purchaseQuoterId)
                        && !CharSequenceUtil.equals(tableQuotation.getPurchaseQuoterName(), importVo.getPurchaseQuoterName()))
                        || (!isAllAuth && Objects.nonNull(tableQuotation.getPurchaseQuoterId())
                        && !Objects.equals(tableQuotation.getPurchaseQuoterId(), userId))) {
                    //产品已有报价人选择此供货商，不可重复选择
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_OTHER_QUOTED_FOR_PD)));
                } else {
                    inquiryProductQuotation.setId(tableQuotation.getQuotationId());
                    if (Objects.equals(tableQuotation.getQuotationIsQuoted(),
                            BizInquiryProductQuotationStatusEnum.QUOTED.getValue())) {
                        tempVo.getAddMessagePdNames().add(inquiryProduct.getCodeName());
                        tempVo.getAddHistoryQuotationIds().add(tableQuotation.getQuotationId());
                    }
                }
                //报价人处理
                if (CharSequenceUtil.equals(tableQuotation.getPurchaseQuoterName(), importVo.getPurchaseQuoterName())) {
                    isOther = false;
                    inquiryProductQuotation.setPurchaseQuoterId(tableQuotation.getPurchaseQuoterId());
                    inquiryProductQuotation.setPurchaseQuoterName(tableQuotation.getPurchaseQuoterName());
                } else {
                    if (Objects.isNull(purchaseQuoterId)
                            && CharSequenceUtil.isNotBlank(importVo.getPurchaseQuoterName())
                            && CharSequenceUtil.isNotBlank(importVo.getPurchaseQuoterName().trim())) {
                        //报价人不存在
                        results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PURCHASE_QUOTER_NOT_EXIST)));
                    } else {
                        inquiryProductQuotation.setPurchaseQuoterId(purchaseQuoterId);
                        inquiryProductQuotation.setPurchaseQuoterName(importVo.getPurchaseQuoterName());
                    }
                }
            } else {
                if (Objects.isNull(purchaseQuoterId)
                        && CharSequenceUtil.isNotBlank(importVo.getPurchaseQuoterName())
                        && CharSequenceUtil.isNotBlank(importVo.getPurchaseQuoterName().trim())) {
                    //报价人不存在
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PURCHASE_QUOTER_NOT_EXIST)));
                }
                inquiryProductQuotation.setPurchaseQuoterId(purchaseQuoterId);
                inquiryProductQuotation.setPurchaseQuoterName(importVo.getPurchaseQuoterName());
                isSync = true;
                inquiryProductQuotation.setIsRecommendQuotation(false);
                inquiryProductQuotation.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
            }
            if (skuInfoByPdIdsMap.containsKey(tablePd.getPdId() + importVo.getSupplierName())) {
                PdSkuRespVo pdSkuRespVo = skuInfoByPdIdsMap.get(tablePd.getPdId() + importVo.getSupplierName());
                if (Objects.nonNull(tablePd.getSkuPdId())) {
                    isSync = false;
                }
                inquiryProductQuotation.setSkuPdId(pdSkuRespVo.getSkuPdId());
                inquiryProductQuotation.setSkuPdCode(pdSkuRespVo.getSkuPdCode());
            }
        }
        if (isOther) {
            // 无权导入他人报价
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.INQUIRY_PRODUCT_IMPORT_NO_AUTH_QUOTER)));
        }
        return isSync;
    }

    private static void checkQuotationAuth(Map<String, String> importMessageMap,
                                           Map<Long, List<InqPurInquiryQuotationImportExportListVo>> pdAndQuotationMap,
                                           long inquiryProductId,
                                           List<ImportResult> results,
                                           boolean isAllAuth,
                                           Map<Long, List<InqPurInquiryDutyRelation>> responsibledMap,
                                           SecurityUserInfo user) {
        if (!pdAndQuotationMap.containsKey(inquiryProductId)) {
            //
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_ID_ERROR)));
        } else {
            // ID存在，导入时产品负责人变更，或被销售删了成已失效产品，提示：无产品导入权限，无法导入报价
            if (Objects.equals((pdAndQuotationMap.get(inquiryProductId)).get(0).getPdIsQuoted(),
                    BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                    || (!isAllAuth && !responsibledMap.containsKey(inquiryProductId))
                    || (!isAllAuth && responsibledMap.get(inquiryProductId).stream().noneMatch(item -> Objects.equals(item.getUserId(), user.getUserId())))) {
                // 无产品导入权限，无法导入报价
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.INQUIRY_PRODUCT_IMPORT_NO_AUTH)));
            }
        }
    }

    private static void pdNumberAndUnit(Map<String, String> importMessageMap,
                                        InqPurInquiryQuotationImportExportListVo importVo,
                                        InqPurInquiryProductQuotation inquiryProductQuotation,
                                        List<ImportResult> results, Map<String, SysMeteringUnitPageVo> unitMap) {
        if (CharSequenceUtil.isBlank(importVo.getPdNumberStr()) || CharSequenceUtil.isBlank(importVo.getPdNumberStr().trim())) {
            return;
        }
        //    ○ 询价数量：询价数量不能为空； 询价数量填写有误
        String pdNumberStr = importVo.getPdNumberStr().trim();
        if (NumberUtil.isNumber(pdNumberStr)) {
            //判断小数位数不能超过6位，总长度不超过20位
            BigDecimal pdNumber = new BigDecimal(pdNumberStr);
            if (pdNumber.compareTo(BigDecimal.ZERO) <= 0) {
                //询价数量填写有误
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PD_NUMBER_MUST_BE_GREATER_THAN_ZERO)));
            }
            // 3. 校验小数位数不超过6位（注意：BigDecimal的scale是小数位数，负数表示整数位）
            int scale = pdNumber.stripTrailingZeros().scale(); // 去掉末尾零后的小数位数（更精准）
            if (scale > 6) {
                // 小数位数超过6位
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PD_NUMBER_SCALE_ERROR)));
            } else {
                // 所有校验通过，赋值
                inquiryProductQuotation.setPdNumber(pdNumber);
            }
        } else {
            //询价数量填写有误
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PD_NUMBER_ERROR)));
        }
        if (!unitMap.containsKey(importVo.getQuotaMeterUnitName())) {
            // 计量单位不存在
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_QUOTA_METER_UNIT_NOT_EXIST)));
        } else {
            inquiryProductQuotation.setMeterUnitName(importVo.getQuotaMeterUnitName());
        }
    }

    public BaseResult<Object> check(InqPurInquirySheet sheet, SecurityUserInfo user) {
        if (Objects.isNull(sheet)) {
            return BaseResult.ofFail(InqErrorCode.E92003);
        }
        inquiryAccessService.requireScope(sheet);
        if (Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92089);
        }
        if (sheet.getSheetStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92014);
        }
        List<InqInquiryPerson> participants = inqInquiryPersonService
                .purParticipants(CollUtil.toList(sheet.getInquiryId()));
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        if (user.isOrgGeneralManager()
                || participants.stream().anyMatch(item -> Objects.equals(item.getUserId(), user.getUserId())
                || CollUtil.contains(subUserIds, item.getUserId()))) {
            return BaseResult.ofSuccess();
        }
        List<InqPurInquiryDutyRelation> responsibleList = inqPurInquiryDutyRelationService.responsibleListByPurInquiryId(sheet.getInquiryId(), true);
        if (CollUtil.isEmpty(responsibleList)) {
            return BaseResult.ofFail(InqErrorCode.E92015);
        }
        if (responsibleList.stream().anyMatch(item -> Objects.equals(item.getUserId(), user.getUserId()))) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(InqErrorCode.E92015);
    }

    private static void quotationFieldCheck(Map<String, String> importMessageMap, InqPurInquiryQuotationImportExportListVo importVo, List<ImportResult> results) {
        if (CharSequenceUtil.isBlank(importVo.getSupplierName()) || CharSequenceUtil.isBlank(importVo.getSupplierName().trim())) {
            //供货商名称不能为空
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_SUPPLIER_NAME_EMPTY)));
        }
        // 数量不能为空
        if (CharSequenceUtil.isBlank(importVo.getPdNumberStr()) || CharSequenceUtil.isBlank(importVo.getPdNumberStr().trim())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PD_NUMBER_EMPTY)));
        }
        // 报价单位不能为空
        if (CharSequenceUtil.isBlank(importVo.getQuotaMeterUnitName()) || CharSequenceUtil.isBlank(importVo.getQuotaMeterUnitName().trim())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_QUOTA_METER_UNIT_EMPTY)));
        }
        // 供货商报价不能为空
        if (CharSequenceUtil.isBlank(importVo.getPurchaseGuidancePriceStr()) || CharSequenceUtil.isBlank(importVo.getPurchaseGuidancePriceStr().trim())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PURCHASE_GUIDANCE_PRICE_EMPTY)));
        }
        // 销售指导价不能为空
        if (CharSequenceUtil.isBlank(importVo.getSaleGuidancePriceStr()) || CharSequenceUtil.isBlank(importVo.getSaleGuidancePriceStr().trim())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_SALE_GUIDANCE_PRICE_EMPTY)));
        }
        // 报价有效期（天）不能为空
        if (CharSequenceUtil.isBlank(importVo.getQuotationValidityDateCountStr()) || CharSequenceUtil.isBlank(importVo.getQuotationValidityDateCountStr().trim())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_QUOTATION_VALIDITY_DATE_COUNT_EMPTY)));
        }
        // 交货周期（天）不能为空
        if (CharSequenceUtil.isBlank(importVo.getDeliveryCycleStr()) || CharSequenceUtil.isBlank(importVo.getDeliveryCycleStr().trim())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_DELIVERY_CYCLE_EMPTY)));
        }
        if (CharSequenceUtil.isBlank(importVo.getPurchaseQuoterName()) || CharSequenceUtil.isBlank(importVo.getPurchaseQuoterName().trim())) {
            //报价人不能为空
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_PURCHASE_QUOTER_NAME_EMPTY)));
        }
    }

    private List<InqPurInquiryQuotationImportExportListVo> queryCanQuotaPdAndQuotation(InqPurInquiryExportReq reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> seePdAndQuotationUserIds = new HashSet<>();
        Long inquiryId = reqVo.getInquiryId();
        //参与人
        List<InqInquiryPerson> participants = inqInquiryPersonService
                .purParticipants(CollUtil.toList(reqVo.getInquiryId()));
        Long userId = user.getUserId();
        //查询用户下级
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        // 用户权限控制:不是总经理、参与人或参与人的上级，则只能查看自己
        if (!user.isOrgGeneralManager()
                && participants.stream().noneMatch(item -> Objects.equals(item.getUserId(), userId)
                || subUserIds.contains(item.getUserId()))) {
            seePdAndQuotationUserIds.add(userId);
        }
        Set<Long> inquiryProductIds = inqPurInquiryProductSpuService.getBaseMapper()
                .queryInquiryProductByUserIds(seePdAndQuotationUserIds, inquiryId, user.getOrgId());
        if (CollUtil.isEmpty(inquiryProductIds)) {
            return new ArrayList<>();
        }
        Set<Long> exportIds;
        if (CollUtil.isEmpty(reqVo.getInquiryProductIds())) {
            exportIds = inquiryProductIds;
        } else {
            exportIds = CollUtil.intersectionDistinct(inquiryProductIds, reqVo.getInquiryProductIds());
        }
        if (CollUtil.isEmpty(exportIds)) {
            return new ArrayList<>();
        }
        List<InqPurInquiryQuotationImportExportListVo> inqPurInquiryQuotationImportExportListVos = inqPurInquiryProductSpuService.queryPdAndQuotation(
                exportIds, seePdAndQuotationUserIds, inquiryId, true);
        SysDecimalRespVo config = SystemConfigCache.getConfig(DecimalFormatUtil.AMOUNT_SETTING_KEY);
        inqPurInquiryQuotationImportExportListVos.forEach(item -> {
            if (Objects.nonNull(item.getPdNumber())) {
                item.setPdNumberStr(DecimalFormatUtil.setBigDecimalScale(item.getPdNumber(), config)
                        .stripTrailingZeros().toPlainString());
            }
            if (Objects.nonNull(item.getPurchaseGuidancePrice())) {
                item.setPurchaseGuidancePriceStr(DecimalFormatUtil.setBigDecimalScale(item.getPurchaseGuidancePrice(), config)
                        .stripTrailingZeros().toPlainString());
            }
            if (Objects.nonNull(item.getSaleGuidancePrice())) {
                item.setSaleGuidancePriceStr(DecimalFormatUtil.setBigDecimalScale(item.getSaleGuidancePrice(), config)
                        .stripTrailingZeros().toPlainString());
            }
            if (Objects.nonNull(item.getGrossMargin())) {
                item.setGrossMarginStr(item.getGrossMargin().setScale(2, RoundingMode.HALF_UP) + "%");
            }
            item.setQuotationValidityDateCountStr(Objects.nonNull(item.getQuotationValidity()) ?
                    String.valueOf(DateUtil.betweenDay(item.getQuotationValidity(), new Date(), false)) : StringUtils.EMPTY);
        });
        return inqPurInquiryQuotationImportExportListVos;
    }

    /**
     * 异步导入重新进入当前 Service 代理，先锁采购头再执行原导入流程。
     *
     * @param inquiryId 采购询价单主键
     * @param rows      锁外解析的导入数据
     * @param progress  导入进度
     * @param messages  当前语言导入文案
     */
    @InqAggregateWrite(purchase = "#p0")
    public void importLocked(Long inquiryId, List<InqPurInquiryQuotationImportExportListVo> rows,
                             ImportProcess progress, Map<String, String> messages) {
        // 1. 锁内重读并校验单据，避免异步解析期间单据状态或权限发生变化。
        InqPurInquirySheet sheet = inqPurInquirySheetService.getById(inquiryId);
        BaseResult<Object> check = check(sheet, SecurityUtil.getUser());
        if (!check.isSuccess()) {
            throw new ServiceException(check.errorCode(), check.getArgs());
        }
        // 2. 原导入逻辑仍在同一个事务内，外层进度仅在该代理提交后标记成功。
        log.info("开始锁内询价导入，inquiryId={}，rows={}", inquiryId, rows.size());
        doImport(sheet, rows, progress, SecurityUtil.getUser(), messages);
        log.info("询价导入业务完成，inquiryId={}", inquiryId);
    }

    public BaseResult<Object> exportPdQuotationList(InqPurInquiryExportReq req,
                                                    HttpServletResponse response) throws IOException {
        InqPurInquirySheet sheet = inqPurInquirySheetService.getById(req.getInquiryId());
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<Object> check = check(sheet, user);
        if (!check.isSuccess()) {
            return check;
        }
        ExcelUtil.setMetaDataAndFileName(response, "供货商报价表");
        List<InqPurInquiryQuotationImportExportListVo> records = queryCanQuotaPdAndQuotation(req);
        // 无信息 导出模板即可
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofFail(AdminErrorCode.NO_DATA_AVAILABLE_FOR_EXPORT);
        }
        log.info("inq pur quotation excelExport, records:{}", records);
        //模板
        org.springframework.core.io.Resource resource = new ClassPathResource("templates/inqPurQuotationTemplate.xlsx");
        ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                .withTemplate(resource.getInputStream())
                .excelType(ExcelTypeEnum.XLSX)
                .build();
        ExcelUtil.writeSheet(excelWriter, NumberConstants.ZERO, NumberConstants.ZERO, records);
        ExcelUtil.close(excelWriter, response);
        return BaseResult.ofSuccess();
    }

    /**
     * 锁外解析文件并提交异步任务，任务执行时重新校验单据和权限。
     *
     * @param inquiryId 采购询价单
     * @param file 导入文件
     * @return 导入进度
     * @throws IOException 文件读取失败
     */
    public BaseResult<ImportProcess> importQuotationList(Long inquiryId, MultipartFile file) throws IOException {
        InqPurInquirySheet sheet = inqPurInquirySheetService.getById(inquiryId);
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<Object> check = check(sheet, user);
        if (!check.isSuccess()) {
            return BaseResult.ofFail(check.getCode(), check.getMsg());
        }
        ImportProcess importProcess = importProgressService.start();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(InqPurInquiryQuotationImportExportListVo.class);
        importVo.setDataRowIndex(3);
        importVo.setHeadRowIndex(3);
        importVo.setFileName(file.getOriginalFilename());
        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());
        List<InqPurInquiryQuotationImportExportListVo> dataList = ExcelImportUtil.read(inputStream, importVo);
        importProcess.setProcessWithResult(10, Lists.newArrayList());
        importProgressService.setProgress(importProcess);
        // 加锁
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), "pur", inquiryId);
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Locale locale = UserLocaleContextHolder.getLocale();
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    UserLocaleContextHolder.setLocale(locale);
                    // 独立代理返回时事务已经提交，之后才能把外部进度标记为成功。
                    importExportServiceProxy.getObject().importLocked(inquiryId, dataList, importProcess, importMessageMap);
                    importProcess.setImportStatus(true);
                    importProcess.setProgress(100.0);
                    importProgressService.setProgress(importProcess);
                } catch (Exception e) {
                    log.error("采购询价单导入异常", e);
                    // 设置错误文件
                    if (importProcess.getImportResultList().stream().anyMatch(r -> Objects.nonNull(r.getRowNumber())
                            && ImportResult.containErrorResult(r.getResults()))) {
                        importProcess.setIsNeedErrorFile(Boolean.TRUE);
                        importProcess.setErrorExcelFileName(file.getOriginalFilename());
                        importProcess.setHeadRowIndex(2);
                        importProgressService.setProgress(importProcess);
                        try {
                            excelExportUtil.writeErrorExcel1(15, importProcess, bos.toByteArray(), user.getTenantId(), user.getOrgId());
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
        } else {
            //没有拿到锁就返回
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 在统一聚合事务中执行已解析的整批报价，禁止直接调用绕过头锁。
     *
     * @param sheet            锁后采购头
     * @param dataList         导入数据
     * @param importProcess    进度记录
     * @param user             工作线程用户
     * @param importMessageMap 本次语言文案
     */
    public void doImport(InqPurInquirySheet sheet,
                          List<InqPurInquiryQuotationImportExportListVo> dataList,
                          ImportProcess importProcess,
                          SecurityUserInfo user,
                         Map<String, String> importMessageMap) {
        if (legacyWriteTransactionService.current() == null) {
            throw new IllegalStateException("Inquiry import requires the aggregate write boundary");
        }
        List<ImportValidatorResult> irList = new ArrayList<>();
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));
        InqPurInquiryQuotationImportTempVo tempVo = new InqPurInquiryQuotationImportTempVo();
        checkAndBuildDataHandler(dataList, irList, importMessageMap, user, sheet, importProcess, tempVo);
        checkContainErrorResult(importProcess, irList, importMessageMap);
        importProcess.setProcessWithResult(40, irList);
        importProgressService.setProgress(importProcess);
        //未建档产品更新
        Map<Long, InqSaleInquiryProductSpu> productMap = tempVo.getProductMap();
        if (MapUtil.isNotEmpty(productMap)) {
            inqPurInquiryProductSpuService.getBaseMapper().updateInfoColumnsBatch(productMap);
        }
        importProcess.setProcessWithResult(50, irList);
        importProgressService.setProgress(importProcess);
        //报价信息新增
        List<InqPurInquiryProductQuotation> quotationList = tempVo.getAddQuotationList();
        if (CollUtil.isNotEmpty(quotationList)) {
            inqPurInquiryProductQuotationService.saveBatch(quotationList);
        }
        //报价信息更新
        List<InqPurInquiryProductQuotation> updateQuotationList = tempVo.getEditQuotationList();
        if (CollUtil.isNotEmpty(updateQuotationList)) {
            inqPurInquiryProductQuotationService.getBaseMapper().updateInfoColumnsBatch(updateQuotationList);
        }
        importProcess.setProcessWithResult(60, irList);
        importProgressService.setProgress(importProcess);
        //阶梯价/包装信息：以产品档案为准（读取侧直接查pd_price_sku/pd_package），导入不再回填报价单本地表
        importProcess.setProcessWithResult(70, irList);
        importProgressService.setProgress(importProcess);
        //历史报价信息新增
        // 历史由聚合最终态统一批量保存。
        importProcess.setProcessWithResult(80, irList);
        importProgressService.setProgress(importProcess);
        //新报价聊天消息发送
        List<String> addMessagePdNames = tempVo.getAddMessagePdNames();
        if (CollUtil.isNotEmpty(addMessagePdNames)) {
            // 1. 去重并拼接产品名称
            List<String> list = addMessagePdNames.stream().distinct().collect(Collectors.toList());
            String productNames = CollUtil.join(list, StrPool.COMMA);

            // 2. 定义最大字符长度（200），处理超长场景
            int maxLength = NumberConstants.TWO_HUNDRED;
            if (productNames.length() > maxLength) {
                // 找到前200字符范围内最后一个逗号的位置（保证截取的是完整产品名）
                int lastCommaIndex = productNames.lastIndexOf(StrPool.COMMA, maxLength);
                if (lastCommaIndex != -1) {
                    // 截取到最后一个完整产品名的位置，拼接省略号
                    productNames = productNames.substring(0, lastCommaIndex) + "...";
                } else {
                    // 极端情况：第一个产品名就超过200字符（前200字符无逗号）
                    productNames = productNames.substring(0, maxLength) + "...";
                }
            }
            inqChatGroupMessageService.sendSaleInquiryChatMessage(sheet, user.getOriginalUser(),
                    productNames, InqChatGroupMessageService.QUOTATION_CHAT_MESSAGE);

        }
        importProcess.setProcessWithResult(90, irList);
        importProgressService.setProgress(importProcess);

        // 增加日志
        addImportLog(sheet, dataList, user);
        importProcess.setProcessWithResult(95, irList);
        importProgressService.setProgress(importProcess);
    }

    private Map<String, Long> getUserMap(SecurityUserInfo user) {
        SysUserReqVo reqVo = new SysUserReqVo();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserStatus(EnableDisableEnum.ENABLE.getValue());
        List<SysUserListVo> users = sysUserQueryService.selectUserList(reqVo);
        Map<String, Long> userMap = new HashMap<>();
        if (CollUtil.isNotEmpty(users)) {
            userMap.putAll(users.stream().collect(Collectors.toMap(SysUserListVo::getRealName, SysUserListVo::getUserId, (k, v) -> k)));
        }
        return userMap;
    }

    private void checkAndBuildDataHandler(List<InqPurInquiryQuotationImportExportListVo> dataList,
                                          List<ImportValidatorResult> irList,
                                          Map<String, String> importMessageMap,
                                          SecurityUserInfo user,
                                          InqPurInquirySheet sheet,
                                          ImportProcess importProcess,
                                          InqPurInquiryQuotationImportTempVo tempVo) {
        if (CollUtil.isEmpty(dataList)) {
            ImportValidatorResult result = ImportValidatorResult.error(importMessageMap.get(ImportConstants.IMPORT_FAILED_NO_DATA));
            irList.add(result);
            importProcess.setImportResultList(irList);
            throw new ServiceException(CustomerErrorCode.E26711);
        }
        InqPurInquiryExportReq reqVo = new InqPurInquiryExportReq();
        Long userId = user.getUserId();
        reqVo.setInquiryId(sheet.getInquiryId());
        boolean isAllAuth = isIsAllAuth(user, reqVo, userId);
        List<InqPurInquiryQuotationImportExportListVo> pdAndQuotation = inqPurInquiryProductSpuService
                .queryPdAndQuotation(null, null, sheet.getInquiryId(), true);
        if (CollUtil.isEmpty(pdAndQuotation)) {
            //询价单产品已全部删除！
            ImportValidatorResult result = ImportValidatorResult.error(importMessageMap.get(ImportConstants.INQUIRY_PRODUCT_ALL_DELETED));
            irList.add(result);
            return;
        }
        Map<Long, List<InqPurInquiryQuotationImportExportListVo>> pdAndQuotationMap = pdAndQuotation.stream()
                .collect(Collectors.groupingBy(InqPurInquiryQuotationImportExportListVo::getInquiryProductId));
        Map<String, InqPurInquiryQuotationImportExportListVo> supplierQuotationMap = pdAndQuotation.stream()
                .filter(i -> Objects.nonNull(i.getSupplierId()))
                .collect(Collectors.toMap(i -> i.getInquiryProductId() + i.getSupplierName(), i -> i));
        Map<String, List<InqPurInquiryQuotationImportExportListVo>> importQuotationMap = dataList.stream()
                .filter(i -> CharSequenceUtil.isNotBlank(i.getSupplierName()))
                .collect(Collectors.groupingBy(i -> i.getInquiryProductIdStr() + i.getSupplierName()));
        Map<Long, List<InqPurInquiryDutyRelation>> responsibledMap = inqPurInquiryDutyRelationService.responsibleMap(pdAndQuotationMap.keySet().stream().toList());
        List<BpSupplierArchivesBase> supplierArchivesBases = bpSupplierArchivesService.listSupplierArchivesByNames(user.getOrgId(),
                dataList.stream().map(InqPurInquiryQuotationImportExportListVo::getSupplierName).filter(CharSequenceUtil::isNotEmpty).distinct().toList());
        Map<String, BpSupplierArchivesBase> supplierArchivesBaseMap = supplierArchivesBases
                .stream().collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierName, Function.identity(), (oldValue, newValue) -> {
                    if (Objects.equals(oldValue.getSupplierType(), SupplierTypeEnum.MANUFACTURER.getType())) {
                        return oldValue;
                    }
                    return oldValue;
                }));
        List<PdSkuRespVo> skuInfoByPdIds = pdInfoSkuService.getSkuInfoByPdIds(pdAndQuotation.stream().map(InqPurInquiryQuotationImportExportListVo::getPdId).distinct().toList());
        Map<String, PdSkuRespVo> skuInfoByPdIdsMap = skuInfoByPdIds.stream()
                .collect(Collectors.toMap(p -> p.getPdId() + p.getSupplierName(),
                        Function.identity(),
                        (oldValue, newValue) -> {
                            if (oldValue.getCreateTime().before(newValue.getCreateTime())) {
                                return oldValue;
                            }
                            return newValue;
                        }));
        Map<String, SysMeteringUnitPageVo> unitMap = sysMeteringUnitService.getUnitMap();
        Map<String, Long> userIdNameMap = getUserMap(user);
        SysDecimalRespVo config = SystemConfigCache.getConfig(DecimalFormatUtil.AMOUNT_SETTING_KEY);
        Date now = new Date();
        double process = 20;
        importProcess.setProcessWithResult(process, irList);
        importProgressService.setProgress(importProcess);
        double div = NumberUtil.div(20, dataList.size(), 5, RoundingMode.HALF_UP);
        for (InqPurInquiryQuotationImportExportListVo importVo : dataList) {
            Integer rowIndex = importVo.getRowIndex();
            // 导入返回信息
            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            importValidatorResult.setRowNumber(rowIndex);
            // 返回的错误信息集合
            List<ImportResult> results = new LinkedList<>();
            //长度校验
            List<ImportResult> validate = validateSingle(importVo, importMessageMap);
            if (CollUtil.isNotEmpty(validate)) {
                results.addAll(validate);
            }
            Object id = BeanUtil.getProperty(importVo, "inquiryProductIdStr");
            if (StrUtil.isBlankIfStr(id)) {
                // 询价产品ID为空
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.INQUIRY_PRODUCT_ID_EMPTY)));
            } else if (!NumberUtil.isLong(id.toString())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.IMPORT_ID_ERROR)));
            }
            if (ImportResult.containErrorResult(results)) {
                importValidatorResult.setResults(results);
                irList.add(importValidatorResult);
                continue;
            }
            //当前ID删除 不存在  无权限  已失效
            //○ 导入失败，红色文字拦截：
            // ID在系统中不存在提示：录入的 ID 有误
            long inquiryProductId = Long.parseLong(id.toString());
            List<InqPurInquiryQuotationImportExportListVo> tablePdQuotations = pdAndQuotationMap.getOrDefault(inquiryProductId, new ArrayList<>());
            checkQuotationAuth(importMessageMap, pdAndQuotationMap, inquiryProductId, results, isAllAuth, responsibledMap, user);
            if (ImportResult.containErrorResult(results)) {
                importValidatorResult.setResults(results);
                irList.add(importValidatorResult);
                continue;
            }
            InqPurInquiryQuotationImportExportListVo tablePd = tablePdQuotations.get(0);
            InqSaleInquiryProductSpu inquiryProduct = getProductSpu(importMessageMap, tempVo, importVo, inquiryProductId, tablePd, results, unitMap);
            //● 有ID，必填项全为空或部分为空
            //    ○ 导入失败，红色文字拦截：#供货商名称# 不能为空
            //   供货商名称不能为空
            quotationFieldCheck(importMessageMap, importVo, results);
            InqPurInquiryProductQuotation inquiryProductQuotation = new InqPurInquiryProductQuotation();
            inquiryProductQuotation.setPdInfoId(inquiryProductId);
            inquiryProductQuotation.setSpuPdType(PdSpuSkuEnum.SPU.getType());
            inquiryProductQuotation.setInquiryId(sheet.getInquiryId());
            String key = importVo.getInquiryProductIdStr() + importVo.getSupplierName();
            SupplierCheckParamVo checkParam = new SupplierCheckParamVo(importMessageMap, isAllAuth,
                    tempVo, importVo, tablePd, inquiryProduct, supplierArchivesBaseMap,
                    supplierQuotationMap, importQuotationMap.getOrDefault(key, new ArrayList<>()), skuInfoByPdIdsMap, results, inquiryProductQuotation
            );
            Long purchaseQuoterId = userIdNameMap.get(importVo.getPurchaseQuoterName());
            boolean isSync = supplierCheckAndIsSync(checkParam,
                    user, purchaseQuoterId);
            // 数量单位处理
            pdNumberAndUnit(importMessageMap, importVo, inquiryProductQuotation, results, unitMap);
            // 采购、销售指导价处理
            guidancePrice(importMessageMap, importVo, inquiryProductQuotation, results, config);
            //报价有效期和交货周期处理
            validityDateAndDeliveryCycle(importMessageMap, importVo, inquiryProductQuotation, now, results);
            inquiryProductQuotation.setPurchaseRemark(importVo.getPurchaseRemark());
            inquiryProductQuotation.setFactoryProductNo(importVo.getFactoryProductNo());
            if (Objects.nonNull(inquiryProductQuotation.getId())) {
                tempVo.getEditQuotationList().add(inquiryProductQuotation);
            } else {
                inquiryProductQuotation.setId(IdWorker.getId());
                inquiryProductQuotation.setOrgId(user.getOrgId());
                tempVo.getAddQuotationList().add(inquiryProductQuotation);
            }
            if (isSync) {
                tempVo.getSyncLadderAndPackageQuotationIds().add(inquiryProductQuotation.getId());
            }
            if (CollUtil.isNotEmpty(results)) {
                importValidatorResult.setResults(results);
                irList.add(importValidatorResult);
            }
            process = process + div;
            importProcess.setProcessWithResult(process < 40 ? BigDecimal.valueOf(process).intValue() : 40, irList);
            importProgressService.setProgress(importProcess);
        }
    }

    /**
     * 单条询价导入VO - 字段长度校验
     *
     * @param vo Excel解析后的单条VO（含EasyExcel自动赋值的rowIndex）
     * @return 校验结果（含行号、错误信息）
     */
    public List<ImportResult> validateSingle(InqPurInquiryQuotationImportExportListVo vo, Map<String, String> importMessageMap) {
        List<ImportResult> results = new ArrayList<>();
        // 1. 产品名称（限50）
        if (CharSequenceUtil.length(vo.getPdCnName()) > 50) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.PD_CN_NAME_LENGTH_ERROR_FIFTY)));
        }
        // 2. 产品型号（限255）
        if (CharSequenceUtil.length(vo.getPdCnModel()) > 255) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.PD_CN_MODEL_LENGTH_ERROR_TWO_FIVE_FIVE)));
        }
        // 3. 产品规格（限3000）
        if (CharSequenceUtil.length(vo.getSpecsCnName()) > 3000) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.SPECS_CN_NAME_LENGTH_ERROR_THREE_THOUSAND)));
        }
        // 4. 计量单位（限15）
        if (CharSequenceUtil.length(vo.getMeterUnitName()) > 15) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.METER_UNIT_NAME_LENGTH_ERROR_FIFTEEN)));
        }
        // 5. 工厂货号（限50）
        if (CharSequenceUtil.length(vo.getFactoryProductNo()) > 50) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.FACTORY_PRODUCT_NO_LENGTH_ERROR_FIFTY)));
        }
        // 6. 供货商名称（限100）
        if (CharSequenceUtil.length(vo.getSupplierName()) > 100) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_NAME_LENGTH_ERROR_ONE_HUNDRED)));
        }
        // 7. 产品数量（限20）
        if (CharSequenceUtil.length(vo.getPdNumberStr()) > 20) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.PD_NUMBER_STR_LENGTH_ERROR_TWENTY)));
        }
        // 8. 报价单位（限15，同计量单位）
        if (CharSequenceUtil.length(vo.getQuotaMeterUnitName()) > 15) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.METER_UNIT_NAME_LENGTH_ERROR_FIFTEEN)));
        }
        // 9. 供货商报价（限50）
        if (CharSequenceUtil.length(vo.getPurchaseGuidancePriceStr()) > 50) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.PURCHASE_GUIDANCE_PRICE_STR_LENGTH_ERROR_FIFTY)));
        }
        // 10. 销售指导价（限50）
        if (CharSequenceUtil.length(vo.getSaleGuidancePriceStr()) > 50) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.SALE_GUIDANCE_PRICE_STR_LENGTH_ERROR_FIFTY)));
        }
        // 11. 报价有效期（天）（限8）
        if (CharSequenceUtil.length(vo.getQuotationValidityDateCountStr()) > 8) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.QUOTATION_VALIDITY_DATE_COUNT_STR_LENGTH_ERROR_EIGHT)));
        }
        // 12. 交货周期（天）（限8）
        if (CharSequenceUtil.length(vo.getDeliveryCycleStr()) > 8) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.DELIVERY_CYCLE_STR_LENGTH_ERROR_EIGHT)));
        }
        // 13. 采购备注（限300）
        if (CharSequenceUtil.length(vo.getPurchaseRemark()) > 300) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.PURCHASE_REMARK_LENGTH_ERROR_THREE_HUNDRED)));
        }

        return results;

    }

    private boolean isIsAllAuth(SecurityUserInfo user, InqPurInquiryExportReq reqVo, Long userId) {
        boolean isAllAuth = true;
        //参与人
        List<InqInquiryPerson> participants = inqInquiryPersonService
                .purParticipants(CollUtil.toList(reqVo.getInquiryId()));
        //查询用户下级
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        // 用户权限控制:不是总经理、参与人或参与人的上级，则只能查看自己
        if (!user.isOrgGeneralManager()
                && participants.stream().noneMatch(item -> Objects.equals(item.getUserId(), userId)
                || subUserIds.contains(item.getUserId()))) {
            isAllAuth = false;
        }
        return isAllAuth;
    }

    private void checkContainErrorResult(ImportProcess importProcess, List<ImportValidatorResult> irList, Map<String, String> importMessageMap) {
        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResultList = irList.stream()
                    .filter(i -> ImportResultTypeEnum.ERROR.getValue().equals(i.getState()) && Objects.nonNull(i.getRowNumber()))
                    .toList();
            if (CollUtil.isNotEmpty(validatorResultList)) {
                irList.add(ImportValidatorResult.error(importMessageMap.get(ImportConstants.IMPORT_DATA_FAILED), validatorResultList.size()));
                importProcess.setImportResultList(irList);
                importProgressService.setProgress(importProcess);
            }
            throw new ServiceException(CustomerErrorCode.E26711);
        }
    }

    /**
     * 采购询价单增加导入日志
     *
     * @param sheet    采购询价单
     * @param dataList 导入数据
     * @param user     用户信息
     */
    private void addImportLog(InqPurInquirySheet sheet, List<InqPurInquiryQuotationImportExportListVo> dataList, SecurityUserInfo user) {
        if (CollUtil.isEmpty(dataList)) {
            return;
        }
        // 手动记录操作日志（使用动态参数）
        String actionTitle = "action.InqPurInquiryProductQuotation.import";
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(sheet.getInquiryId());
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName());
        changeLog.setActionType(FieldChangeActionType.IMPORT.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.setActionTitleParams(dataList.size() + "");
        fieldChangeLogService.recordOperationLog(SimpleUserInfo.from(user.getOriginalUser()), changeLog);
    }
}
