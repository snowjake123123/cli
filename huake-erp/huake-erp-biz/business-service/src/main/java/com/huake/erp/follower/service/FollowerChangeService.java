package com.huake.erp.follower.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.dao.BizDomesticOrderBaseMapper;
import com.huake.erp.business.dao.BizExportOrderBaseMapper;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseReqVo;
import com.huake.erp.business.vo.req.BizExportOrderSelVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizExportOrderVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.follower.dao.FollowerChangeMapper;
import com.huake.erp.follower.enums.FollowerErrorCode;
import com.huake.erp.follower.vo.req.FollowerChangeReqVo;
import com.huake.erp.follower.vo.req.SaleOrderFollowerItem;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 变更跟单员服务
 * 同步修改销售订单与下游单据的跟单员字段为新跟单员
 * <p>
 * 性能优化：
 * 1. 使用临时表 tmp_follower_pairs（MEMORY引擎）存储 (saleOrderId, originalFollowerId) 对，
 *    12 个 UPDATE 均通过 INNER JOIN 临时表关联，避免每次都构建 UNION ALL 派生表。
 *    MEMORY引擎使用HASH索引，等值查找O(1)，比InnoDB B-tree更快。
 * 2. 会话级批量优化：批量UPDATE期间关闭 unique_checks 和 foreign_key_checks，
 *    减少InnoDB二级索引检查和外键约束检查开销，UPDATE完成后恢复。
 * 3. 所有UPDATE在同一个事务内执行，仅需一次fsync，性能远优于多事务并行方案。
 *
 * @author system
 * @since 2026-05-06
 */
@Slf4j
@Service
public class FollowerChangeService {

    @Resource
    private FollowerChangeMapper followerChangeMapper;

    @Resource
    private FollowerUserService followerUserService;

    @Resource
    private BizDomesticOrderBaseMapper domesticOrderBaseMapper;

    @Resource
    private BizExportOrderBaseMapper exportOrderBaseMapper;

