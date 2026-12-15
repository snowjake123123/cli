package com.huake.erp.fms.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsAccountReconciliationMapper;
import com.huake.erp.fms.vo.req.FmsAccountReconciliationReqVo;
import com.huake.erp.fms.vo.resp.FmsAccountReconciliationPageVo;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 往来对账业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-08-29
 */
@Service
public class FmsAccountReconciliationService {

    @Resource
    private FmsAccountReconciliationMapper accountReconciliationMapper;

    /**
     * 列表查询
     *
     * @param reqVo 查询参数
     * @return 往来对账列表
     */
    public BaseResult<Page<FmsAccountReconciliationPageVo>> listAccountReconciliation(
            FmsAccountReconciliationReqVo reqVo) {
        Page<FmsAccountReconciliationPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<FmsAccountReconciliationPageVo> iPage = accountReconciliationMapper.listAccountReconciliation(page, reqVo);
        List<FmsAccountReconciliationPageVo> records = iPage.getRecords();
        records.forEach(i -> {
            if (ObjectUtil.isNotNull(i.getPurchaseAmount()) && ObjectUtil.isNotNull(i.getPayableAmount())) {
                // 未付金额 = 采购金额(本位币) - 实付金额(本位币)
                // 原逻辑直接用 采购金额(原币) - 应付金额(原币/本位币)，币种不一致导致未付金额错误；
                // 此处统一折算成本位币(人民币)后再相减，与采购订单报表口径一致
                BigDecimal purchaseBase = ObjectUtil.isNotNull(i.getPurchaseBaseCurrencyAmount())
                        ? i.getPurchaseBaseCurrencyAmount() : BigDecimal.ZERO;
                BigDecimal actuallyBase = ObjectUtil.isNotNull(i.getActuallyBaseCurrencyAmount())
                        ? i.getActuallyBaseCurrencyAmount() : BigDecimal.ZERO;
                i.setUnpaidAmount(settingAmountFormat(purchaseBase.subtract(actuallyBase)));
                i.setPurchaseAmount(settingAmountFormat(i.getPurchaseAmount()));
                i.setPayableAmount(settingAmountFormat(i.getPayableAmount()));
                i.setActuallyAmount(settingAmountFormat(i.getActuallyAmount()));
            }
            i.setReceiptAmount(settingAmountFormat(i.getReceiptAmount()));
            // 待付金额小于0.01（含折算/四舍五入尾差及负值）直接置0，避免列表展示极小尾差
            BigDecimal pendingAmount = i.getPendingAmount();
            if (pendingAmount != null && pendingAmount.compareTo(new BigDecimal("0.01")) < 0) {
                i.setPendingAmount(BigDecimal.ZERO);
            } else {
                i.setPendingAmount(settingAmountFormat(pendingAmount));
            }
        });
        return BaseResult.ofSuccess(iPage);
    }
}
