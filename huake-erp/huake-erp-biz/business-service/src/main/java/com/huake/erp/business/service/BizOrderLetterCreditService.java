package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizOrderLetterCreditMapper;
import com.huake.erp.business.entity.BizOrderLetterCredit;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 销售订单信用证信息 服务实现类
 *
 * @author heyangyang
 * @since 2023-12-15
 */
@Service
public class BizOrderLetterCreditService extends ServiceImpl<BizOrderLetterCreditMapper, BizOrderLetterCredit> implements IService<BizOrderLetterCredit> {


    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;

    /**
     * 根据订单id获取信用证信息
     *
     * @param orderId 订单id
     * @return 返回订单id
     */
    public BaseResult<BizOrderLetterCredit> getLetterCreditByOrderId(Long orderId) {
        BizOrderLetterCredit result = getLetterCredit(orderId);
        if (Objects.isNull(result)) {
            result = new BizOrderLetterCredit();
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 编辑信用证信息
     *
     * @param letterCredit 信用证信息
     * @return 返回编辑结果
     */
    @SuppressWarnings("unchecked")
    public BaseResult<Integer> edit(BizOrderLetterCredit letterCredit) {
        if (Objects.isNull(letterCredit) || Objects.isNull(letterCredit.getOrderId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        bizExportOrderBaseService.checkAndGetOrder(letterCredit.getOrderId());
        BizOrderLetterCredit letterCredit1 = getLetterCredit(letterCredit.getOrderId());
        if (Objects.isNull(letterCredit1)) {
            // 新增数据
            letterCredit.setLetterCreditId(IdWorker.getId(letterCredit));
            save(letterCredit);
        } else {
            CopyOptions copyOptions = CopyOptions.create().setIgnoreProperties(BizOrderLetterCredit::getLetterCreditId);
            BeanUtil.copyProperties(letterCredit, letterCredit1, copyOptions);
            updateById(letterCredit1);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取信用证信息，如果不存在则返回默认信用证信息
     *
     * @param orderId 订单id
     * @return 返回信用证信息
     */
    public BizOrderLetterCredit getLetterCreditOrDefault(Long orderId) {
        BizOrderLetterCredit result = getLetterCredit(orderId);
        if (Objects.isNull(result)) {
            result = new BizOrderLetterCredit();
        }
        return result;
    }

    /**
     * 根据订单id获取信用证信息
     *
     * @param orderId 订单id
     * @return 返回订单id
     */
    public BizOrderLetterCredit getLetterCredit(Long orderId) {
        if (Objects.isNull(orderId)) {
            return null;
        }
        LambdaQueryWrapper<BizOrderLetterCredit> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BizOrderLetterCredit::getOrderId, orderId);
        return this.getOne(queryWrapper);
    }

    /**
     * 新增信用证信息
     *
     * @param orderId      订单id
     * @param letterCredit 信用证信息
     */
    public void upsert(Long orderId, BizOrderLetterCredit letterCredit) {
        if (Objects.isNull(letterCredit)) {
            return;
        }
        letterCredit.setOrderId(orderId);
        edit(letterCredit);
    }
}
