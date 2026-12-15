package com.huake.erp.asset.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.asset.dao.AssetInfoMgrMapper;
import com.huake.erp.asset.dao.AssetReceiveDetailMapper;
import com.huake.erp.asset.dao.AssetReceiveOrderMapper;
import com.huake.erp.asset.dao.AssetReturnDetailMapper;
import com.huake.erp.asset.entity.AssetDisposeDetail;
import com.huake.erp.asset.entity.AssetDisposeOrder;
import com.huake.erp.asset.entity.AssetInfoMgr;
import com.huake.erp.asset.entity.AssetReceiveDetail;
import com.huake.erp.asset.entity.AssetReceiveOrder;
import com.huake.erp.asset.entity.AssetReturnDetail;
import com.huake.erp.asset.entity.AssetReturnOrder;
import com.huake.erp.asset.enums.AssetStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.AssetErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 资产档案回写（领用/归还/处置审批通过后改写 asset_info_mgr）
 * <p>
 * 全部走「条件更新」而不是先查后改：状态列既是业务结果又是并发闸门，两个单据同时通过时，
 * 后落库的那条会因 where 里的原状态不成立而更新 0 行，由本类抛错、调用方整单回滚，
 * 不会出现「一张档案被两张单据同时改写」。
 * <p>
 * 本类只在审批回调里跑，登录人是审批人而非制单人，故组织一律取单据行上的 orgId，不取登录人；
 * 也不做数据权限判定——能通过审批回调说明单据本身已合规。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Slf4j
@Service
public class AssetArchiveWriteBackService {

    private static final Integer RETURN_NUM_ONE = 1;
    private static final Integer WRITEBACK_NONE = 0;
    private static final Integer WRITEBACK_DONE = 1;

    @Resource
    private AssetInfoMgrMapper assetInfoMgrMapper;
    @Resource
    private AssetReturnDetailMapper assetReturnDetailMapper;
    @Resource
    private AssetReceiveDetailMapper assetReceiveDetailMapper;
    @Resource
    private AssetReceiveOrderMapper assetReceiveOrderMapper;

