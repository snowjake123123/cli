package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizExportOrderCollectionPlanMapper;
import com.huake.erp.business.entity.BizExportOrderCollectionPlan;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 出口订单收款计划 服务实现类
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Service
public class BizExportOrderCollectionPlanService
        extends ServiceImpl<BizExportOrderCollectionPlanMapper, BizExportOrderCollectionPlan> {

    /**
     * 批量新增收款计划
     *
     * @param exportOrdId     订单id
     * @param collectionPlans 计划id
     */
    public void insertBatch(Long exportOrdId, List<BizExportOrderCollectionPlan> collectionPlans) {
        if (CollUtil.isEmpty(collectionPlans)) {
            return;
        }

        for (BizExportOrderCollectionPlan collectionPlan : collectionPlans) {
            collectionPlan.setId(null);
            collectionPlan.setExportOdId(exportOrdId);
        }
        saveBatch(collectionPlans);
    }

    /**
     * 根据出口订单id获取收款计划
     *
     * @param exportOrdId 出口订单id
     * @return 收款计划
     */
    public List<BizExportOrderCollectionPlan> getCollectionPlanByExportOrdId(Long exportOrdId) {
        LambdaQueryWrapper<BizExportOrderCollectionPlan> queryWrapper =
                new LambdaQueryWrapper<BizExportOrderCollectionPlan>()
                        .eq(BizExportOrderCollectionPlan::getExportOdId, exportOrdId);
        return list(queryWrapper);
    }

    /**
     * 更新收款计划
     *
     * @param exportOrdId     订单id
     * @param collectionPlans 收款计划
     */
    public void edit(Long exportOrdId, List<BizExportOrderCollectionPlan> collectionPlans) {
        List<BizExportOrderCollectionPlan> dbCollectionPlans = getCollectionPlanByExportOrdId(exportOrdId);

        List<BizExportOrderCollectionPlan> updateBatch =
                collectionPlans.stream().filter(o -> Objects.nonNull(o.getId())).toList();
        // 修改
        if (CollUtil.isNotEmpty(updateBatch)) {
            updateBatchById(updateBatch);
        }

        // 删除
        List<Long> updateIds =
                updateBatch.stream().map(BizExportOrderCollectionPlan::getId).toList();
        List<Long> removeIds = dbCollectionPlans.stream()
                .map(BizExportOrderCollectionPlan::getId)
                .filter(o -> !updateIds.contains(o))
                .toList();
        if (CollUtil.isNotEmpty(removeIds)) {
            removeBatchByIds(removeIds);
        }

        // 增加
        List<BizExportOrderCollectionPlan> insertBatch =
                collectionPlans.stream().filter(o -> Objects.isNull(o.getId()))
                        .toList();
        insertBatch(exportOrdId, insertBatch);
    }

    /**
     * 收款计划
     *
     * @param collectionPlans 收款计划
     * @return 是否正确
     */
    public BaseResult<String> checkCollectionPlan(List<BizExportOrderCollectionPlan> collectionPlans) {
        if (CollUtil.isEmpty(collectionPlans)) {
            return null;
        }
        Date currenDay = new Date();
        for (BizExportOrderCollectionPlan collectionPlan : collectionPlans) {
            if (Objects.isNull(collectionPlan.getCollectionTime())) {
                continue;
            }
            Date date = DateUtils.addDays(collectionPlan.getCollectionTime(), NumberConstants.ONE);
            if (date.before(currenDay)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_COLLECTION_TIME_STATUS_ERROR);
            }
        }
        return null;
    }
}
