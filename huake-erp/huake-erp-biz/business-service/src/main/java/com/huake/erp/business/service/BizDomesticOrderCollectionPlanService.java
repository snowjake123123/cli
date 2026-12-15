package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizDomesticOrderCollectionPlanMapper;
import com.huake.erp.business.entity.BizDomesticOrderCollectionPlan;
import com.huake.erp.business.vo.req.BizDomesticOrderCollectionPlanAdd;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 内销订单收款计划表服务类
 *
 * @author jiangzc
 * @since 2023-03-06
 */
@Service
@Slf4j
public class BizDomesticOrderCollectionPlanService extends ServiceImpl<BizDomesticOrderCollectionPlanMapper,
        BizDomesticOrderCollectionPlan> {

    /**
     * 新增内销订单的收款计划列表
     *
     * @param collectionPlans 订单收款计划列表
     * @param orderId         订单id
     */
    public void addCollectionPlanWithOrder(List<BizDomesticOrderCollectionPlanAdd> collectionPlans, long orderId) {
        List<BizDomesticOrderCollectionPlan> collectionPlansEntities = new ArrayList<>();
        if (CollUtil.isEmpty(collectionPlans)) {
            return;
        }
        for (BizDomesticOrderCollectionPlanAdd collectionPlan : collectionPlans) {
            BizDomesticOrderCollectionPlan collectionPlanEntity = new BizDomesticOrderCollectionPlan();
            BeanUtil.copyProperties(collectionPlan, collectionPlanEntity);
            collectionPlanEntity.setOrderId(orderId);
            collectionPlansEntities.add(collectionPlanEntity);
        }
        saveBatch(collectionPlansEntities);
    }

    /**
     * 更新内销订单的收款计划列表
     *
     * @param collectionPlans 订单收款计划列表
     * @param orderId         订单id
     */
    public void updateCollectionPlanWithOrder(List<BizDomesticOrderCollectionPlanAdd> collectionPlans, Long orderId) {
        //删除所有
        baseMapper.delete(new LambdaQueryWrapper<BizDomesticOrderCollectionPlan>()
                .eq(BizDomesticOrderCollectionPlan::getOrderId, orderId));
        //新增
        addCollectionPlanWithOrder(collectionPlans, orderId);
    }

    /**
     * 删除内销订单的收款计划列表
     *
     * @param ids 订单id列表
     */
    public void delCollectionPlanWithOrderIds(List<Long> ids) {
        baseMapper.delete(new LambdaQueryWrapper<BizDomesticOrderCollectionPlan>()
                .in(BizDomesticOrderCollectionPlan::getOrderId, ids));
    }

    /**
     * 根据订单id获取收款计划列表
     *
     * @param orderId 订单id
     * @return 收款计划对象列表
     */
    public List<BizDomesticOrderCollectionPlan> getCollectionPlansByOrderId(Long orderId) {
        return baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderCollectionPlan>()
                .eq(BizDomesticOrderCollectionPlan::getOrderId, orderId));
    }

    /**
     * 校验收款计划付款日期
     *
     * @param collectionPlans 收款计划
     * @return 是否正确
     */
    public BaseResult<String> checkCollectionPlan(List<BizDomesticOrderCollectionPlanAdd> collectionPlans) {
        if (CollUtil.isEmpty(collectionPlans)) {
            return null;
        }
        Date currenDay = new Date();
        for (BizDomesticOrderCollectionPlanAdd collectionPlan : collectionPlans) {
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
