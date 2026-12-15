package com.huake.erp.business.service.inq;

import com.huake.erp.business.dao.inq.InqInquiryDataMapper;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.inq.InqSaleInquiryProductSpuMapper;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.model.base.enums.YesNoEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductCopyVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductPageReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductSpuArchiveVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductSpuInsertVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductSpuVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryPdCountRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductCardRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductNumberDataRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductPageRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductQuotationRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRecommendRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.annotation.FieldChangeLog;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import com.huake.erp.system.service.SysMeteringUnitService;
import org.apache.commons.math3.util.Pair;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 销售询价单询价产品SPU信息表(InqSaleInquiryProductSpu)表实体类(InqSaleInquiryProductSpu)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Service
@Slf4j
public class InqSaleInquiryProductSpuService extends ServiceImpl<InqSaleInquiryProductSpuMapper, InqSaleInquiryProductSpu> {
    @Resource
    private InqInquiryDataMapper inquiryDataMapper;


    @Resource
    private InqSaleInquiryPermissionService inqSaleInquiryPermissionService;
    @Resource
    private InqSaleInquiryPdCountService inqSaleInquiryPdCountService;
    @Resource
    private InqSaleInquiryProductQuotationService inqSaleInquiryProductQuotationService;
    @Resource
    private InqPurInquiryProductSpuRecommendService inqPurInquiryProductSpuRecommendService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqSaleInquiryChangeService inqSaleInquiryChangeService;
    @Resource
    private InqSaleInquiryMessageService inqSaleInquiryMessageService;
    @Resource
    private InqSaleInquiryService inqSaleInquiryService;
    @Resource
    @Lazy
    private InqSaleInquiryProductSpuService self;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;

    /**
     * 销售询价单产品列表分页信息获取
     *
     * @param reqVo 请求参数
     * @return BaseResult
     */
    public BaseResult<Page<InqSaleInquiryProductPageRespVo>> page(@RequestBody InqSaleInquiryProductPageReqVo reqVo) {
        inqSaleInquiryPermissionService.getInqSaleInquiryById(reqVo.getInquiryId());
        setParamData(reqVo);
        Page<InqSaleInquiryProductPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<InqSaleInquiryProductPageRespVo> pageRespVo = baseMapper.pageSalInquiry(page, reqVo);
        suppleData(pageRespVo.getRecords());
        return BaseResult.ofSuccess(pageRespVo);
    }

    /**
     * 获取询价单卡片数量
     *
     * @param inqSaleInquiryId 询价单id
     * @return 卡片数量
     */
    public BaseResult<List<InqSaleInquiryProductCardRespVo>> getCardNum(Long inqSaleInquiryId) {
        inqSaleInquiryPermissionService.getInqSaleInquiryById(inqSaleInquiryId);
        List<InqSaleInquiryProductNumberDataRespVo> numberDataList = baseMapper.getCardNum(inqSaleInquiryId);

        // 未询价数量
        long unInquiredNumber = numberDataList.stream().filter(resp -> BooleanUtil.isFalse(resp.getIsInquired())).count();
        // 未报价数量
        long unQuotedNumber = NumberConstants.LONG_ZERO;
        // 已报价数量
        long quotedNumber = NumberConstants.LONG_ZERO;
        // 有推荐产品数量
        long recommendNumber = NumberConstants.LONG_ZERO;
        Map<Long, List<InqSaleInquiryProductNumberDataRespVo>> numberDataMap =
                numberDataList.stream().collect(Collectors.groupingBy(InqSaleInquiryProductNumberDataRespVo::getInquiryProductId));

        // 组装数据
        for (Map.Entry<Long, List<InqSaleInquiryProductNumberDataRespVo>> entry : numberDataMap.entrySet()) {
            List<InqSaleInquiryProductNumberDataRespVo> respList = entry.getValue();
            if (respList.stream().allMatch(resp -> BooleanUtil.isTrue(resp.getIsInquired()) && Objects.equals(resp.getIsQuoted(), NumberConstants.INTEGER_ZERO))) {
                unQuotedNumber++;
            }

            if (respList.stream().anyMatch(resp -> BooleanUtil.isTrue(resp.getIsInquired()) && Objects.equals(resp.getIsQuoted(), NumberConstants.INTEGER_ONE))) {
                quotedNumber++;
            }

            if (respList.stream().anyMatch(resp -> BooleanUtil.isTrue(resp.getIsInquired()) && Objects.equals(resp.getRecommendProductIsQuoted(), NumberConstants.INTEGER_ONE))) {
                recommendNumber++;
            }
        }
        List<InqSaleInquiryProductCardRespVo> cardNumList = Lists.newArrayList();
        long allNumber = unInquiredNumber + unQuotedNumber + quotedNumber;
        cardNumList.add(getCardNum(NumberConstants.INTEGER_ZERO, allNumber));
        cardNumList.add(getCardNum(NumberConstants.INTEGER_ONE, unInquiredNumber));
        cardNumList.add(getCardNum(NumberConstants.INTEGER_TWO, unQuotedNumber));
        cardNumList.add(getCardNum(NumberConstants.INTEGER_THREE, quotedNumber));
        cardNumList.add(getCardNum(NumberConstants.INTEGER_FOUR, recommendNumber));
        return BaseResult.ofSuccess(cardNumList);
    }

