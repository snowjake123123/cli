package com.huake.erp.wms.service.app;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.dao.WmsPackingBaseMapper;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingParcelGroup;
import com.huake.erp.wms.entity.WmsPackingParcelGroupRelation;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.enums.WmsCheckStatusEnum;
import com.huake.erp.wms.enums.WmsPackingStatusEnum;
import com.huake.erp.wms.service.PackingPickSagaService;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.wms.service.WmsPackingOperationLockService;
import com.huake.erp.wms.service.WmsPackingParcelGroupRelationService;
import com.huake.erp.wms.service.WmsPackingParcelGroupService;
import com.huake.erp.wms.service.WmsPackingProductService;
import com.huake.erp.wms.vo.req.WmsMobileDoPackingReqVo;
import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import com.huake.erp.wms.vo.req.WmsPackingUpdateReq;
import com.huake.erp.wms.vo.req.WmsProductParcelGroupRelation;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvInfoRespVo;
import com.huake.erp.wms.vo.resp.WmsMobilePackingDetailResp;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPageVo;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPdParcelsResp;
import com.huake.erp.wms.vo.resp.WmsPackingMarkVo;
import com.huake.erp.wms.vo.resp.WmsPackingProductResp;
import com.huake.erp.wms.vo.search.WmsPackingQueryReq;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 手机端-拣配包装单基础信息表(WmsPackingBase)表服务实现类
 *
 * @author jiangzc
 * @since 2024-01-23
 */

@Slf4j
@Service
public class WmsMobilePackingBaseService extends ServiceImpl<WmsPackingBaseMapper, WmsPackingBase> {

    @Resource
    private WmsPackingBaseService packingBaseService;

    @Resource
    private WmsPackingParcelGroupService packingParcelService;
    @Resource
    private WmsPackingParcelGroupRelationService packingParcelRelationService;
    @Resource
    private WmsPackingProductService packingProductService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsPackingOperationLockService packingOperationLockService;
    @Resource
    private PackingPickSagaService packingPickSagaService;
    @Resource
    private WmsMobileInvInfoAssembler wmsMobileInvInfoAssembler;
    @Resource
    private SysUserService sysUserService;

    /**
     * 手机端-拣配包装单分页列表
     *
     * @param req 手机端分页查询条件
     * @return 拣配包装单分页结果
     */
    public BaseResult<Page<WmsMobilePackingPageVo>> mobilePageList(WmsPackingQueryReq req) {
        if (ObjectUtil.isNotNull(req.getOrderTimeEnd())) {
            req.setOrderTimeEnd(DateUtil.endOfDay(req.getOrderTimeEnd()));
        }
        Page<WmsMobilePackingPageVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        return BaseResult.ofSuccess(baseMapper.mobilePageList(req, SecurityUtil.getUser().getOrgId(), page));
    }

