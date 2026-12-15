package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqPurInquiryProductQuotationMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPackageSaveReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryQuotationAddReqVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 采购询价单产品报价信息表(InqPurInquiryProductQuotation)表服务接口
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Service
public class InqPurInquiryProductQuotationService extends ServiceImpl<InqPurInquiryProductQuotationMapper, InqPurInquiryProductQuotation> {
    @Resource
    private InqPurInquiryQuotationLadderService inqPurInquiryQuotationLadderService;
    @Resource
    private InqPurInquiryQuotationPackageService inqPurInquiryQuotationPackageService;
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqSaleInquiryRelationService inqSaleInquiryRelationService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;

    @NotNull
    private static InqPurInquiryProductQuotation buildEmptyQuotation(SecurityUserInfo user, Long inquiryId,
                                                                     Long inquiryProductId, int spuType, boolean assignQuoter) {
        InqPurInquiryProductQuotation quotation = new InqPurInquiryProductQuotation();
        quotation.setId(IdWorker.getId());
        quotation.setInquiryId(inquiryId);
        quotation.setSpuPdType(spuType);
        quotation.setPdInfoId(inquiryProductId);
        quotation.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
        if (assignQuoter) {
            quotation.setPurchaseQuoterId(user.getOriginalUser().getUserId());
            quotation.setPurchaseQuoterName(user.getOriginalUser().getRealName());
        }
        quotation.setOrgId(user.getOrgId());
        return quotation;
    }

    public BaseResult<List<PdPriceSku>> ladder(Long quotationId) {
        InqPurInquiryProductQuotation quotation = getById(quotationId);
        if (Objects.isNull(quotation)) {
            return BaseResult.ofFail(InqErrorCode.E92001);
        }
        if (Objects.isNull(quotation.getSkuPdId())) {
            return BaseResult.ofFail(InqErrorCode.E92002);
        }
        return inqPurInquiryQuotationLadderService.getLadderPrice(quotation.getSkuPdId());
    }

    /**
     * 获取包装信息（产品档案 pd_package）
     *
     * @param quotationId 报价信息ID
     * @return 包装信息列表
     */
    public BaseResult<List<PdPackage>> packages(Long quotationId) {
        InqPurInquiryProductQuotation quotation = getById(quotationId);
        if (Objects.isNull(quotation)) {
            return BaseResult.ofFail(InqErrorCode.E92001);
        }
        if (Objects.isNull(quotation.getSkuPdId())) {
            return BaseResult.ofFail(InqErrorCode.E92002);
        }
        return inqPurInquiryQuotationPackageService.getPackage(quotation.getSkuPdId());
    }

    /**
     * 保存或更新包装信息
     *
     * @param reqVo 保存请求参数
     * @return 操作结果
     */
    public BaseResult<Object> savePackages(InqPurInquiryPackageSaveReqVo reqVo) {
        return inqPurInquiryQuotationPackageService.saveOrUpdatePackage(reqVo);
    }