    /**
     * 领用通过：在库转在用，并把领用单上的领用人/使用人/领用日期/预计归还日期/存放地点写入档案。
     * 使用人未填时显式置空（updateById 会跳过 null，档案会残留上一任使用人）。
     *
     * @param order 审核通过的领用单
     * @param rows  该单的领用明细
     */
    public void receiveToInUse(AssetReceiveOrder order, List<AssetReceiveDetail> rows) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        int affected = 0;
        for (AssetReceiveDetail row : rows) {
            affected += assetInfoMgrMapper.update(null, new LambdaUpdateWrapper<AssetInfoMgr>()
                    .set(AssetInfoMgr::getAssetStatus, AssetStatusEnum.IN_USE.getValue())
                    .set(AssetInfoMgr::getReceiveUserId, order.getReceiveUserId())
                    .set(AssetInfoMgr::getReceiveUserName, order.getReceiveUserName())
                    .set(AssetInfoMgr::getReceiveDeptId, order.getReceiveDeptId())
                    .set(AssetInfoMgr::getReceiveDeptName, order.getReceiveDeptName())
                    .set(AssetInfoMgr::getUseUserId, order.getUseUserId())
                    .set(AssetInfoMgr::getUseUserName, order.getUseUserName())
                    .set(AssetInfoMgr::getUseDeptId, order.getUseDeptId())
                    .set(AssetInfoMgr::getUseDeptName, order.getUseDeptName())
                    .set(AssetInfoMgr::getReceiveDate, order.getReceiveDate())
                    .set(AssetInfoMgr::getExpectReturnDate, order.getExpectReturnDate())
                    .set(AssetInfoMgr::getLocation, row.getLocation())
                    .eq(AssetInfoMgr::getAssetId, row.getAssetId())
                    .eq(AssetInfoMgr::getOrgId, order.getOrgId())
                    .eq(AssetInfoMgr::getAssetStatus, AssetStatusEnum.IN_STOCK.getValue()));
        }
        if (affected != rows.size()) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_ASSET_STATUS_CHANGED);
        }
    }

    /**
     * 归还通过的整套回写：先按行认领，再改档案状态，最后给领用侧记账。
     * <p>
     * 事务边界刻意放在本方法上，而不是放在归还单的 {@code approved} 回调上：回调是以
     * {@code this::approved} 这种自引用交给框架的，走不到 Spring 代理，注解不会生效；
     * 跨 Bean 调用本类才拿得到代理。
     * <p>
     * 认领（writeback_flag 0→1 的条件更新）放在最前面，是为了让「重复回调」无事可做：
     * 框架重试或同一单被并发回调两次时，第二次认领不到任何行，既不会再改写一次档案状态，
     * 也不会把 returned_num 重复累加。
     *
     * @param order 审核通过的归还单
     * @param rows  该单的归还明细
     */
    @Transactional(rollbackFor = Exception.class)
    public void returnApproved(AssetReturnOrder order, List<AssetReturnDetail> rows) {
        List<AssetReturnDetail> claimed = claimRows(order, rows);
        if (CollUtil.isEmpty(claimed)) {
            return;
        }
        returnToInStock(order, claimed);
        accumulateReturnedNum(order, claimed);
    }

    /**
     * 按行认领回写：条件更新把 writeback_flag 从 0 翻成 1，翻得动才算本次要处理的行。
     * 落库时该列恒为 0（见归还单明细重建），所以这里不需要再兼容 null
     *
     * @param order 归还单
     * @param rows  该单的归还明细
     * @return 本次认领到的行
     */
    private List<AssetReturnDetail> claimRows(AssetReturnOrder order, List<AssetReturnDetail> rows) {
        if (CollUtil.isEmpty(rows)) {
            return new ArrayList<>();
        }
        List<AssetReturnDetail> claimed = new ArrayList<>(rows.size());
        for (AssetReturnDetail row : rows) {
            int taken = assetReturnDetailMapper.update(null, new LambdaUpdateWrapper<AssetReturnDetail>()
                    .set(AssetReturnDetail::getWritebackFlag, WRITEBACK_DONE)
                    .eq(AssetReturnDetail::getReturnDetailId, row.getReturnDetailId())
                    .eq(AssetReturnDetail::getOrgId, order.getOrgId())
                    .eq(AssetReturnDetail::getWritebackFlag, WRITEBACK_NONE));
            if (taken > 0) {
                claimed.add(row);
            }
        }
        return claimed;
    }

    /**
     * 在用转回在库，并清空档案上的领用/使用痕迹（领用人、使用人、领用日期、预计归还日期），
     * 存放地点改写为归还单明细上的归还位置。
     * <p>
     * 这里必须显式 {@code set(..., null)}：档案的这些列是上一任领用留下的事实，归还后就该没有，
     * 留着会让已经还回仓库的资产继续挂着领用人。验收结果为损坏/丢失时同样转回在库，
     * 报修或处置由各自的单据发起，归还单不代做（也不自动生成）。
     *
     * @param order 审核通过的归还单
     * @param rows  本次认领到的归还明细
     */
    private void returnToInStock(AssetReturnOrder order, List<AssetReturnDetail> rows) {
        int affected = 0;
        for (AssetReturnDetail row : rows) {
            affected += assetInfoMgrMapper.update(null, new LambdaUpdateWrapper<AssetInfoMgr>()
                    .set(AssetInfoMgr::getAssetStatus, AssetStatusEnum.IN_STOCK.getValue())
                    .set(AssetInfoMgr::getReceiveUserId, null)
                    .set(AssetInfoMgr::getReceiveUserName, null)
                    .set(AssetInfoMgr::getReceiveDeptId, null)
                    .set(AssetInfoMgr::getReceiveDeptName, null)
                    .set(AssetInfoMgr::getUseUserId, null)
                    .set(AssetInfoMgr::getUseUserName, null)
                    .set(AssetInfoMgr::getUseDeptId, null)
                    .set(AssetInfoMgr::getUseDeptName, null)
                    .set(AssetInfoMgr::getReceiveDate, null)
                    .set(AssetInfoMgr::getExpectReturnDate, null)
                    .set(AssetInfoMgr::getLocation, row.getReturnPosition())
                    .eq(AssetInfoMgr::getAssetId, row.getAssetId())
                    .eq(AssetInfoMgr::getOrgId, order.getOrgId())
                    .eq(AssetInfoMgr::getAssetStatus, AssetStatusEnum.IN_USE.getValue()));
        }
        if (affected != rows.size()) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_ASSET_STATUS_CHANGED);
        }
    }

    /**
     * 领用侧记账：累加领用明细的已归还数量，并按领用单全量重算归还状态。
     * <p>
     * 未关联领用单的归还行在这里才补锚点（最近一张「审核通过且未归还完」的领用明细），并把补出来的
     * receive_detail_id 落回归还明细——档案的「领用记录」页签要靠这一列算实际归还日期，
     * 只在内存里用一次会留下永远算不出来的行。补不到锚点时跳过累加，档案仍正常转回在库。
     * <p>
     * 累加走条件更新（returned_num + n &lt;= receive_num），0 行即超还，整单抛错回滚；
     * 状态重算交给一条 SQL 按 sum 现算，两张归还单交叉通过或重复执行都得到同一结果。
     * {@code receive_detail_id} 只可能在关联领用单口径下写入，故已带锚点的行其归属单就是头表那张。
     *
     * @param order 审核通过的归还单
     * @param rows  本次认领到的归还明细
     */
    private void accumulateReturnedNum(AssetReturnOrder order, List<AssetReturnDetail> rows) {
        Set<Long> receiveOrderIds = new LinkedHashSet<>();
        for (AssetReturnDetail row : rows) {
            Long receiveDetailId = row.getReceiveDetailId();
            if (ObjectUtil.isEmpty(receiveDetailId)) {
                AssetReceiveDetail anchor =
                        assetReceiveDetailMapper.selectLatestReturnableByAsset(row.getAssetId(), order.getOrgId());
                if (ObjectUtil.isNull(anchor)) {
                    continue;
                }
                receiveDetailId = anchor.getReceiveDetailId();
                bindReceiveDetail(row, receiveDetailId, order.getOrgId());
                receiveOrderIds.add(anchor.getReceiveOrderId());
            } else if (ObjectUtil.isNotEmpty(order.getReceiveOrderId())) {
                receiveOrderIds.add(order.getReceiveOrderId());
            }
            int increased = assetReceiveDetailMapper.increaseReturnedNum(receiveDetailId,
                    ObjectUtil.defaultIfNull(row.getReturnNum(), RETURN_NUM_ONE), order.getOrgId());
            if (increased == 0) {
                throw new ServiceException(AssetErrorCode.ASSET_RETURN_NUM_OVER);
            }
        }
        receiveOrderIds.forEach(receiveOrderId ->
                assetReceiveOrderMapper.recomputeReturnStatus(receiveOrderId, order.getOrgId()));
    }

    /**
     * 把补出来的领用明细锚点写回归还明细行
     *
     * @param row             归还明细
     * @param receiveDetailId 补到的领用明细id
     * @param orgId           单据所属组织
     */
    private void bindReceiveDetail(AssetReturnDetail row, Long receiveDetailId, Long orgId) {
        row.setReceiveDetailId(receiveDetailId);
        assetReturnDetailMapper.update(null, new LambdaUpdateWrapper<AssetReturnDetail>()
                .set(AssetReturnDetail::getReceiveDetailId, receiveDetailId)
                .eq(AssetReturnDetail::getReturnDetailId, row.getReturnDetailId())
                .eq(AssetReturnDetail::getOrgId, orgId));
    }

    /**
     * 处置通过：在库转已处置，资产退出台账。只改状态，不写财务、不自动生成收款单——
     * 处置金额是否到账由「生成其他收款单 → 收款单审批通过」那条链路回写，两件事各自可重试。
     * <p>
     * 状态守卫同样卡在 where 上：同一件资产被两张处置单选中时，后通过的那条更新 0 行并抛错回滚，
     * 不会出现「一件资产被处置两次」。
     *
     * @param order 审核通过的处置单
     * @param rows  该单的处置明细
     */
    public void disposeToDisposed(AssetDisposeOrder order, List<AssetDisposeDetail> rows) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        int affected = 0;
        for (AssetDisposeDetail row : rows) {
            affected += assetInfoMgrMapper.update(null, new LambdaUpdateWrapper<AssetInfoMgr>()
                    .set(AssetInfoMgr::getAssetStatus, AssetStatusEnum.DISPOSED.getValue())
                    .eq(AssetInfoMgr::getAssetId, row.getAssetId())
                    .eq(AssetInfoMgr::getOrgId, order.getOrgId())
                    .eq(AssetInfoMgr::getAssetStatus, AssetStatusEnum.IN_STOCK.getValue()));
        }
        if (affected != rows.size()) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_ASSET_STATUS_CHANGED);
        }
    }
}