    /**
     * 变更跟单员（支持批量）
     * <p>
     * 支持两种模式：
     * - editType=1（勾选修改）：直接使用前端传入的 saleOrders 列表
     * - editType=2（按筛选条件修改全部）：根据筛选条件查询销售订单，构建 SaleOrderFollowerItem 列表
     * <p>
     * 校验逻辑：
     * 1. 销售订单数量超出1000，拦截提示
     * 2. 新跟单员不为空且被禁用时，校验失败
     * <p>
     * 执行逻辑：
     * - 将 (saleOrderId, originalFollowerId) 对写入临时表（MEMORY引擎）
     * - 开启会话级批量优化（关闭 unique_checks / foreign_key_checks）
     * - 修改内销订单/出口订单跟单员字段为新跟单员
     * - 当 syncAll=true：所有下游单据直接更新
     * - 当 syncAll=false：下游单据按每个销售订单配对匹配原跟单员，仅当跟单员等于原跟单员时才修改
     * - 恢复会话级优化设置 + 清理临时表
     *
     * @param reqVo 变更请求参数
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> changeFollower(FollowerChangeReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();

        Integer saleOrderType = reqVo.getSaleOrderType();
        Long newFollowerId = reqVo.getNewFollowerId();
        boolean syncAll = Boolean.TRUE.equals(reqVo.getSyncAllDownstream());

        // 1. 根据 editType 构建销售订单列表
        List<SaleOrderFollowerItem> saleOrders = buildSaleOrderItems(reqVo, user);
        if (saleOrders == null) {
            return BaseResult.ofFail(FollowerErrorCode.CHANGE_FOLLOWER_LIMIT_EXCEEDED);
        }
        if (CollUtil.isEmpty(saleOrders)) {
            return BaseResult.ofSuccess();
        }

        // 2. 校验：销售订单数量超出1000
        if (saleOrders.size() > 1000) {
            return BaseResult.ofFail(FollowerErrorCode.CHANGE_FOLLOWER_LIMIT_EXCEEDED);
        }

        // 3. 校验：新跟单员不为空且被禁用
        if (newFollowerId != null && followerUserService.isUserDisabled(newFollowerId, orgId)) {
            return BaseResult.ofFail(FollowerErrorCode.CHANGE_FOLLOWER_DISABLED);
        }

        // 当syncAll=false时，下游单据需要按每个销售订单配对匹配原跟单员才修改
        // 当syncAll=true时，下游单据全部修改，不匹配原跟单员
        boolean matchOriginal = !syncAll;

        int totalUpdated = 0;

        try {
            // 4. 创建临时表并写入配对数据（MEMORY引擎 + HASH索引，一次性构建，12个UPDATE共用）
            followerChangeMapper.createTempFollowerPairsTable();
            followerChangeMapper.batchInsertFollowerPairs(saleOrders);

            // 5. 开启会话级批量优化（关闭 unique_checks / foreign_key_checks，减少索引和外键检查开销）
            followerChangeMapper.setBulkOptimizationsOn();

            // 6. 修改销售订单（内销/出口）的跟单员，销售订单自身不匹配原跟单员，始终更新
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(saleOrderType)) {
                totalUpdated += followerChangeMapper.updateDomesticOrderFollower(newFollowerId);
            } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(saleOrderType)) {
                totalUpdated += followerChangeMapper.updateExportOrderFollower(newFollowerId);
            } else {
                return BaseResult.ofFail("不支持的订单类型");
            }

            // 7. 修改下游单据的跟单员（共10个下游单据，10次SQL调用）
            // 7.1 供货计划单
            totalUpdated += followerChangeMapper.updateSupplyPlanFollower(
                    saleOrderType, newFollowerId, matchOriginal);

            // 7.2 采购订单
            totalUpdated += followerChangeMapper.updatePurchaseOrderFollower(
                    newFollowerId, matchOriginal);

            // 7.3 入库提醒单（通过采购订单关联）
            totalUpdated += followerChangeMapper.updateInventoryReminderFollower(
                    saleOrderType, newFollowerId, matchOriginal);

            // 7.4 工厂发货单（通过采购订单关联）
            totalUpdated += followerChangeMapper.updateFactoryInvoiceFollower(
                    saleOrderType, newFollowerId, matchOriginal);

            // 7.5 采购入库单
            totalUpdated += followerChangeMapper.updateEntryFollower(
                    newFollowerId, matchOriginal);

            // 7.6 出运计划单
            totalUpdated += followerChangeMapper.updateInvoiceFollower(
                    saleOrderType, newFollowerId, matchOriginal);

            // 7.7 报关单证
            totalUpdated += followerChangeMapper.updateDeclarationDocumentsFollower(
                    newFollowerId, matchOriginal);

            // 7.8 拣配包装单
            totalUpdated += followerChangeMapper.updatePackingFollower(
                    saleOrderType, newFollowerId, matchOriginal);

            // 7.9 销售出库单
            totalUpdated += followerChangeMapper.updateOutboundFollower(
                    saleOrderType, newFollowerId, matchOriginal);

            // 7.10 物流结算单
            totalUpdated += followerChangeMapper.updateSettlementFollower(
                    saleOrderType, newFollowerId, matchOriginal);

        } finally {
            // 8. 恢复会话级优化设置（无论成功失败都要恢复，避免影响连接池复用后的其他请求）
            try {
                followerChangeMapper.setBulkOptimizationsOff();
            } catch (Exception e) {
                log.warn("恢复会话级优化设置失败", e);
            }
            // 9. 清理临时表（无论成功失败都要清理，避免连接池复用时残留）
            try {
                followerChangeMapper.dropTempFollowerPairsTable();
            } catch (Exception e) {
                log.warn("清理临时表 tmp_follower_pairs 失败", e);
            }
        }

        log.info("变更跟单员完成: saleOrderCount={}, saleOrderType={}, newFollowerId={}, syncAll={}, matchOriginal={}, totalUpdated={}, editType={}",
                saleOrders.size(), saleOrderType, newFollowerId, syncAll, matchOriginal, totalUpdated, reqVo.getEditType());

        return BaseResult.ofSuccess();
    }

    /**
     * 根据editType构建销售订单列表
     * <p>
     * editType=1：直接使用前端传入的 saleOrders 列表
     * editType=2：根据筛选条件查询销售订单，提取订单ID和当前跟单员ID
     *
     * @param reqVo 请求参数
     * @param user   当前用户
     * @return 销售订单列表，null表示校验失败
     */
    private List<SaleOrderFollowerItem> buildSaleOrderItems(FollowerChangeReqVo reqVo, SecurityUserInfo user) {
        Integer saleOrderType = reqVo.getSaleOrderType();

        if (Integer.valueOf(1).equals(reqVo.getEditType())) {
            // editType=1：勾选修改，使用前端传入的saleOrders
            if (CollUtil.isEmpty(reqVo.getSaleOrders())) {
                return null;
            }
            return reqVo.getSaleOrders();
        }

        // editType=2：按筛选条件修改全部
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(saleOrderType)) {
            return buildDomesticSaleOrderItems(reqVo.getDomesticReqVo(), user);
        } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(saleOrderType)) {
            return buildExportSaleOrderItems(reqVo.getExportReqVo(), user);
        }
        return null;
    }

    /**
     * 根据内销订单筛选条件查询并构建SaleOrderFollowerItem列表
     */
    private List<SaleOrderFollowerItem> buildDomesticSaleOrderItems(BizDomesticOrderBaseReqVo reqVo, SecurityUserInfo user) {
        if (reqVo == null) {
            return null;
        }
        // 参考BizDomesticOrderBaseService.updateBatchCoordinator的处理方式
        if (Objects.nonNull(reqVo.getOrderTimeEnd())) {
            reqVo.setOrderTimeEnd(DateUtil.endOfDay(reqVo.getOrderTimeEnd()));
        }
        reqVo.setOrgId(user.getOrgId());
        List<BizDomesticOrderBasePageVo> list = domesticOrderBaseMapper.findList(reqVo, user.getUserId());
        if (CollUtil.isEmpty(list)) {
            return new ArrayList<>();
        }
        return list.stream().map(vo -> {
            SaleOrderFollowerItem item = new SaleOrderFollowerItem();
            item.setSaleOrderId(vo.getOrderId());
            item.setOriginalFollowerId(vo.getFollowerId());
            return item;
        }).toList();
    }

    /**
     * 根据出口订单筛选条件查询并构建SaleOrderFollowerItem列表
     */
    private List<SaleOrderFollowerItem> buildExportSaleOrderItems(BizExportOrderSelVo reqVo, SecurityUserInfo user) {
        if (reqVo == null) {
            return null;
        }
        // 参考BizExportOrderBaseService.updateBatchCoordinator的处理方式
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (Objects.nonNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.offsetDay(reqVo.getCreateTimeEnd(), 1));
        }
        Page<BizExportOrderVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
        IPage<BizExportOrderVo> result = exportOrderBaseMapper.pageExportOrder(page, reqVo);
        if (CollUtil.isEmpty(result.getRecords())) {
            return new ArrayList<>();
        }
        return result.getRecords().stream().map(vo -> {
            SaleOrderFollowerItem item = new SaleOrderFollowerItem();
            item.setSaleOrderId(vo.getId());
            item.setOriginalFollowerId(vo.getFollowerId());
            return item;
        }).toList();
    }
}