    public Map<Long, List<InqPurInquiryProductQuotation>> quotationInfosMap(Set<Long> userIds, List<Long> pdInfoIds,
                                                                            List<Integer> quotationStatus, boolean needCal) {
        if (CollUtil.isEmpty(pdInfoIds)) {
            return new HashMap<>();
        }
        LambdaQueryWrapper<InqPurInquiryProductQuotation> queryWrapper = new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .in(InqPurInquiryProductQuotation::getPdInfoId, pdInfoIds);
        // userIds 过滤语义：这些人的报价行 + 系统生成的行（报价人为空，人人可见可认领）
        if (CollUtil.isNotEmpty(userIds)) {
            queryWrapper.and(w -> w.in(InqPurInquiryProductQuotation::getPurchaseQuoterId, userIds)
                    .or().isNull(InqPurInquiryProductQuotation::getPurchaseQuoterId));
        }
        if (CollUtil.isNotEmpty(quotationStatus)
                && !quotationStatus.contains(-1)
                && !quotationStatus.contains(BizInquiryProductQuotationStatusEnum.INVALID.getValue())) {
            queryWrapper.in(InqPurInquiryProductQuotation::getIsQuoted, quotationStatus);
        }
        // 必须显式按id升序：无ORDER BY时组内顺序由优化器选的索引决定（idx_pd_user按报价人排、NULL系统行靠前），
        // 插入/改id后计划一变顺序就翻；fork新行靠id-1插回原位也依赖稳定的id升序
        queryWrapper.orderByAsc(InqPurInquiryProductQuotation::getId);
        List<InqPurInquiryProductQuotation> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            return new HashMap<>();
        }
        List<Long> ids = list.stream().map(InqPurInquiryProductQuotation::getId).collect(Collectors.toList());
        Map<Long, Integer> attachmentMap = inqPurInquirySheetService.countSkuAttachment(ids);
        // 阶梯价/包装信息统一按报价行sku从产品档案获取（pd_price_sku/pd_package）
        List<Long> skuPdIdList = list.stream()
                .map(InqPurInquiryProductQuotation::getSkuPdId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, List<PdPriceSku>> ladderMapBySku = inqPurInquiryQuotationLadderService.listLadderMapBySkuPdIds(skuPdIdList);
        Map<Long, List<PdPackage>> packageMapBySku = inqPurInquiryQuotationPackageService.listPackageMapBySkuPdIds(skuPdIdList);
        list.forEach(quotation -> {
            // 三点数量
            Integer attachmentCount = attachmentMap.getOrDefault(quotation.getId(), 0) > 0 ? 1 : 0;
            Long skuPdId = quotation.getSkuPdId();
            List<PdPriceSku> ladderList = Objects.isNull(skuPdId) ? List.of()
                    : ladderMapBySku.getOrDefault(skuPdId, List.of());
            List<PdPackage> packageList = Objects.isNull(skuPdId) ? List.of()
                    : packageMapBySku.getOrDefault(skuPdId, List.of());
            Integer ladderCount = !ladderList.isEmpty() ? 1 : 0;
            Integer packageCount = !packageList.isEmpty() ? 1 : 0;
            quotation.setThreePointNumber(attachmentCount + packageCount + ladderCount);
            quotation.setLadderPriceNumber(ladderList.size());
            quotation.setPackingNumber(packageList.size());
            quotation.setLadderList(ladderList);
            quotation.setPackageList(packageList);
        });
        return list.stream().collect(Collectors.groupingBy(InqPurInquiryProductQuotation::getPdInfoId));
    }

    /**
     * 根据产品ID列表查询报价信息（不包含三点数量）
     * 过滤条件：销售指导价不为空 且 单价不为空
     *
     * @param pdInfoIds 产品ID列表
     * @return 报价信息Map，key为产品ID
     */
    public Map<Long, List<InqPurInquiryProductQuotation>> quotationInfosMapByPdInfoIds(List<Long> pdInfoIds) {
        if (CollUtil.isEmpty(pdInfoIds)) {
            return new HashMap<>();
        }
        // 排序与产品列表报价行保持一致：供货商升序、数量升序
        List<InqPurInquiryProductQuotation> list = list(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .in(InqPurInquiryProductQuotation::getPdInfoId, pdInfoIds)
                        .isNotNull(InqPurInquiryProductQuotation::getSaleGuidancePrice)
                        .isNotNull(InqPurInquiryProductQuotation::getUnitPrice)
                        .orderByAsc(InqPurInquiryProductQuotation::getSupplierId)
                        .orderByAsc(InqPurInquiryProductQuotation::getPdNumber)
        );
        if (CollUtil.isEmpty(list)) {
            return new HashMap<>();
        }
        return list.stream().collect(Collectors.groupingBy(InqPurInquiryProductQuotation::getPdInfoId));
    }

    /**
     * 根据采购询价单ID查询推荐产品报价（isRecommendQuotation=true）
     * 过滤条件：销售指导价不为空 且 单价不为空
     *
     * @param purInquiryIds 采购询价单ID列表
     * @return 报价信息Map，key为采购询价单ID
     */
    public Map<Long, List<InqPurInquiryProductQuotation>> queryRecommendQuotationByPurInquiryIds(List<Long> purInquiryIds) {
        if (CollUtil.isEmpty(purInquiryIds)) {
            return new HashMap<>();
        }
        List<InqPurInquiryProductQuotation> list = list(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .in(InqPurInquiryProductQuotation::getInquiryId, purInquiryIds)
                        .eq(InqPurInquiryProductQuotation::getIsRecommendQuotation, true)
                        .isNotNull(InqPurInquiryProductQuotation::getSaleGuidancePrice)
                        .isNotNull(InqPurInquiryProductQuotation::getUnitPrice)
        );
        if (CollUtil.isEmpty(list)) {
            return new HashMap<>();
        }
        return list.stream().collect(Collectors.groupingBy(InqPurInquiryProductQuotation::getInquiryId));
    }

