package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.dao.BizTodoInquiryProductMapper;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.BizSaleInquirySheet;
import com.huake.erp.business.entity.BizTodoInquiryPurPrepared;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.business.enums.sale.BizInquiryQuotationStatusEnum;
import com.huake.erp.business.service.purchase.BizPurInquiryProductService;
import com.huake.erp.business.service.purchase.BizPurInquirySheetService;
import com.huake.erp.business.vo.req.BizTodoInquiryAllotReqVo;
import com.huake.erp.business.vo.req.BizTodoInquiryJoinReqVo;
import com.huake.erp.business.vo.req.BizTodoInquiryProductReqVO;
import com.huake.erp.business.vo.resp.BizGeneratePurInquiryVo;
import com.huake.erp.business.vo.resp.BizTodoInquiryProductPageVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 待询价产品服务层
 *
 * @author lwk
 * @version 1.0
 * @since 2025-07-09
 */
@Slf4j
@Service
public class BizTodoInquiryProductService {
    @Resource
    private BizPurInquirySheetService purInquirySheetService;
    @Resource
    private BizPurInquiryProductService purInquiryProductService;
    @Resource
    private BizTodoInquiryProductMapper todoInquiryProductMapper;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private BizSaleInquiryProductService bizSaleInquiryProductService;
    @Resource
    private BizTodoInquiryPurPreparedService bizTodoInquiryPurPreparedService;
    @Resource
    private BizSaleInquirySheetService bizSaleInquirySheetService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 分页查询待询价产品列表
     *
     * @param reqVo 查询参数包装类
     * @return 待询价产品列表
     */
    public BaseResult<Page<BizTodoInquiryProductPageVo>> findList(BizTodoInquiryProductReqVO reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setReqVo(reqVo, user);
        List<BizTodoInquiryProductPageVo> records = todoInquiryProductMapper.findList(reqVo);
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(new Page<>());
        }

        // 获取产品缩略图
        List<Long> pdIds = records.stream().map(BizTodoInquiryProductPageVo::getPdId).filter(Objects::nonNull).toList();
        Map<Long, String> longStringMap = imgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        // 获取未建档产品图片
        List<Long> tempFileObjIds = records.stream().map(BizTodoInquiryProductPageVo::getTempFileObjId).filter(Objects::nonNull).toList();
        List<BizFileResp> bizFileResps = fileRelatedSearchService.queryFileRespByObj(tempFileObjIds,
                FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType());
        Map<Long, BizFileResp> fileRespMap = bizFileResps.stream()
                .collect(Collectors.toMap(BizFileResp::getObjId, Function.identity(), (v1, v2) -> v1));
        // 所有采购询价人关联信息
        List<Long> saleInquiryProductIds = records.stream().map(BizTodoInquiryProductPageVo::getId).filter(Objects::nonNull).toList();
        List<BizTodoInquiryPurPrepared> todoInquiryPurPrepareds = bizTodoInquiryPurPreparedService.listBySaleInquiryProductIds(saleInquiryProductIds);
        Map<Long, List<BizTodoInquiryPurPrepared>> purPreparedMap = todoInquiryPurPrepareds.stream()
                .collect(Collectors.groupingBy(BizTodoInquiryPurPrepared::getSaleInquiryProductId));

        records.forEach(i -> {
            // 设置产品图片
            if (Objects.nonNull(i.getPdId()) && longStringMap.containsKey(i.getPdId())) {
                i.setPdMainPath(longStringMap.get(i.getPdId()));
            }
            if (Objects.nonNull(i.getTempFileObjId()) && fileRespMap.containsKey(i.getTempFileObjId())) {
                i.setPdMainPath(fileRespMap.get(i.getTempFileObjId()).getFilePath());
            }
            // 设置采购询价人
            if (Objects.nonNull(i.getId()) && purPreparedMap.containsKey(i.getId())) {
                List<BizTodoInquiryPurPrepared> purPrepareds = purPreparedMap.get(i.getId());
                List<String> preparedNames = purPrepareds.stream().map(BizTodoInquiryPurPrepared::getPreparedName)
                        .filter(CharSequenceUtil::isNotBlank).toList();
                i.setPurPreparedName(String.join(",", preparedNames));
            }
        });

