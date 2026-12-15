package com.huake.erp.business.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizBillRedFlagMapper;
import com.huake.erp.business.entity.BizBillRedFlag;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

/**
 * 单据红旗标通用表(BizBillRedFlag)表服务实现类
 *
 * @author xiaokang
 * @since 2026-01-10
 */
@Service
public class BizBillRedFlagService extends ServiceImpl<BizBillRedFlagMapper, BizBillRedFlag> {

    /**
     * 添加红旗标记（使用 ON DUPLICATE KEY UPDATE，保证幂等性和原子性）
     *
     * @param billType 单据类型
     * @param billId   单据ID
     * @return 操作结果
     */
    public BaseResult<Void> addRedFlag(Integer billType, Long billId) {
        SecurityUserInfo user = SecurityUtil.getUser();

        BizBillRedFlag redFlag = new BizBillRedFlag();
        redFlag.setFlagId(IdWorker.getId()); // 生成主键ID
        redFlag.setBillType(billType);
        redFlag.setBillId(billId);
        redFlag.setUserId(user.getUserId());
        redFlag.setOrgId(user.getOrgId());
        redFlag.setTenantId(user.getTenantId());

        // 使用 ON DUPLICATE KEY UPDATE，避免并发问题
        baseMapper.saveOrUpdate(redFlag);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除红旗标记
     *
     * @param billType 单据类型
     * @param billId   单据ID
     * @return 操作结果
     */
    public BaseResult<Void> removeRedFlag(Integer billType, Long billId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        baseMapper.deleteByBillTypeAndBillIdAndUserId(billType, billId, user.getUserId());
        return BaseResult.ofSuccess();
    }

    /**
     * 获取红旗标记
     *
     * @param billId                单据id
     * @param bizSourceBillTypeEnum 单据类型
     * @return 红旗标记
     */
    public Boolean getRedFlag(Long billId, BizSourceBillTypeEnum bizSourceBillTypeEnum) {
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<BizBillRedFlag> queryWrapper = new LambdaQueryWrapper<BizBillRedFlag>()
                .eq(BizBillRedFlag::getBillId, billId)
                .eq(BizBillRedFlag::getBillType, bizSourceBillTypeEnum.getValue())
                .eq(BizBillRedFlag::getUserId, user.getUserId());
        return count(queryWrapper) > 0;
    }
}
