package com.huake.erp.fms.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.service.FmsBorrowMoneyBillService;
import com.huake.erp.fms.vo.resp.FmsBorrowMoneyBillBaseDetailVo;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;

/**
 * 借款单打印模板业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-09-12
 */
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.BORROW_MONEY_BILL, dataCode = "borrowMoneyBill")
public class FmsBorrowMoneyBillPtServiceImpl implements IBizPrintService {

    @Resource
    private FmsBorrowMoneyBillService borrowMoneyBillService;

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<FmsBorrowMoneyBillBaseDetailVo> result = borrowMoneyBillService.getBorrowMoneyBill(orderId);
        if (result.isSuccess()) {
            FmsBorrowMoneyBillBaseDetailVo v = result.getData();
            v.setPrintOrgId(SecurityUtil.getUser().getOrgId());
            v.setPrintUserId(v.getCreateBy());
            v.setOrderFlowStatus(v.getFlowState());
            v.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(v.getInstanceId()));
            return v;
        }
        return null;
    }

    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        BigDecimal tradeObj = obj.getBigDecimal("本单数据源-借款金额");
        if (tradeObj != null) {
            obj.put("本单数据源-大写借款金额", HtmlToPdfUtils.convertToChineseCurrency(tradeObj));
        }
        if (StringUtils.equals(printKey, "本单数据源-借款金额")) {
            BigDecimal price = obj.getBigDecimal("本单数据源-借款金额");
            return String.valueOf(price);
        } else if (StringUtils.equals(printKey, "本单数据源-单据日期")) {
            String date = obj.getString("本单数据源-单据日期");
            if (StringUtils.isNotEmpty(date)) {
                date = date.split(" ")[0];
            }
            return String.valueOf(date);
        } else {
            return obj.getString(printKey);
        }
    }

}