        List<BizTodoInquiryProductPageVo> newRecords = new ArrayList<>();
        Map<Long, List<BizTodoInquiryProductPageVo>> collect = records.stream().collect(Collectors.groupingBy(BizTodoInquiryProductPageVo::getInquiryId));
        Integer sortMark = reqVo.getSortMark();
        collect.forEach((k, v) -> {
            if (CollUtil.isEmpty(v)) {
                return;
            }
            BizTodoInquiryProductPageVo newBizTodoInquiryProductPageVo = new BizTodoInquiryProductPageVo();

            if (sortMark == 1) {
                v = v.stream().sorted(Comparator.comparing(BizTodoInquiryProductPageVo::getCreateTime).reversed()
                        .thenComparing(Comparator.comparing(BizTodoInquiryProductPageVo::getId).reversed())).toList();
            } else {
                v = v.stream().sorted(Comparator.comparing(BizTodoInquiryProductPageVo::getCreateTime)
                        .thenComparing(BizTodoInquiryProductPageVo::getId)).toList();
            }
            BizTodoInquiryProductPageVo vo = v.get(0);
            newBizTodoInquiryProductPageVo.setInquiryId(vo.getInquiryId());
            newBizTodoInquiryProductPageVo.setSheetCode(vo.getSheetCode());
            newBizTodoInquiryProductPageVo.setPreparedBy(vo.getPreparedBy());
            newBizTodoInquiryProductPageVo.setPreparedName(vo.getPreparedName());
            newBizTodoInquiryProductPageVo.setDeptId(vo.getDeptId());
            newBizTodoInquiryProductPageVo.setDeptName(vo.getDeptName());
            BigDecimal reduce = v.stream().filter(i -> CharSequenceUtil.isNotBlank(i.getPdNumber()))
                    .map(i -> new BigDecimal(i.getPdNumber())).reduce(BigDecimal.ZERO, BigDecimal::add);
            newBizTodoInquiryProductPageVo.setInquiryNumber(reduce.toString());
            newBizTodoInquiryProductPageVo.setCreateTime(vo.getCreateTime());
            newBizTodoInquiryProductPageVo.setProducts(v);
            newRecords.add(newBizTodoInquiryProductPageVo);
        });

        List<BizTodoInquiryProductPageVo> result;
        if (sortMark == 1) {
            result = newRecords.stream().sorted(Comparator.comparing(BizTodoInquiryProductPageVo::getCreateTime).reversed()).toList();
        } else {
            result = newRecords.stream().sorted(Comparator.comparing(BizTodoInquiryProductPageVo::getCreateTime)).toList();
        }

        Page<BizTodoInquiryProductPageVo> page = PageUtil.getPage(result, reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(page);
    }

