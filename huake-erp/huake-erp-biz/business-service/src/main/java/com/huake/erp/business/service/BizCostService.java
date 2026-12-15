package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizCostMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * 费用信息关联表(BizCost)表服务实现类
 *
 * @author sunxk
 * @since 2023-05-04
 */
@Service
public class BizCostService extends ServiceImpl<BizCostMapper, BizCost> {

    @Resource
    private BizCostMapper bizCostMapper;


    /**
     * 查询单据费用列表信息
     *
     * @param billId   单据id
     * @param billType 单据类型
     * @return 查询结果
     */
    public BaseResult<List<BizCost>> getCostList(Long billId, Integer billType) {
        return BaseResult.ofSuccess(bizCostMapper.getList(billId, billType));
    }

    /**
     * 查询单据关联的所有费用信息
     *
     * @param billId 单据id
     * @return #{@link BizCost}
     */
    public List<BizCost> getCostListByBillId(Long billId) {
        LambdaQueryWrapper<BizCost> lwq = new LambdaQueryWrapper<>();
        lwq.eq(BizCost::getBillId, billId);
        return baseMapper.selectList(lwq);
    }

    public List<BizCost> getCostAllAmountListByBillId(Long billId, Integer billType) {
        if (Objects.isNull(billId)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<BizCost>()
                .select(BizCost::getId, BizCost::getCostId, BizCost::getCostName, BizCost::getCostEnName,
                        BizCost::getCostAmount, BizCost::getCurrencyId, BizCost::getCurrencyName,  BizCost::getBaseCurrencyCostAmount)
                .eq(BizCost::getBillId, billId) .eq(BizCost::getBillType, billType));
    }

    public List<BizCost> getCostAllAmountListByBillIds(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<BizCost>()
                .select(BizCost::getId, BizCost::getBillId, BizCost::getCostId, BizCost::getCostName, BizCost::getCostEnName,
                        BizCost::getCostAmount, BizCost::getCurrencyId, BizCost::getCurrencyName,  BizCost::getBaseCurrencyCostAmount)
                .in(BizCost::getBillId, billIds));
    }


    /**
     * 查询详情展示所需的费用字段
     *
     * @param billId 单据id
     * @return 费用列表
     */
    public List<BizCost> getDetailCostListByBillId(Long billId) {
        if (Objects.isNull(billId)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<BizCost>()
                .select(BizCost::getId, BizCost::getCostId, BizCost::getCostName,
                        BizCost::getCostAmount, BizCost::getCurrencyName, BizCost::getRemarks)
                .eq(BizCost::getBillId, billId));
    }

    /**
     * 查询费用本位币重算所需字段
     *
     * @param billId 单据id
     * @return 费用列表
     */
    public List<BizCost> getCurrencyRefreshCostListByBillId(Long billId) {
        if (Objects.isNull(billId)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<BizCost>()
                .select(BizCost::getId, BizCost::getCurrencyName, BizCost::getCostAmount)
                .eq(BizCost::getBillId, billId));
    }

    /**
     * 查询金额汇总所需费用字段
     *
     * @param billId 单据id
     * @return 费用列表
     */
    public List<BizCost> getAmountSummaryCostListByBillId(Long billId) {
        if (Objects.isNull(billId)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<BizCost>()
                .select(BizCost::getCostAmount, BizCost::getBaseCurrencyCostAmount)
                .eq(BizCost::getBillId, billId));
    }

    /**
     * 批量更新费用本位币金额
     *
     * @param costList 费用列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateBaseCurrencyCostAmountBatch(List<BizCost> costList) {
        if (CollUtil.isEmpty(costList)) {
            return;
        }
        bizCostMapper.updateBaseCurrencyCostAmountBatch(costList);
    }

    /**
     * 查询单据关联的所有费用信息
     *
     * @param billIdList 单据id集合
     * @return #{@link BizCost}
     */
    public List<BizCost> getCostListByBillId(List<Long> billIdList) {
        if (CollUtil.isEmpty(billIdList)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<BizCost> lwq = new LambdaQueryWrapper<>();
        lwq.in(BizCost::getBillId, billIdList);
        return baseMapper.selectList(lwq);
    }


    /**
     * 单据费用信息维护
     *
     * @param costManageVo 实体
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> costManage(BizCostManageVo costManageVo) {
        // 费用信息参数校验
        validParam(costManageVo);
        List<BizCost> addCosts = costManageVo.getAddCosts();
        List<BizCost> editCosts = costManageVo.getEditCosts();
        List<Long> deleteCostIds = costManageVo.getDeleteCostIds();
        if (CollUtil.isNotEmpty(addCosts)) {
            super.saveBatch(addCosts);
        }
        if (CollUtil.isNotEmpty(editCosts)) {
            super.saveOrUpdateBatch(editCosts);
        }
        if (CollUtil.isNotEmpty(deleteCostIds)) {
            super.removeBatchByIds(deleteCostIds);
        }
        return BaseResult.ofSuccess(true);
    }

    private void validParam(BizCostManageVo costManageVo) {
        if (Objects.isNull(costManageVo)) {
            throw new ServiceException(BusinessCenterErrorCode.E39417);
        }
        Long billId = costManageVo.getBillId();
        Integer billType = costManageVo.getBillType();
        List<BizCost> addCosts = costManageVo.getAddCosts();
        List<BizCost> editCosts = costManageVo.getEditCosts();
        if (CollUtil.isNotEmpty(addCosts)) {
            addCosts.forEach(cost -> {
                cost.setBillId(billId);
                cost.setBillType(billType);
            });
        }
        if (CollUtil.isNotEmpty(editCosts)) {
            for (BizCost cost : editCosts) {
                if (cost.getId() == null) {
                    throw new ServiceException(BusinessCenterErrorCode.E39418);
                }
            }
        }
    }

    /**
     * 批量根据单据id删除费用信息
     *
     * @param billIds 单据ids
     */
    public void deleteByBillIds(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return;
        }
        bizCostMapper.delete(new LambdaQueryWrapper<BizCost>().in(BizCost::getBillId, billIds));
    }

    /**
     * 更新费用对应本位币金额
     *
     * @param billId       单据id
     * @param billType     单据类型
     * @param currencyType 币别名称
     * @throws ServiceException 换算入参非法或所需实时汇率不可用
     */
    @Transactional(rollbackFor = Exception.class)
    public void frozenData(Long billId, Integer billType, String currencyType) {
        List<BizCost> bizCosts = baseMapper.selectList(new LambdaQueryWrapper<BizCost>()
                .eq(BizCost::getBillId, billId).eq(BizCost::getBillType, billType));

        for (BizCost bizCost : bizCosts) {
            BigDecimal costAmount = bizCost.getCostAmount();
            // 冻结结果将持久化，缺汇率必须阻断，不能保存预览空值
            BigDecimal baseCurrencyProductAmount = CurrencyRateConvertUtil
                    .convert(currencyType, costAmount);
            bizCost.setBaseCurrencyCostAmount(baseCurrencyProductAmount);
        }
        updateBatchById(bizCosts);

    }
}