    /**
     * 新增报价行；只有销售生成单按原逻辑预填报价人，手动新增单只记录制单人审计信息。
     *
     * @param inquiryProductSpu 采购询价产品卡
     * @param user              当前操作人
     * @param inquiryId         采购询价单主键
     * @param inquiryProductId  普通产品或推荐产品主键
     * @param spuType           产品类型
     * @param assignQuoter      是否按原销售生成单逻辑预填报价人
     * @return 新增报价行
     */
    public InqPurInquiryProductQuotation addQuotation(InqSaleInquiryProductSpu inquiryProductSpu,
                                                      SecurityUserInfo user, Long inquiryId, Long inquiryProductId, int spuType, boolean assignQuoter) {
        InqPurInquiryProductQuotation quotation = buildEmptyQuotation(
                user, inquiryId, inquiryProductId, spuType, assignQuoter);
        save(quotation);
        // 新增了报价行日志
        addQuotationLog(quotation, inquiryProductSpu, user);
        return quotation;
    }

    /**
     * 新增报价行并保存报价信息，报价人认领为当前操作人
     */
    public InqPurInquiryProductQuotation insert(InqPurInquiryQuotationAddReqVo reqVo,
                                                InqSaleInquiryProductSpu inquiryProductSpu, SecurityUserInfo user) {
        InqPurInquiryProductQuotation quotation = new InqPurInquiryProductQuotation();
        BeanUtil.copyProperties(reqVo, quotation);
        // 列表按id升序展示：fork新行取原行id之前最近的一个空闲id（即用户原来看到的位置）；
        // 一次批量探查50个候选id，内存下探找空位，避免逐条主键查询
        Long newId = IdWorker.getId();
        if (Objects.nonNull(reqVo.getQuotationId())) {
            newId = reqVo.getQuotationId() - 1;
            List<Long> candidates = new ArrayList<>(50);
            for (long i = newId; i > newId - 50; i--) {
                candidates.add(i);
            }
            Set<Long> occupiedIds = listByIds(candidates).stream()
                    .map(InqPurInquiryProductQuotation::getId)
                    .collect(Collectors.toSet());
            while (occupiedIds.contains(newId)) {
                newId--;
            }
            // 下探超出批量范围仍冲突（50个连续被占，极少见）才逐条兜底
            while (newId < candidates.get(candidates.size() - 1) && Objects.nonNull(getById(newId))) {
                newId--;
            }
        }
        quotation.setId(newId);
        if (Objects.isNull(quotation.getSpuPdType())) {
            quotation.setSpuPdType(0);
        }
        quotation.setPurchaseQuoterId(user.getOriginalUser().getUserId());
        quotation.setPurchaseQuoterName(user.getOriginalUser().getRealName());
        quotation.setIsQuoted(0);
        quotation.setOrgId(user.getOrgId());
        // 同产品报价行整体加行级锁后查重，把并发新增串行化（只锁冲突行等于没锁）
        list(new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .select(InqPurInquiryProductQuotation::getId)
                .eq(InqPurInquiryProductQuotation::getPdInfoId, quotation.getPdInfoId())
                .orderByAsc(InqPurInquiryProductQuotation::getId)
                .last("FOR UPDATE"));
        checkSupplierId(quotation.getSupplierId(), quotation.getPdInfoId(), quotation.getId(),
                quotation.getPdNumber(), quotation.getMeterUnitName());
        save(quotation);
        addQuotationLog(quotation, inquiryProductSpu, user);
        return quotation;
    }

    private void addQuotationLog(InqPurInquiryProductQuotation quotation, InqSaleInquiryProductSpu inquiryProductSpu, SecurityUserInfo user) {
        String actionTitle = "action.InqPurInquirySheet.addQuotation";
        String detailIdentifier = inquiryProductSpu.getPdCnName();
        // 手动记录操作日志
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(quotation.getInquiryId());
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName());
        changeLog.setDetailIdentifier(detailIdentifier);
        changeLog.setActionType(FieldChangeActionType.CREATE.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.fillField("addQuotation", "新增报价", "field.inquiry.addQuotation", FieldType.STRING);
        fieldChangeLogService.recordOperationLog(SimpleUserInfo.from(user), changeLog);
    }