    /**
     * 手机端-获取拣配包装单详情
     *
     * @param packingId 拣配包装单 ID
     * @return 手机端拣配包装单详情
     */
    public BaseResult<WmsMobilePackingDetailResp> detail(Long packingId) {
        WmsMobilePackingDetailResp detailResp = new WmsMobilePackingDetailResp();
        WmsPackingBase packingBase = baseMapper.selectById(packingId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (ObjectUtil.isNull(packingBase)
                || !Objects.equals(packingBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_EXIST);
        }
        WmsMobilePackingDetailResp.WmsMobilePackingBase mobilePackingBase = new WmsMobilePackingDetailResp.WmsMobilePackingBase();
        BeanUtil.copyProperties(packingBase, mobilePackingBase);
        if (Objects.equals(packingBase.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
            mobilePackingBase.setCreateName(systemCreator);
        }
        if (ObjectUtil.isNotNull(packingBase.getFollowerId())) {
            SysUser follower = sysUserService.getById(packingBase.getFollowerId());
            if (ObjectUtil.isNotNull(follower)) {
                mobilePackingBase.setFollowerName(follower.getRealName());
            }
        }
        detailResp.setPackingBase(mobilePackingBase);

        List<WmsPackingProductResp> productRespList = packingBaseService.getWmsPackingProductResps(packingId);
        List<WmsMobilePackingDetailResp.WmsMobilePackingProductResp> products = new ArrayList<>();
        for (WmsPackingProductResp wmsPackingProductResp : productRespList) {
            WmsMobilePackingDetailResp.WmsMobilePackingProductResp mobilePackingProducts = new WmsMobilePackingDetailResp.WmsMobilePackingProductResp();
            BeanUtil.copyProperties(wmsPackingProductResp, mobilePackingProducts);
            products.add(mobilePackingProducts);
        }
        detailResp.setProducts(products);

        List<WmsPackingUpdateParcelGroup> parcelGroups = baseMapper.findParcelGroupsByPackingId(packingId);
        detailResp.setParcels(parcelGroups);

        Long markSourceOrderId = packingBase.getMarkSourceOrderId();
        if (ObjectUtil.isNotEmpty(markSourceOrderId)) {
            BizExportMarkVo markVo = packingBaseService.getMarkVo(markSourceOrderId, packingBase);
            detailResp.setLogistics(markVo);
        }

        return BaseResult.ofSuccess(detailResp);
    }

    /**
     * 获取拣配包装单码号
     *
     * @param packingId 拣配包装单 ID
     * @return 码号列表
     */
    public BaseResult<List<WmsPackingMarkVo>> marks(Long packingId) {
        return packingBaseService.marks(packingId);
    }

    /**
     * 查询指定拣配产品已关联的包裹。
     *
     * @param packingId 拣配包装单 ID
     * @param packingProductId 拣配产品行 ID
     * @return 产品包裹信息
     */
    public BaseResult<List<WmsMobilePackingPdParcelsResp>> parcels(Long packingId, Long packingProductId) {
        return BaseResult.ofSuccess(packingBaseService.parcelsByPdId(packingId, packingProductId));
    }

    /**
     * 手机端-查看拣配包装单产品的仓库仓位信息（含批次）。
     *
     * <p>按请求产品解析包装单产品行后逐行复用 PC 查看仓库仓位查询，再重组为移动端
     * "产品 SKU 卡 → 仓位 → 批次卡片"结构（与 PC 的 skuTabs+allocationItems 结构不同，
     * 批次卡片携带系统批次、外部批次、批次来源与拣货数量）。</p>
     *
     * @param packingId 拣配包装单id
     * @param pdIds     产品id集合
     * @return 每个有分配明细的 SKU 的产品卡列表
     */
    public BaseResult<List<WmsMobileInvInfoRespVo>> invInfos(Long packingId, List<Long> pdIds) {
        log.info("手机端查看拣配包装单产品仓库仓位信息，packingId：{}，pdIds：{}", packingId, pdIds);
        // 1. 校验拣配包装单存在。
        if (ObjectUtil.isNull(baseMapper.selectById(packingId))) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_EXIST);
        }
        if (CollUtil.isEmpty(pdIds)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        // 2. 按请求产品逐行复用 PC 查看仓库仓位查询（allocationItems 含批次明细）。
        List<WmsPackingProduct> products = packingProductService.getPackingProductInfos(packingId);
        List<WmsAllocatedInventoryWarehouseRespVo> respVoList = new ArrayList<>();
        for (WmsPackingProduct product : products) {
            if (!pdIds.contains(product.getPdId())) {
                continue;
            }
            BaseResult<WmsAllocatedInventoryWarehouseRespVo> rowResult =
                    packingBaseService.queryPdInfoFromPosition(packingId, product.getPackingProductId());
            if (rowResult != null && rowResult.isSuccess() && rowResult.getData() != null) {
                respVoList.add(rowResult.getData());
            }
        }
        // 3. PC 结构重组为移动端产品 SKU 卡结构（产品→仓位→批次）。
        List<WmsMobileInvInfoRespVo> cards = wmsMobileInvInfoAssembler.toMobileInvInfos(respVoList);
        log.info("手机端查看拣配包装单产品仓库仓位信息完成，packingId：{}，返回产品卡数：{}", packingId, cards.size());
        return BaseResult.ofSuccess(cards);
    }

    /**
     * 手机端整单打包。
     *
     * @param req 手机端打包请求
     * @return 处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> packing(WmsMobileDoPackingReqVo req) {
        WmsPackingBase packingBase = packingBaseService.getById(req.getPackingId());
        if (ObjectUtil.isNull(packingBase)) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_EXIST);
        }
        guardPackingMutation(packingBase);
        //校验状态必须为跳过检验/免检/已通过，才能打包裹
        if ((WmsCheckStatusEnum.UN_INSPECTION.getValue().equals(packingBase.getCheckStatus())
                || WmsCheckStatusEnum.SUBMITTED_INSPECTION.getValue().equals(packingBase.getCheckStatus()))) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_UN_TESTED);
        }

        List<WmsPackingParcelGroup> packingParcels = new ArrayList<>();
        Map<Long, List<WmsProductParcelGroupRelation>> relationMap = new HashMap<>();
        Map<Long, Integer> groupCopyNumMap = new HashMap<>();
        List<WmsPackingUpdateParcelGroup> parcelGroups = req.getParcels();
        if (CollUtil.isNotEmpty(parcelGroups)) {
            for (WmsPackingUpdateParcelGroup parcelGroup : parcelGroups) {
                //存储包裹信息
                WmsPackingParcelGroup packingParcelGroup = new WmsPackingParcelGroup();
                BeanUtil.copyProperties(parcelGroup, packingParcelGroup);
                long parcelId = IdWorker.getId();
                packingParcelGroup.setParcelGroupId(parcelId);
                if (ObjectUtil.isNotNull(packingParcelGroup.getHeight()) && ObjectUtil.isNotNull(packingParcelGroup.getWidth())
                        && ObjectUtil.isNotNull(packingParcelGroup.getLength())) {
                    BigDecimal volume = packingParcelGroup.getWidth().multiply(packingParcelGroup.getLength())
                            .multiply(packingParcelGroup.getHeight()).divide(NumberConstants.DECIMAL_ONE_BILLION);
                    packingParcelGroup.setVolume(volume.toPlainString());
                }
                packingParcels.add(packingParcelGroup);
                if (CollUtil.isNotEmpty(parcelGroup.getRelations())) {
                    relationMap.put(packingParcelGroup.getParcelGroupId(), parcelGroup.getRelations());
                }
                groupCopyNumMap.put(parcelGroup.getParcelGroupId(), packingParcelGroup.getParcelGroupCopyNum());

            }
        }

        packingParcelService.saveOrUpdateBatch(packingParcels);
        //新增关联信息
        List<WmsPackingParcelGroupRelation> relationList = new ArrayList<>();
        Set<Long> parcelIds = relationMap.keySet();
        for (Long parcelId : parcelIds) {
            List<WmsProductParcelGroupRelation> productParcelRelations = relationMap.get(parcelId);
            for (WmsProductParcelGroupRelation productParcelRelation : productParcelRelations) {
                WmsPackingParcelGroupRelation entity = new WmsPackingParcelGroupRelation();
                entity.setPackingProductId(productParcelRelation.getPackingProductId());
                entity.setParcelGroupId(parcelId);
                entity.setPackingNum(productParcelRelation.getPackingNum());
                relationList.add(entity);
            }
        }
        packingParcelRelationService.saveBatch(relationList);

        //修改产品打包状态
        List<Long> packingProductIds = relationList.stream().map(WmsPackingParcelGroupRelation::getPackingProductId).toList();

        List<WmsPackingParcelGroupRelation> newRelations = packingParcelRelationService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>()
                        .in(WmsPackingParcelGroupRelation::getPackingProductId, packingProductIds));
        Map<Long, BigDecimal> collect = newRelations.stream()
                .collect(Collectors.toMap(
                        relation -> relation.getPackingProductId(),
                        relation -> relation.getPackingNum()
                                .multiply(BigDecimal.valueOf(groupCopyNumMap.getOrDefault(relation.getParcelGroupId(), 1))),
                        BigDecimal::add));

        List<WmsPackingProduct> wmsPackingProducts = packingProductService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsPackingProduct>()
                        .in(WmsPackingProduct::getPackingProductId, packingProductIds));

        packingParcelRelationService.buildProductionPackingStatus(wmsPackingProducts, collect);
        packingProductService.updateBatchById(wmsPackingProducts);

        return BaseResult.ofSuccess();
    }

    /**
     * 删除包裹 （包裹内所有产品的打包都没有）
     *
     * @param parcelId 包裹组 ID
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delParcel(Long parcelId) {
        //查询是否存在包裹信息
        WmsPackingParcelGroup parcel = packingParcelService.getBaseMapper().selectById(parcelId);
        if (ObjectUtil.isNull(parcel)) {
            return BaseResult.ofFail(WmsErrorCode.PARCEL_NOT_EXIST);
        }

        //获取到本次删除的包裹原有信息
        List<WmsPackingParcelGroupRelation> deletedRelations = packingParcelRelationService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>()
                        .in(WmsPackingParcelGroupRelation::getParcelGroupId, parcelId));
        //本次删除的包裹中产品与数量的对比
        Map<Long, BigDecimal> collect = deletedRelations.stream().
                collect(Collectors.toMap(WmsPackingParcelGroupRelation::getPackingProductId,
                        WmsPackingParcelGroupRelation::getPackingNum, BigDecimal::add));
        List<Long> packingProductIds = deletedRelations.stream().map(WmsPackingParcelGroupRelation::getPackingProductId).toList();
        //获取到需要修改的产品信息列表
        List<WmsPackingProduct> wmsPackingProducts = packingProductService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsPackingProduct>()
                        .in(WmsPackingProduct::getPackingProductId, packingProductIds));
        List<Long> packingIds = wmsPackingProducts.stream().map(WmsPackingProduct::getPackingId)
                .filter(Objects::nonNull).distinct().toList();
        if (packingIds.size() != 1) {
            throw new ServiceException(WmsErrorCode.WMS_PARCEL_PACKING_INVALID, parcelId);
        }
        WmsPackingBase packingBase = packingBaseService.getById(packingIds.get(0));
        if (packingBase == null) {
            throw new ServiceException(WmsErrorCode.PACKING_NOT_EXIST);
        }
        guardPackingMutation(packingBase);
        //对比做修改操作
        if (CollUtil.isNotEmpty(wmsPackingProducts)) {
            for (WmsPackingProduct wmsPackingProduct : wmsPackingProducts) {
                BigDecimal deleteNums = collect.get(wmsPackingProduct.getPackingProductId());
                if (NumberUtil.isGreater(wmsPackingProduct.getPackingNum(), deleteNums)) {
                    wmsPackingProduct.setPackingNum(AmountUtil.subtractSevenPlaces(wmsPackingProduct.getPackingNum(), deleteNums));
                    wmsPackingProduct.setPackingStatus(WmsPackingStatusEnum.PART_PACKING.getValue());
                } else {
                    wmsPackingProduct.setPackingNum(BigDecimal.ZERO);
                    wmsPackingProduct.setPackingStatus(WmsPackingStatusEnum.UN_PACKING.getValue());
                }
            }
        }
        //修改产品打包状态
        packingProductService.updateBatchById(wmsPackingProducts);

        //删除包裹信息
        packingParcelService.getBaseMapper().delete(new LambdaQueryWrapper<WmsPackingParcelGroup>()
                .eq(WmsPackingParcelGroup::getParcelGroupId, parcelId));
        //删除包裹与产品关联信息
        packingParcelRelationService.getBaseMapper().delete(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>()
                .in(WmsPackingParcelGroupRelation::getParcelGroupId, parcelId));


        return BaseResult.ofSuccess();
    }

    /**
     * 锁定手机端待修改的拣配单，并阻断已登记动作 7 或非未完成状态。
     *
     * @param packingBase 待修改的拣配包装单
     */
    private void guardPackingMutation(WmsPackingBase packingBase) {
        packingOperationLockService.acquire(packingBase.getTenantId(), packingBase.getOrgId(),
                packingBase.getPackingId());
        WmsPackingBase current = packingBaseService.getById(packingBase.getPackingId());
        if (current == null) {
            throw new ServiceException(WmsErrorCode.PACKING_NOT_EXIST);
        }
        if (packingPickSagaService.isProcessing(current.getPackingId())) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(current.getBillStatus())) {
            throw new ServiceException(WmsErrorCode.PACKING_NOT_ALLOWED_SUBMIT);
        }
    }

    /**
     * 发起手机端拣配送检。
     *
     * @param updateReq 拣配包装单送检数据
     * @return 送检结果
     */
    public BaseResult<Boolean> inspection(WmsPackingUpdateReq updateReq) {
        //todo  业务逻辑存在问题，手机端不能在选择产品那里送检，只会部分产品送检
        return packingBaseService.inspection(updateReq);
    }

    /**
     * 更新拣配包装单
     *
     * @param updateReq 拣配包装单修改数据
     * @return 修改结果
     */
    public BaseResult<Object> updatePackingInfo(WmsPackingUpdateReq updateReq) {
        return packingBaseService.updatePackingInfo(updateReq);
    }

    /**
     * 提交拣配包装单
     *
     * @param updateReq 拣配包装单提交数据
     * @return 提交结果
     */
    public BaseResult<Object> submit(WmsPackingUpdateReq updateReq) {
        return packingBaseService.submit(updateReq);
    }
}