    /**
     * 添加销售询价单产品
     *
     * @param insertVo 添加参数
     * @return BaseResult 添加结果
     */
    /**
     * 添加销售询价单产品
     *
     * @param insertVo 添加参数
     * @return BaseResult 添加结果
     */
    @FieldChangeLog(
            entityName = "InqSaleInquiryProductSpu",
            actionType = "CREATE",
            actionTitle = "action.InqSaleInquiryProductSpu.create"
    )
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> insert(InqSaleInquiryProductSpuInsertVo insertVo) {
        inqSaleInquiryPermissionService.getInqSaleInquiryById(insertVo.getInquiryId());

        // 校验重复产品
        checkRepeatProduct(insertVo.getInquiryId(), insertVo.getPdId(), null);

        InqSaleInquiryProductSpuVo spuVo = new InqSaleInquiryProductSpuVo();
        BeanUtil.copyProperties(insertVo, spuVo);
        List<Long> ids = saveInquiryProductSpu(Collections.singletonList(spuVo), insertVo.getInquiryId(), SecurityUtil.getUser());

        // 更新询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(insertVo.getInquiryId());
        return BaseResult.ofSuccess(CollUtil.isNotEmpty(ids) ? ids.get(0) : null);
    }

    /**
     * 修改建档产品信息
     *
     * @param archiveVo 修改参数
     * @return BaseResult 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<InqSaleInquiryProductPageRespVo> updateArchiveProduct(InqSaleInquiryProductSpuArchiveVo archiveVo) {
        InqSaleInquiryProductSpu inqSaleInquiryProductSpu = inqSaleInquiryPermissionService.getInqSaleInquiryProductById(archiveVo.getInquiryProductId());
        if (Objects.isNull(inqSaleInquiryProductSpu) || !Objects.equals(inqSaleInquiryProductSpu.getSaleInquiryId(), archiveVo.getInquiryId())) {
            return BaseResult.ofFail(InqErrorCode.E92071);
        }

        // 校验重复产品
        checkRepeatProduct(archiveVo.getInquiryId(), archiveVo.getPdId(), archiveVo.getInquiryProductId());

        // 更新询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(inqSaleInquiryProductSpu.getSaleInquiryId());

        // 有价格且已正式报价才保留旧成果；历史失效记录不复活或清理。
        if (Objects.equals(inqSaleInquiryProductSpu.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                || !inquiryDataMapper.achievementProductIds(List.of(inqSaleInquiryProductSpu.getInquiryProductId())).isEmpty()) {
            // 将当前商品调整为已失效
            List<Long> invalidIds = List.of(inqSaleInquiryProductSpu.getInquiryProductId());
            inquiryDataMapper.invalidateProducts(invalidIds);
            inquiryDataMapper.invalidateRecommendations(invalidIds);
            inquiryDataMapper.invalidateProductQuotations(invalidIds);
        } else {
            // 改为调用带日志注解的删除方法
            self.deleteProductInfoBatch(Collections.singletonList(inqSaleInquiryProductSpu), false);
        }

        // 更新报价状态信息调整
        inqSaleInquiryService.updateInquiryQuantity(inqSaleInquiryProductSpu.getSaleInquiryId());
        // 更新报价次数
        inqSaleInquiryChangeService.updateQuotedCount(inqSaleInquiryProductSpu.getSaleInquiryId());

        // 创建新产品
        InqSaleInquiryProductSpu spu = new InqSaleInquiryProductSpu();
        spu.setInquiryProductId(IdWorker.getId());
        spu.setSaleInquiryId(inqSaleInquiryProductSpu.getSaleInquiryId());
        spu.setPdId(archiveVo.getPdId());
        spu.setPdCode(archiveVo.getPdCode());
        spu.setPdCnName(archiveVo.getPdCnName());
        spu.setPdCnModel(archiveVo.getPdCnModel());
        spu.setSpecsCnName(archiveVo.getSpecsCnName());
        spu.setMeterUnitName(archiveVo.getMeterUnitName());
        spu.setMeterUnitEnName(archiveVo.getMeterUnitEnName());
        spu.setMeterUnitSymbol(archiveVo.getMeterUnitSymbol());
        spu.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
        spu.setIsInquired(false);
        spu.setCreateTime(inqSaleInquiryProductSpu.getCreateTime());
        spu.setOrgId(inqSaleInquiryProductSpu.getOrgId());
        spu.setTenantId(inqSaleInquiryProductSpu.getTenantId());

        // 调用带日志注解的创建方法
        self.createInquiryProductSpu(spu);

        return BaseResult.ofSuccess(getDetailDataByProductId(spu.getInquiryProductId()));
    }

    /**
     * 更新询价产品（用于日志记录）
     */
    @FieldChangeLog(
            entityName = "InqSaleInquiryProductSpu",
            entityIdExpression = "#product.inquiryProductId",
            actionType = "UPDATE",
            actionTitle = "action.InqSaleInquiryProductSpu.update"
    )
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateInquiryProductSpu(InqSaleInquiryProductSpu product) {
        return BaseResult.ofSuccess(updateById(product));
    }