    public void deleteByInquiryIds(List<Long> inquiryIds) {
        LambdaQueryWrapper<InqPurInquiryProductQuotation> queryWrapper = new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .in(InqPurInquiryProductQuotation::getInquiryId, inquiryIds);
        removeRelation(list(queryWrapper));
        remove(queryWrapper);
    }

    public void deleteByPdInfoIds(List<Long> pdInfoIdList) {
        LambdaQueryWrapper<InqPurInquiryProductQuotation> queryWrapper = new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .in(InqPurInquiryProductQuotation::getPdInfoId, pdInfoIdList);
        removeRelation(list(queryWrapper));
        remove(queryWrapper);
    }

    /**
     * 根据采购询价单id获取最后报价有效期
     *
     * @param purInquiryId 采购询价单id
     * @return 最后报价有效期
     */
    public Date getLastProductQuotationValidity(Long purInquiryId) {
        if (Objects.isNull(purInquiryId)) {
            return null;
        }

        List<InqPurInquiryProductQuotation> quotations = list(new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .eq(InqPurInquiryProductQuotation::getInquiryId, purInquiryId)
                .eq(InqPurInquiryProductQuotation::getIsQuoted, 1)
                .orderByDesc(InqPurInquiryProductQuotation::getQuotationValidity)
                .last("limit 1"));
        if (CollUtil.isNotEmpty(quotations)) {
            return quotations.get(0).getQuotationValidity();
        }
        return null;
    }

    /**
     * 删除报价信息关联关系
     *
     * @param list 报价信息列表
     */
    private void removeRelation(List<InqPurInquiryProductQuotation> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        List<Long> quotationIdList = list.stream().map(InqPurInquiryProductQuotation::getId).toList();
        inqSaleInquiryRelationService.deleteByQuotationIdList(quotationIdList);
    }

    /**
     * 校验报价行供货商重复（供货商、数量、单位三者均有值才校验）
     * <p>
     * 同一询价产品下若已存在“供货商+数量(pdNumber)+计量单位(meterUnitName)”全相同的其他报价行
     * （失效行除外）则不允许；三者任一为空不校验（同供货商不同数量允许新增）。
     * <p>
     * 调用前须先锁定同产品的报价行（见 InqPurInquiryPartialService#editQuotationField），
     * 否则并发下两个事务都查不到对方未提交的行；本查询用 FOR UPDATE 走当前读。
     *
     * @param supplierId    供货商id
     * @param pdInfoId      询价/推荐产品id
     * @param id            当前报价行id（排除自身）
     * @param pdNumber      数量（编辑后取值）
     * @param meterUnitName 计量单位（编辑后取值）
     */
    public void checkSupplierId(Long supplierId, Long pdInfoId, Long id, BigDecimal pdNumber, String meterUnitName) {
        if (Objects.isNull(supplierId) || Objects.isNull(pdNumber) || CharSequenceUtil.isBlank(meterUnitName)) {
            return;
        }
        // FOR UPDATE 走当前读：普通查询读的是本事务快照，两个窗口同时确认时会漏判对方已提交的行
        List<InqPurInquiryProductQuotation> conflictList = list(new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .select(InqPurInquiryProductQuotation::getId)
                .eq(InqPurInquiryProductQuotation::getPdInfoId, pdInfoId)
                .eq(InqPurInquiryProductQuotation::getSupplierId, supplierId)
                .eq(InqPurInquiryProductQuotation::getPdNumber, pdNumber)
                .eq(InqPurInquiryProductQuotation::getMeterUnitName, meterUnitName)
                .ne(InqPurInquiryProductQuotation::getId, id)
                .ne(InqPurInquiryProductQuotation::getIsQuoted, 2)
                .orderByAsc(InqPurInquiryProductQuotation::getId)
                .last("FOR UPDATE"));
        if (CollUtil.isNotEmpty(conflictList)) {
            throw new ServiceException(InqErrorCode.E92059);
        }
    }

    /**
     * 查询是否存在报价信息(含失效的询价产品报价信息)
     *
     * @param purInquiryIdList 采购询价单ID集合
     * @return 采购询价单ID对应的报价信息数量
     */
    public Long countQuotationByPurInquiryIdList(List<Long> purInquiryIdList) {
        LambdaQueryWrapper<InqPurInquiryProductQuotation> queryWrapper = new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .in(InqPurInquiryProductQuotation::getInquiryId, purInquiryIdList)
                .eq(InqPurInquiryProductQuotation::getIsQuoted, 1);
        return count(queryWrapper);
    }
}
