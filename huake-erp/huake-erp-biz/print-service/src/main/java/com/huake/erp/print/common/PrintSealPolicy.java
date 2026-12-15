package com.huake.erp.print.common;

import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.payload.PrintBillInfo;
import com.huake.erp.print.payload.PrintBillService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.util.PrintTemplateUtil;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 打印给不给印章（用户 2026-11-18 定）：按单据所属组织的系统参数「单据印模调取控制」，与旧版打印同一条规则，
 * 由 ERP 判断，久火云印只管显示收到的章：
 * <ul>
 *     <li>已作废的单据不给章，不看参数；</li>
 *     <li>单据只勾了「允许预览状态调取印模」：给章；</li>
 *     <li>其他情况：不走审批或审批通过才给章。</li>
 * </ul>
 *
 * @author kian
 * @since 2026-11-18
 */
@Service
public class PrintSealPolicy {

    @Resource
    private SysParamSettingService paramSettingService;
    @Resource
    private PrintBillService billService;

    /**
     * 这张单据打印时给不给章
     *
     * @param docCode 单据编码
     * @param owner   单据的组织、单据状态、审批状态
     * @return 给章时 true
     */
    public boolean allowed(String docCode, PrintOwner owner) {
        if (owner.orgId() == null || Objects.equals(owner.billStatus(), BizOrderStatusEnum.CANCELLED.getValue())) {
            return false;
        }
        PrintBillInfo bill = billService.info(docCode);
        String billId = bill == null ? null : bill.billId();
        Integer flowState = owner.flowState() == null ? PcsFlowStateEnum.EMPTY.getCode() : owner.flowState();
        return !PrintTemplateUtil.checkNeedRemoveSeal(billId, param(SysParamKeyEnum.APPROVAL_SEAL_CONTROL, owner.orgId()),
                param(SysParamKeyEnum.PREVIEW_SEAL_CONTROL, owner.orgId()), flowState);
    }

    private String param(SysParamKeyEnum key, Long orgId) {
        SysParamSetting setting = paramSettingService.getParamValueByKeyAndOrg(key.getParamKey(), orgId);
        return setting == null ? null : setting.getParamValue();
    }
}