    public List<DownListVo> funnelPrepared(BizTodoInquiryProductReqVO reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setReqVo(reqVo, user);
        List<DownListVo> enquirers = todoInquiryProductMapper.funnelPrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(enquirers)) {
            enquirers.forEach(i -> {
                if (CommonConstants.SYSTEM_BY.equals(i.getId())) {
                    i.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return enquirers;
    }

    public List<DownListVo> funnelDept(BizTodoInquiryProductReqVO reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setReqVo(reqVo, user);
        List<DownListVo> downListVos = todoInquiryProductMapper.funnelDept(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(downListVos) && downListVos.contains(null)) {
            List<DownListVo> result = new ArrayList<>();
            result.add(new DownListVo(0L, i18nConverter.convertConstant(NullDefaultConstants.NULL, locale)));
            List<DownListVo> collect = downListVos.stream().filter(Objects::nonNull).toList();
            result.addAll(collect);
            return result;
        }
        return downListVos;
    }

    public void setReqVo(BizTodoInquiryProductReqVO reqVo, SecurityUserInfo user) {
        if (!user.isOrgGeneralManager()) {
            // 获取当前登录人的所有下级
            Set<Long> authIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
            authIds.add(user.getUserId());
            reqVo.setAuthUserIds(authIds);
        }
        reqVo.setUserId(user.getUserId());
        reqVo.setOrgId(user.getOrgId());

        if (CollUtil.isNotEmpty(reqVo.getDeptIds()) && reqVo.getDeptIds().contains(NumberConstants.LONG_ZERO)) {
            reqVo.setDeptIsNull(Boolean.TRUE);
        }
    }

    /**
     * 待询价产品-分配
     *
     * @param reqVo 待询产品分配参数
     * @return {@link BaseResult }<{@link Boolean }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> allot(BizTodoInquiryAllotReqVo reqVo) {
        List<Long> ids = reqVo.getIds();
        // 校验是否已生成采购询价单
        List<BizSaleInquiryProduct> bizSaleInquiryProducts = bizSaleInquiryProductService.listByIds(ids);
        bizSaleInquiryProducts.forEach(i -> {
            if (Boolean.TRUE.equals(i.getIsGeneratePurInquiry())) {
                throw new ServiceException(BusinessCenterErrorCode.E39437);
            }
        });

        SecurityUserInfo user = SecurityUtil.getUser();

        // 更新销售询价单询价产品的分配状态
        bizSaleInquiryProductService.update(new LambdaUpdateWrapper<BizSaleInquiryProduct>()
                .set(BizSaleInquiryProduct::getIsAllot, true)
                .in(BizSaleInquiryProduct::getId, ids));

        // 删除原采购询价人
        bizTodoInquiryPurPreparedService.deleteBySaleInquiryProductIds(ids);
        // 新增新分配的采购询价人
        Long allotBy = reqVo.getAllotBy();
        List<BizTodoInquiryPurPrepared> todoInquiryPurPrepareds = new ArrayList<>();
        ids.forEach(i -> {
            BizTodoInquiryPurPrepared todoInquiryPurPrepared = new BizTodoInquiryPurPrepared();
            todoInquiryPurPrepared.setPreparedBy(allotBy);
            todoInquiryPurPrepared.setSaleInquiryProductId(i);
            todoInquiryPurPrepared.setTenantId(user.getTenantId());
            todoInquiryPurPrepareds.add(todoInquiryPurPrepared);
        });
        bizTodoInquiryPurPreparedService.saveBatch(todoInquiryPurPrepareds);

        // 发送消息
        List<Long> saleInquiryIds = bizSaleInquiryProducts.stream().map(BizSaleInquiryProduct::getInquiryId).filter(Objects::nonNull).toList();
        List<BizSaleInquirySheet> bizSaleInquirySheets = bizSaleInquirySheetService.listByIds(saleInquiryIds);
        if (CollUtil.isNotEmpty(bizSaleInquirySheets)) {
            bizSaleInquirySheets.forEach(i -> {
                MessagePushParam messagePushParam = new MessagePushParam();
                messagePushParam.setToIds(Collections.singleton(allotBy));
                messagePushParam.setOrgId(i.getOrgId());
                messagePushParam.setTenantId(i.getTenantId());
                MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{i.getSheetCode()});
                messagePushParam.setBodyParam(bodyParam);
                messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(i.getInquiryId(), BizSourceBillTypeEnum.SALES_INQUIRY_SHEET, i.getSheetCode(), i.getCreateBy()));
                MessagePushUtil.asyncPushMessage(MessageKeyEnum.TODO_INQUIRY_PRODUCT_ALLOT_PUR_PREPARED_MSG, messagePushParam);
            });
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 选单加入
     *
     * @param reqVo 销售询价单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> join(BizTodoInquiryJoinReqVo reqVo) {
        List<Long> ids = reqVo.getIds();
        // 查询待询价产品
        List<BizSaleInquiryProduct> bizSaleInquiryProducts = bizSaleInquiryProductService.queryByIds(ids);
        // 校验是否已生成采购询价单
        if (checkGenPurInquiry(bizSaleInquiryProducts)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_INQUIRY_PRODUCT_NOT_EXIST);
        }

        // 查询采购询价单
        Long purInquiryId = reqVo.getPurInquiryId();
        BizPurInquirySheet purInquirySheet = purInquirySheetService.getBizPurInquirySheetById(purInquiryId);

        // 采购询价单产品加入询价产品
        List<BizPurInquiryProductSpu> productList = bizSaleInquiryProducts.stream().map(r -> {
            BizPurInquiryProductSpu purInquiryProductSpu = new BizPurInquiryProductSpu();
            BeanUtil.copyProperties(r, purInquiryProductSpu);
            purInquiryProductSpu.setInquiryId(purInquiryId);
            purInquiryProductSpu.setSaleInquiryId(r.getInquiryId());
            purInquiryProductSpu.setSaleInquiryCode(r.getInquiryCode());
            purInquiryProductSpu.setSaleInquiryProductId(r.getId());
            return purInquiryProductSpu;
        }).collect(Collectors.toList());
        purInquiryProductService.insertInquiryProductBatch(purInquirySheet, productList, false);
        // 更新采购询价单报价状态
        if (purInquirySheet.getQuotationStatus().equals(BizInquiryQuotationStatusEnum.ALL_QUOTATION.getValue())) {
            purInquirySheetService.update(new LambdaUpdateWrapper<BizPurInquirySheet>()
                    .set(BizPurInquirySheet::getQuotationStatus, BizInquiryQuotationStatusEnum.PARTIAL_QUOTATION.getValue())
                    .eq(BizPurInquirySheet::getInquiryId, purInquiryId));
        }

        bizSaleInquiryProductService.update(new LambdaUpdateWrapper<BizSaleInquiryProduct>()
                .set(BizSaleInquiryProduct::getIsGeneratePurInquiry, true)
                .in(BizSaleInquiryProduct::getId, ids));
        return BaseResult.ofSuccess();
    }

    /**
     * 校验是否已经生成采购询价单
     *
     * @param ids 询价单id
     * @return boolean
     */
    public BaseResult<Boolean> checkGenPurInquiryByIds(List<Long> ids) {
        List<BizSaleInquiryProduct> bizSaleInquiryProducts = bizSaleInquiryProductService.listByIds(ids);
        if (checkGenPurInquiry(bizSaleInquiryProducts)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_INQUIRY_PRODUCT_NOT_EXIST);
        }
        return BaseResult.ofSuccess();
    }

    public boolean checkGenPurInquiry(List<BizSaleInquiryProduct> bizSaleInquiryProducts) {
        if (CollUtil.isEmpty(bizSaleInquiryProducts)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_INQUIRY_PRODUCT_NOT_EXIST);
        }
        return bizSaleInquiryProducts.stream().anyMatch(i -> Boolean.TRUE.equals(i.getIsGeneratePurInquiry()));
    }

//    /**
//     * 校验产品的采购询价人是否同一人
//     *
//     * @param bizInquiryResults 待询价产品
//     * @return boolean   是否同一人
//     */
//    public boolean checkPurInquiryBy(List<BizInquiryResult> bizInquiryResults) {
//        if (CollUtil.isEmpty(bizInquiryResults)) {
//            throw new ServiceException(BusinessCenterErrorCode.BIZ_INQUIRY_PRODUCT_NOT_EXIST);
//        }
//        Set<Long> nonNullPurPreparedBys = bizInquiryResults.stream()
//                .map(BizInquiryResult::getPurPreparedBy)
//                .filter(Objects::nonNull)
//                .collect(Collectors.toSet());
//        return CollUtil.isEmpty(nonNullPurPreparedBys) || nonNullPurPreparedBys.size() == NumberConstants.ONE;
//    }

    /**
     * 生成采购询价单组装数据
     *
     * @param ids 待询价产品主键id
     * @return 是否成功
     */
    public BaseResult<BizGeneratePurInquiryVo> generatePurInquiry(List<Long> ids) {
        List<BizSaleInquiryProduct> bizSaleInquiryProducts = bizSaleInquiryProductService.queryByIds(ids);
        bizSaleInquiryProducts.forEach(i -> {
            if (Boolean.TRUE.equals(i.getIsGeneratePurInquiry())) {
                throw new ServiceException(BusinessCenterErrorCode.E39437);
            }
        });

        // 获取未建档询价产品对应的产品图片
        List<Long> tempFileIds = bizSaleInquiryProducts.stream().map(BizSaleInquiryProduct::getTempFileObjId).filter(Objects::nonNull).toList();
        List<BizFileResp> bizFileResps = fileRelatedSearchService.queryFileRespByObj(tempFileIds,
                FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType());
        Map<Long, BizFileResp> fileRespMap = bizFileResps.stream()
                .collect(Collectors.toMap(BizFileResp::getObjId, Function.identity(), (v1, v2) -> v1));

        // 获取已建档产品图片
        List<Long> pdIds = bizSaleInquiryProducts.stream().map(BizSaleInquiryProduct::getPdId).filter(Objects::nonNull).toList();
        // 获取产品缩略图
        Map<Long, String> longStringMap = imgAlbumRelationService.selectPdMainImgPathMap(pdIds);

        // 查询采购询价单
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BizGeneratePurInquiryVo generatePurInquiryVo = new BizGeneratePurInquiryVo();
        generatePurInquiryVo.setId(IdWorker.getId());
        generatePurInquiryVo.setPreparedBy(user.getUserId());
        generatePurInquiryVo.setPreparedName(user.getRealName());
        List<BizPurInquiryProductSpu> productSpuList = bizSaleInquiryProducts.stream().map(r -> {
            BizPurInquiryProductSpu purInquiryProductSpu = new BizPurInquiryProductSpu();
            BeanUtil.copyProperties(r, purInquiryProductSpu, "id", "tenantId", "inquiryId");
            purInquiryProductSpu.setSaleInquiryId(r.getInquiryId());
            purInquiryProductSpu.setSaleInquiryCode(r.getInquiryCode());
            purInquiryProductSpu.setSaleInquiryProductId(r.getId());
            purInquiryProductSpu.setTempFileObjId(r.getTempFileObjId());
            if (Objects.nonNull(r.getPdId())) {
                purInquiryProductSpu.setFilePath(longStringMap.getOrDefault(r.getPdId(), null));
            } else {
                if (fileRespMap.containsKey(r.getTempFileObjId())) {
                    BizFileResp bizFileResp = fileRespMap.get(r.getTempFileObjId());
                    purInquiryProductSpu.setFilePath(bizFileResp.getFilePath());
                    purInquiryProductSpu.setTempFileObjId(r.getTempFileObjId());
                    BizFileReq fileReq = new BizFileReq();
                    fileReq.setObjId(bizFileResp.getObjId());
                    fileReq.setObjType(Integer.valueOf(bizFileResp.getObjType().toString()));
                    SysFileRelated sysFileRelated = new SysFileRelated();
                    BeanUtils.copyProperties(bizFileResp, sysFileRelated);
                    fileReq.getAddFileList().add(sysFileRelated);
                    purInquiryProductSpu.setFileReq(fileReq);
                    purInquiryProductSpu.setFileResp(bizFileResp);
                }
            }
            return purInquiryProductSpu;
        }).collect(Collectors.toList());
        generatePurInquiryVo.setProductSpuList(productSpuList);
        generatePurInquiryVo.setInquiryResultIds(ids);
        return BaseResult.ofSuccess(generatePurInquiryVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> cancelAllot(BizTodoInquiryAllotReqVo reqVo) {
        List<Long> ids = reqVo.getIds();
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofSuccess();
        }
        List<BizSaleInquiryProduct> bizSaleInquiryProducts = bizSaleInquiryProductService.queryByIds(ids);

        // 获取原采购询价人
        List<BizTodoInquiryPurPrepared> bizTodoInquiryPurPrepareds = bizTodoInquiryPurPreparedService.listBySaleInquiryProductIds(ids);
        if (CollUtil.isEmpty(bizTodoInquiryPurPrepareds)) {
            return BaseResult.ofSuccess();
        }

        Map<Long, List<BizTodoInquiryPurPrepared>> collect = bizTodoInquiryPurPrepareds.stream()
                .collect(Collectors.groupingBy(BizTodoInquiryPurPrepared::getSaleInquiryProductId));
        bizSaleInquiryProducts.forEach(i -> {
            if (Boolean.TRUE.equals(i.getIsGeneratePurInquiry())) {
                throw new ServiceException(BusinessCenterErrorCode.E39437);
            }
            if (collect.containsKey(i.getId())) {
                List<BizTodoInquiryPurPrepared> todoInquiryPurPrepareds = collect.get(i.getId());
                i.setPurPreparedIds(todoInquiryPurPrepareds.stream().map(BizTodoInquiryPurPrepared::getPreparedBy)
                        .filter(Objects::nonNull).collect(Collectors.toSet()));
            }
        });

        SecurityUserInfo user = SecurityUtil.getUser();
        // 删除采购询价人
        bizTodoInquiryPurPreparedService.deleteBySaleInquiryProductIds(ids);

        Map<Long, List<BizSaleInquiryProduct>> inquiryProductMap = bizSaleInquiryProducts.stream()
                .collect(Collectors.groupingBy(BizSaleInquiryProduct::getInquiryId));
        Map<Long, Set<Long>> inquiryPreparedMap = inquiryProductMap.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().stream()
                        .map(BizSaleInquiryProduct::getPurPreparedIds).filter(Objects::nonNull).flatMap(Set::stream)
                        .collect(Collectors.toSet())));

        // 发送消息
        Map<Long, BizSaleInquiryProduct> pushMsgMap = bizSaleInquiryProducts.stream()
                .collect(Collectors.toMap(BizSaleInquiryProduct::getInquiryId, Function.identity(), (v1, v2) -> v1));
        pushMsgMap.forEach((k, v) -> {
            if (!inquiryPreparedMap.containsKey(k)) {
                return;
            }
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(inquiryPreparedMap.get(k));
            messagePushParam.setOrgId(user.getOrgId());
            messagePushParam.setTenantId(user.getTenantId());
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{v.getInquiryCode(), user.getRealName()});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(v.getInquiryId(),
                    BizSourceBillTypeEnum.SALES_INQUIRY_SHEET, v.getInquiryCode(), v.getCreateBy()));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.TODO_INQUIRY_PRODUCT_CANCEL_ALLOT_PUR_PREPARED_MSG, messagePushParam);
        });

        return BaseResult.ofSuccess();
    }

    public BaseResult<Boolean> checkAllotAuth(BizTodoInquiryAllotReqVo reqVo) {
        List<Long> ids = reqVo.getIds();
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.isOrgGeneralManager()) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        // 获取当前登录人的所有下级
        Set<Long> authIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        authIds.add(user.getUserId());
        // 获取原采购询价人
        List<BizTodoInquiryPurPrepared> bizTodoInquiryPurPrepareds = bizTodoInquiryPurPreparedService.listBySaleInquiryProductIds(ids);
        Map<Long, List<BizTodoInquiryPurPrepared>> authMap = bizTodoInquiryPurPrepareds.stream()
                .collect(Collectors.groupingBy(BizTodoInquiryPurPrepared::getSaleInquiryProductId));
        authMap.forEach((k, v) -> {
            boolean isAuth = true;
            for (BizTodoInquiryPurPrepared i : v) {
                if (authIds.contains(i.getPreparedBy())) {
                    isAuth = false;
                    break;
                }
            }
            if (isAuth) {
                throw new ServiceException(BusinessCenterErrorCode.E39438);
            }
        });

        return BaseResult.ofSuccess(Boolean.TRUE);
    }
}