    /**
     * 创建询价产品（用于日志记录）
     */
    @FieldChangeLog(
            entityName = "InqSaleInquiryProductSpu",
            actionType = "CREATE",
            actionTitle = "action.InqSaleInquiryProductSpu.create"
    )
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> createInquiryProductSpu(InqSaleInquiryProductSpu product) {
        save(product);
        return BaseResult.ofSuccess(product.getInquiryProductId());
    }

    /**
     * 根据询价单ID集合获取询价单产品
     *
     * @param inquiryVo 询价单ID集合
     * @return List<InqSaleInquiryProductSpu> 询价单产品集合
     */
    public List<InqSaleInquiryProductSpu> getInqSaleInquiryProductSpuListByInqSaleInquiryVo(InqSaleInquiryVo inquiryVo) {
        if (Objects.isNull(inquiryVo.getInquiryId())) {
            return Lists.newArrayList();
        }
        return baseMapper.getInqSaleInquiryProductSpuListByInqSaleInquiryVo(inquiryVo);
    }

    /**
     * 删除询价单产品
     *
     * @param inquiryProductIdList 询价单产品ID
     * @return BaseResult 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> deleteBatch(List<Long> inquiryProductIdList) {
        if (CollUtil.isEmpty(inquiryProductIdList)) {
            return BaseResult.ofFail(BpErrorCode.BP_DELETE_PARAMETER_ERROR);
        }
        List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpuList = inqSaleInquiryPermissionService.getInqSaleInquiryProductByIdList(inquiryProductIdList);
        BaseResult<List<Long>> listBaseResult = self.deleteProductInfoBatch(inqSaleInquiryProductSpuList, true);
        if (!listBaseResult.isSuccess()) {
            return BaseResult.ofFail(listBaseResult.getCode(), listBaseResult.getMsg());
        }
        // 如果询价单是最后一行的话，需要新增一行空产品数据，不需要记录日志信息
        // 更新报价次数
        inqSaleInquiryChangeService.updateQuotedCount(inqSaleInquiryProductSpuList.get(0).getSaleInquiryId());
        return addNullProduct(inqSaleInquiryProductSpuList);
    }

    public BaseResult<List<Long>> deleteProductInfoBatch(List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpuList, boolean recordLog) {
        if (CollUtil.isEmpty(inqSaleInquiryProductSpuList)) {
            return BaseResult.ofFail(BpErrorCode.BP_DELETE_PARAMETER_ERROR);
        }
        Long saleInquiryId = inqSaleInquiryProductSpuList.get(0).getSaleInquiryId();
        List<Long> inquiryProductIdList = inqSaleInquiryProductSpuList.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).toList();
        MessagePushParam messagePushParam = inqSaleInquiryMessageService.assemblyDeleteInquiryProductMessage(inqSaleInquiryProductSpuList);
        // 母产品或推荐品有价格且已正式报价才失效保留；仅合并、仅录价不保留。
        Set<Long> achievementIds = new HashSet<>(inquiryDataMapper.achievementProductIds(inquiryProductIdList));
        List<Long> retained = inqSaleInquiryProductSpuList.stream().filter(row -> achievementIds.contains(row.getInquiryProductId())
                        || Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue()))
                .map(InqSaleInquiryProductSpu::getInquiryProductId).toList();
        List<Long> removable = inquiryProductIdList.stream().filter(id -> !retained.contains(id)).toList();
        if (!retained.isEmpty()) {
            inquiryDataMapper.invalidateProducts(retained);
            inquiryDataMapper.invalidateRecommendations(retained);
            inquiryDataMapper.invalidateProductQuotations(retained);
        }
        if (!removable.isEmpty()) {
            // 既有清理链会追加推荐卡ID，传入可变集合。
            deleteProductInfo(new ArrayList<>(removable));
        }
        inqSaleInquiryService.updateInquiryQuantity(saleInquiryId);
        // 更新询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(saleInquiryId);
        // 发送弹窗消息
        inqSaleInquiryMessageService.sendDeleteInquiryProductMessage(messagePushParam);
        // 记录日志
        if (recordLog) {
            deleteProductInfoBatchLog(inqSaleInquiryProductSpuList, saleInquiryId);
        }
        return BaseResult.ofSuccess(inquiryProductIdList);
    }

    private void deleteProductInfoBatchLog(List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpuList, Long saleInquiryId) {
        String actionTitle = "action.InqSaleInquiryProductSpu.delete";
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(saleInquiryId);
        changeLog.setMasterEntityId(saleInquiryId);
        changeLog.setMasterEntityName(FieldChangeLogEntityEnum.INQ_SALE_INQUIRY.getEntityName());
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_SALE_INQUIRY_PRODUCT_SPU.getEntityName());
        changeLog.setActionType(FieldChangeActionType.DELETE.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.setOldValue("");
        changeLog.setDetailIdentifier(inqSaleInquiryProductSpuList.stream().map(InqSaleInquiryProductSpu::getPdCnName).collect(Collectors.joining("、")));
        fieldChangeLogService.recordOperationLog(SecurityUtil.getSimpleUser(), changeLog);
    }

    /**
     * 校验询价单是否存在金额
     *
     * @param inquiryId 询价单ID
     * @return BaseResult<Boolean> 结果 boolean 有值 true 存在金额 false
     */
    public BaseResult<Boolean> existsAmount(Long inquiryId) {
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryId);
        if (Objects.isNull(inqSaleInquiry.getCurrencyId())) {
            return BaseResult.ofSuccess(false);
        }
        return BaseResult.ofSuccess(baseMapper.existsAmount(inquiryId) > 0);
    }

    /**
     * @param productList 询价单产品信息
     * @param inquiryId   询价单ID
     * @param user        当前用户
     */
    public List<Long> saveInquiryProductSpu(List<InqSaleInquiryProductSpuVo> productList, Long inquiryId, SecurityUserInfo user) {
        if (CollUtil.isEmpty(productList)) {
            return new ArrayList<>();
        }

        // 按「中文名+英文名」复合键解析计量单位，兜底回填英文名与符号（本表有对应列，直接落库）
        sysMeteringUnitService.enrichMeterUnit(productList,
                InqSaleInquiryProductSpuVo::getMeterUnitName, InqSaleInquiryProductSpuVo::getMeterUnitEnName,
                InqSaleInquiryProductSpuVo::setMeterUnitEnName, InqSaleInquiryProductSpuVo::setMeterUnitSymbol);

        List<InqSaleInquiryProductSpu> insertBatchProductSpu = new ArrayList<>();
        List<InqSaleInquiryPdCount> insertBatchPdCountList = new ArrayList<>();
        List<BizFileReq> fileReqList = new ArrayList<>();
        for (InqSaleInquiryProductSpuVo inqSaleInquiryProductSpuVo : productList) {
            InqSaleInquiryProductSpu inqSaleInquiryProductSpu = new InqSaleInquiryProductSpu();
            BeanUtil.copyProperties(inqSaleInquiryProductSpuVo, inqSaleInquiryProductSpu);
            inqSaleInquiryProductSpu.setInquiryProductId(IdWorker.getId());
            inqSaleInquiryProductSpu.setIsInquired(false);
            inqSaleInquiryProductSpu.setPurInquiryId(null);
            inqSaleInquiryProductSpu.setMergeFlag(YesNoEnum.NO.getValue());
            inqSaleInquiryProductSpu.setSaleIntervened(YesNoEnum.NO.getValue());
            if (Objects.isNull(inqSaleInquiryProductSpuVo.getCreateTime())) {
                inqSaleInquiryProductSpu.setCreateTime(new Date());
            }
            inqSaleInquiryProductSpu.setIsQuoted(NumberConstants.ZERO);
            inqSaleInquiryProductSpu.setSaleInquiryId(inquiryId);
            inqSaleInquiryProductSpu.setOrgId(user.getOrgId());
            inqSaleInquiryProductSpu.setTenantId(user.getTenantId());
            insertBatchProductSpu.add(inqSaleInquiryProductSpu);

            // 数量单位以及数量集合
            insertBatchPdCountList.addAll(getInqSaleInquiryPdCountList(inqSaleInquiryProductSpuVo.getPdCountList(), inqSaleInquiryProductSpu, user));
            // 附件处理
            fileReqList.addAll(getFileList(inqSaleInquiryProductSpuVo, inqSaleInquiryProductSpu.getInquiryProductId()));

        }

        List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpuList = insertBatchProductSpu.stream().map(product -> {
            InqSaleInquiryProductSpu inqSaleInquiryProductSpu = new InqSaleInquiryProductSpu();
            BeanUtil.copyProperties(product, inqSaleInquiryProductSpu);
            inqSaleInquiryProductSpu.setSaleInquiryId(inquiryId);
            inqSaleInquiryProductSpu.setOrgId(user.getOrgId());
            inqSaleInquiryProductSpu.setTenantId(user.getTenantId());
            return inqSaleInquiryProductSpu;
        }).toList();
        // 增加产品信息
        baseMapper.insertBatchSomeColumn(inqSaleInquiryProductSpuList);

        // 增加数量以及单位信息
        if (CollUtil.isNotEmpty(insertBatchPdCountList)) {
            inqSaleInquiryPdCountService.getBaseMapper().insertBatchSomeColumn(insertBatchPdCountList);
        }

        // 产品附件以及图片处理
        sysFileService.updateFileRelated(fileReqList);

        return insertBatchProductSpu.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).collect(Collectors.toList());
    }

    /**
     * 删除询价单产品信息
     *
     * @param inquiryIdList 询价单ID集合
     */
    public void deleteByInquiryIdList(List<Long> inquiryIdList) {
        if (CollUtil.isEmpty(inquiryIdList)) {
            return;
        }
        LambdaQueryWrapper<InqSaleInquiryProductSpu> queryWrapper = new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                .select(InqSaleInquiryProductSpu::getInquiryProductId)
                .in(InqSaleInquiryProductSpu::getSaleInquiryId, inquiryIdList);
        List<InqSaleInquiryProductSpu> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        List<Long> inquiryProductIdList = list.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).collect(Collectors.toList());
        deleteProductInfo(inquiryProductIdList);
    }

    /**
     * 获取产品详情
     *
     * @param inquiryProductId 询价单产品id
     * @return 询价单产品详情
     */
    public InqSaleInquiryProductPageRespVo getDetailDataByProductId(Long inquiryProductId) {
        InqSaleInquiryProductPageRespVo detailData = baseMapper.getDetailDataByProductId(inquiryProductId);
        suppleData(Collections.singletonList(detailData));
        return detailData;
    }

    /**
     * 复制询价单产品
     *
     * @param copyVo 复制参数
     * @return 复制结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> copy(InqSaleInquiryProductCopyVo copyVo) {
        inqSaleInquiryPermissionService.getInqSaleInquiryById(copyVo.getInquiryId());

        List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpus = listByIds(copyVo.getInquiryProductIdList());
        if (inqSaleInquiryProductSpus.size() != copyVo.getInquiryProductIdList().size()) {
            return BaseResult.ofFail(InqErrorCode.E92004);
        }

        if (inqSaleInquiryProductSpus.stream().anyMatch(row -> !Objects.equals(row.getSaleInquiryId(), copyVo.getInquiryId()))) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        // 询价单已建档产品id集合
        Pair<Map<Long, PdInfoSpu>, Map<Long, PdInfoDetail>> pair = getArchiveProduct(inqSaleInquiryProductSpus);

        // 询价数量信息
        Map<Long, List<InqSaleInquiryPdCount>> pdCountMap = inqSaleInquiryPdCountService.pdMap(copyVo.getInquiryProductIdList());
        // 询价产品客户图片信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.queryFileRespByObj(copyVo.getInquiryProductIdList(), FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType());
        Map<Long, List<BizFileResp>> customerImgMap = fileRespList.stream().collect(Collectors.groupingBy(BizFileResp::getObjId));
        // 新增数据
        List<InqSaleInquiryProductSpu> insertBatchProductSpu = new ArrayList<>();
        List<InqSaleInquiryPdCount> insertBatchPdCountList = new ArrayList<>();
        List<SysFileRelated> insertBatchFileRelatedList = new ArrayList<>();
        // 组装数据
        for (InqSaleInquiryProductSpu saleInquiryProductSpu : inqSaleInquiryProductSpus) {
            InqSaleInquiryProductSpu spu = BeanUtil.copyProperties(saleInquiryProductSpu, InqSaleInquiryProductSpu.class);
            updateArchiveProductInfo(spu, pair);
            spu.setPdId(null);
            spu.setPdCode(null);
            spu.setIsInquired(false);
            spu.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
            spu.setPurInquiryId(null);
            spu.setMergeFlag(YesNoEnum.NO.getValue());
            spu.setSaleIntervened(YesNoEnum.NO.getValue());
            spu.setInquiryProductId(IdWorker.getId());
            insertBatchProductSpu.add(spu);
            // 增加询价数量信息
            List<InqSaleInquiryPdCount> inqSaleInquiryPdCountList = pdCountMap.getOrDefault(saleInquiryProductSpu.getInquiryProductId(), Lists.newArrayList());
            for (InqSaleInquiryPdCount inqSaleInquiryPdCount : inqSaleInquiryPdCountList) {
                InqSaleInquiryPdCount pdCount = new InqSaleInquiryPdCount();
                pdCount.setInquiryId(spu.getSaleInquiryId());
                pdCount.setInquiryProductId(spu.getInquiryProductId());
                pdCount.setCount(inqSaleInquiryPdCount.getCount());
                pdCount.setOrgId(inqSaleInquiryPdCount.getOrgId());
                pdCount.setTenantId(inqSaleInquiryPdCount.getTenantId());
                insertBatchPdCountList.add(pdCount);
            }
            // 客户图片信息
            List<BizFileResp> customerImgList = customerImgMap.getOrDefault(saleInquiryProductSpu.getInquiryProductId(), Lists.newArrayList());
            for (BizFileResp customerImg : customerImgList) {
                SysFileRelated fileRelated = new SysFileRelated();
                fileRelated.setObjId(spu.getInquiryProductId());
                fileRelated.setObjType(FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType());
                fileRelated.setFileId(customerImg.getFileId());
                fileRelated.setOrgId(spu.getOrgId());
                fileRelated.setTenantId(spu.getTenantId());
                insertBatchFileRelatedList.add(fileRelated);
            }
        }
        // 添加产品信息
        if (CollUtil.isNotEmpty(insertBatchProductSpu)) {
            saveBatch(insertBatchProductSpu);
        }
        // 添加询价数量信息
        if (CollUtil.isNotEmpty(insertBatchPdCountList)) {
            inqSaleInquiryPdCountService.saveBatch(insertBatchPdCountList);
        }
        // 添加客户图片信息
        if (CollUtil.isNotEmpty(insertBatchFileRelatedList)) {
            sysFileRelatedService.saveBatch(insertBatchFileRelatedList);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取建档产品信息
     *
     * @param inqSaleInquiryProductSpus 询价单信息
     * @return 已建档产品信息
     */
    private Pair<Map<Long, PdInfoSpu>, Map<Long, PdInfoDetail>> getArchiveProduct(List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpus) {
        List<Long> pdIdList = inqSaleInquiryProductSpus.stream().filter(product -> Objects.nonNull(product.getPdId()))
                .map(InqSaleInquiryProductSpu::getPdId)
                .toList();
        Map<Long, PdInfoSpu> pdInfoSpuMap = new HashMap<>();
        Map<Long, PdInfoDetail> pdInfoDetailMap = new HashMap<>();

        if (CollUtil.isEmpty(pdIdList)) {
            return new Pair<>(pdInfoSpuMap, pdInfoDetailMap);
        }

        if (CollUtil.isNotEmpty(pdIdList)) {
            pdInfoSpuMap = pdInfoSpuService.listByIds(pdIdList)
                    .stream().collect(Collectors.toMap(com.huake.erp.product.entity.PdInfoSpu::getPdId, pdInfoSpu -> pdInfoSpu));
            pdInfoDetailMap = pdInfoDetailService.listByIds(pdIdList)
                    .stream().collect(Collectors.toMap(com.huake.erp.product.entity.PdInfoDetail::getPdId, pdInfoDetail -> pdInfoDetail));
        }
        return new Pair<>(pdInfoSpuMap, pdInfoDetailMap);
    }

    /**
     * 更新建档产品信息
     *
     * @param spu  产品信息
     * @param pair 产品信息
     */
    private void updateArchiveProductInfo(InqSaleInquiryProductSpu spu, Pair<Map<Long, PdInfoSpu>, Map<Long, PdInfoDetail>> pair) {
        Map<Long, PdInfoSpu> pdInfoSpuMap = pair.getFirst();
        if (Objects.isNull(spu.getPdId()) || !pdInfoSpuMap.containsKey(spu.getPdId())) {
            return;
        }
        PdInfoSpu pdInfoSpu = pdInfoSpuMap.get(spu.getPdId());
        PdInfoDetail pdInfoDetail = pair.getSecond().get(spu.getPdId());
        if (Objects.nonNull(pdInfoSpu)) {
            spu.setPdCnName(pdInfoSpu.getPdCnName());
            spu.setPdCnModel(pdInfoSpu.getPdCnModel());
            spu.setPdCnModel(pdInfoSpu.getPdCnModel());
        }
        if (Objects.nonNull(pdInfoDetail)) {
            spu.setMeterUnitName(pdInfoDetail.getMeterUnitName());
            spu.setMeterUnitEnName(pdInfoDetail.getMeterUnitEnName());
            spu.setMeterUnitSymbol(pdInfoDetail.getMeterUnitSymbol());
        }
    }

    /**
     * 获取卡片数量
     *
     * @param cardType 卡片类型
     * @param number   数量
     * @return 卡片数量
     */
    private InqSaleInquiryProductCardRespVo getCardNum(int cardType, Long number) {
        InqSaleInquiryProductCardRespVo cardNumRespVo = new InqSaleInquiryProductCardRespVo();
        cardNumRespVo.setCartType(cardType);
        cardNumRespVo.setNumber(number);
        return cardNumRespVo;
    }

    /**
     * 设置参数
     *
     * @param reqVo 请求参数
     */
    private void setParamData(InqSaleInquiryProductPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        if (CollUtil.isNotEmpty(reqVo.getCartTypeList()) && reqVo.getCartTypeList().contains(NumberConstants.ZERO)) {
            reqVo.setCartTypeList(null);
        }
        if (CollUtil.isNotEmpty(reqVo.getCartTypeList()) && reqVo.getCartTypeList().containsAll(Arrays.asList(1, 2, 3, 4))) {
            reqVo.setCartTypeList(null);
        }
    }

    /**
     * 获取销售询价单产品列表分页信息补充数据
     *
     * @param records 列表数据
     */
    private void suppleData(List<InqSaleInquiryProductPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> inquiryProductIdList = records.stream().map(InqSaleInquiryProductPageRespVo::getInquiryProductId).toList();

        // 补充询价单数量以及计量单位等信息
        Map<Long, List<InqSaleInquiryPdCount>> pdCountMap = inqSaleInquiryPdCountService.pdMap(inquiryProductIdList);

        // 询询价单产品报价信息
        Map<Long, List<InqSaleInquiryProductQuotationRespVo>> quotationMap = inqSaleInquiryProductQuotationService
                .getProductQuotationByInquiryProductIdList(inquiryProductIdList, 0);

        // 询价单推荐报价信息
        Map<Long, List<InqSaleInquiryRecommendRespVo>> recommendQuotationMap = inqPurInquiryProductSpuRecommendService
                .getRecommendQuotationByInquiryProductIdList(inquiryProductIdList);

        // 设置产品附件以及客户图片信息
        setAttachmentData(records, inquiryProductIdList);

        for (InqSaleInquiryProductPageRespVo r : records) {
            List<InqSaleInquiryPdCount> pdCountList = pdCountMap.getOrDefault(r.getInquiryProductId(), Lists.newArrayList());
            r.setInquiryPdCountList(Lists.newArrayList());
            if (CollUtil.isNotEmpty(pdCountList)) {
                List<InqSaleInquiryPdCountRespVo> inqSaleInquiryPdCountRespVos = BeanUtil.copyToList(pdCountList, InqSaleInquiryPdCountRespVo.class);
                inqSaleInquiryPdCountRespVos.forEach(inqSaleInquiryPdCountRespVo -> inqSaleInquiryPdCountRespVo.setMeterUnitName(r.getMeterUnitName()));
                r.setInquiryPdCountList(inqSaleInquiryPdCountRespVos);
            }

            r.setProcutQuotationList(quotationMap.getOrDefault(r.getInquiryProductId(), Lists.newArrayList()));
            r.setRecommendQuotationList(recommendQuotationMap.getOrDefault(r.getInquiryProductId(), Lists.newArrayList()));
        }
    }

    /**
     * 设置附件等信息
     *
     * @param records              询价单产品信息
     * @param inquiryProductIdList 询价单产品id
     */
    private void setAttachmentData(List<InqSaleInquiryProductPageRespVo> records, List<Long> inquiryProductIdList) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Integer> objTypeList = Arrays.asList(FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType(),
                FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType(), FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType());
        List<BizFileResp> files = fileRelatedSearchService.queryFileResp(inquiryProductIdList, objTypeList);
        Map<Long, List<BizFileResp>> productIdMap = files.stream().collect(Collectors.groupingBy(BizFileResp::getObjId));
        for (InqSaleInquiryProductPageRespVo r : records) {
            List<BizFileResp> fileRespList = productIdMap.get(r.getInquiryProductId());
            if (CollUtil.isEmpty(fileRespList)) {
                continue;
            }

            // 客户图片
            List<BizFileResp> bizFileResp = fileRespList.stream().filter(file -> Objects.equals(file.getObjType(), (long) FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType())).toList();
            r.setCustomerImg(CollUtil.isEmpty(bizFileResp) ? null : bizFileResp.get(0));

            // 产品图片
            bizFileResp = fileRespList.stream().filter(file -> Objects.equals(file.getObjType(), (long) FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType())).toList();
            r.setPdImg(CollUtil.isEmpty(bizFileResp) ? null : bizFileResp.get(0));

            // 附件
            List<BizFileResp> list = fileRespList.stream().filter(file -> Objects.equals(file.getObjType(), (long) FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType())).toList();
            r.setAttachmentFiles(list);
        }
        // 设置产品主图
        List<InqSaleInquiryProductPageRespVo> list = records.stream().filter(product -> Objects.nonNull(product.getPdId())).toList();
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(list, InqSaleInquiryProductPageRespVo::getPdId, "pdMainPath");
    }

    /**
     * 获取产品附件信息
     *
     * @param inqSaleInquiryProductSpuVo 询价单产品信息
     * @param inquiryProductId           询价单产品ID
     * @return 产品附件信息
     */
    private List<BizFileReq> getFileList(InqSaleInquiryProductSpuVo inqSaleInquiryProductSpuVo, Long inquiryProductId) {
        List<BizFileReq> result = org.apache.commons.compress.utils.Lists.newArrayList();
        addToFileList(result, inqSaleInquiryProductSpuVo.getFileAttachment(), inquiryProductId);
        addToFileList(result, inqSaleInquiryProductSpuVo.getPdImgFileReq(), inquiryProductId);
        addToFileList(result, inqSaleInquiryProductSpuVo.getCustomerImgFileReq(), inquiryProductId);
        return result;
    }

    /**
     * 辅助方法：将BizFileReq对象添加到列表中（如果对象不为空）
     *
     * @param resultList       结果列表
     * @param bizFileReq       要添加的BizFileReq对象
     * @param inquiryProductId 询价单产品ID
     */
    private void addToFileList(List<BizFileReq> resultList, BizFileReq bizFileReq, Long inquiryProductId) {
        if (Objects.nonNull(bizFileReq)) {
            bizFileReq.setObjId(inquiryProductId);
            resultList.add(bizFileReq);
        }
    }


    /**
     * 获取询价单产品数量信息
     *
     * @param pdCountList              询价单产品数量信息
     * @param inqSaleInquiryProductSpu 询价单产品信息
     * @param user                     当前用户
     * @return 询价单产品数量信息
     */
    private List<InqSaleInquiryPdCount> getInqSaleInquiryPdCountList(List<InqSaleInquiryPdCount> pdCountList,
                                                                     InqSaleInquiryProductSpu inqSaleInquiryProductSpu,
                                                                     SecurityUserInfo user) {
        List<InqSaleInquiryPdCount> result = org.apache.commons.compress.utils.Lists.newArrayList();
        if (CollUtil.isEmpty(pdCountList)) {
            return result;
        }
        for (InqSaleInquiryPdCount request : pdCountList) {
            if (request == null || request.getCount() == null || request.getCount().signum() <= 0) {
                throw new ServiceException(InqErrorCode.E92019);
            }
            InqSaleInquiryPdCount pdCount = new InqSaleInquiryPdCount();
            pdCount.setCount(request.getCount());
            pdCount.setInquiryProductId(inqSaleInquiryProductSpu.getInquiryProductId());
            pdCount.setInquiryId(inqSaleInquiryProductSpu.getSaleInquiryId());
            pdCount.setOrgId(user.getOrgId());
            pdCount.setTenantId(user.getTenantId());
            result.add(pdCount);
        }
        return result;
    }

    /**
     * 删除产品信息
     *
     * @param inquiryProductIdList 产品信息id集合
     */
    private void deleteProductInfo(List<Long> inquiryProductIdList) {
        if (CollUtil.isEmpty(inquiryProductIdList)) {
            return;
        }
        // 删除产品信息
        baseMapper.deleteByIds(inquiryProductIdList);

        // 删除产品数量信息
        inqSaleInquiryPdCountService.deleteByInquiryProductId(inquiryProductIdList);

        // 删除附件信息
        sysFileService.deleteFileByObjIds(inquiryProductIdList);

        // 删除采购询价单对应的产品信息
        inqPurInquirySheetService.deleteProductDataByIds(inquiryProductIdList);
    }

    /**
     * 新增空产品信息
     *
     * @param inqSaleInquiryProductSpuList 询价单产品信息
     * @return 新增的空产品信息ID
     */
    private BaseResult<Long> addNullProduct(List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpuList) {
        InqSaleInquiryProductSpu existsProductSpu = inqSaleInquiryProductSpuList.get(0);
        LambdaQueryWrapper<InqSaleInquiryProductSpu> lambdaQueryWrapper = new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                .eq(InqSaleInquiryProductSpu::getSaleInquiryId, existsProductSpu.getSaleInquiryId())
                .ne(InqSaleInquiryProductSpu::getIsQuoted, 2);
        if (Objects.equals(count(lambdaQueryWrapper), NumberConstants.LONG_ZERO)) {
            // 清空币别信息
            inqSaleInquiryService.clearCurrencyInfo(existsProductSpu.getSaleInquiryId());

            // 新增币别信息
            InqSaleInquiryProductSpu inqSaleInquiryProductSpu = new InqSaleInquiryProductSpu();
            inqSaleInquiryProductSpu.setInquiryProductId(IdWorker.getId());
            inqSaleInquiryProductSpu.setSaleInquiryId(existsProductSpu.getSaleInquiryId());
            inqSaleInquiryProductSpu.setPurInquiryId(null);
            inqSaleInquiryProductSpu.setPdId(null);
            inqSaleInquiryProductSpu.setPdCode("");
            inqSaleInquiryProductSpu.setPdCnName("");
            inqSaleInquiryProductSpu.setPdCnModel("");
            inqSaleInquiryProductSpu.setSpecsCnName("");
            inqSaleInquiryProductSpu.setMeterUnitName("");
            inqSaleInquiryProductSpu.setMeterUnitEnName("");
            inqSaleInquiryProductSpu.setMeterUnitSymbol("");
            inqSaleInquiryProductSpu.setSaleRemark("");
            inqSaleInquiryProductSpu.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
            inqSaleInquiryProductSpu.setIsInquired(false);
            inqSaleInquiryProductSpu.setCreateTime(new Date());
            inqSaleInquiryProductSpu.setOrgId(existsProductSpu.getOrgId());
            inqSaleInquiryProductSpu.setTenantId(existsProductSpu.getTenantId());
            save(inqSaleInquiryProductSpu);
            return BaseResult.ofSuccess(inqSaleInquiryProductSpu.getInquiryProductId());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验是否存在重复商品
     *
     * @param inquiryId        销售询价单
     * @param pdId             产品id
     * @param inquiryProductId 询价单产品ID
     */
    private void checkRepeatProduct(Long inquiryId, Long pdId, Long inquiryProductId) {
        if (ObjectUtil.hasNull(inquiryId, pdId)) {
            return;
        }
        LambdaQueryWrapper<InqSaleInquiryProductSpu> queryWrapper = new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                .eq(InqSaleInquiryProductSpu::getSaleInquiryId, inquiryId)
                .eq(InqSaleInquiryProductSpu::getPdId, pdId)
                .ne(Objects.nonNull(inquiryProductId), InqSaleInquiryProductSpu::getInquiryProductId, inquiryProductId)
                .ne(InqSaleInquiryProductSpu::getIsQuoted, 2);
        if (count(queryWrapper) > 0) {
            throw new ServiceException(InqErrorCode.E92069);
        }
    }
}
