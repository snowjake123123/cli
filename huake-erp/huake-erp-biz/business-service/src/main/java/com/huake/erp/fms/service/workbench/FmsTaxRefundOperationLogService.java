package com.huake.erp.fms.service.workbench;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsTaxRefundOperationLogMapper;
import com.huake.erp.fms.workbench.entity.FmsTaxRefundOperationLog;
import com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 退税操作记录统一埋点服务。
 * 自动填充操作人/时间/描述快照，写入 fms_tax_refund_operation_log；
 * 在各业务埋点位置（含既有电子报关单/申报单模块 4 个埋点，为唯一侵入既有代码的点）调用。
 * 埋点失败不阻断主流程（吞异常记日志）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
@Service
public class FmsTaxRefundOperationLogService {

    @Resource
    private FmsTaxRefundOperationLogMapper operationLogMapper;

    /**
     * 记录退税操作（工作台最近操作记录数据源，R-27 数量口径）。
     * 操作说明由枚举模板生成，如 GOODS_LIST_FILE_IMPORT(5) + 3 → 「导入报关单 3 单」。
     *
     * @param type  操作类型枚举
     * @param count 本批次操作数量
     */
    public void record(TaxRefundOperationTypeEnum type, Integer count) {
        try {
            SecurityUserInfo user = SecurityUtil.getUser();
            // 负数不落库：数量口径为单数/份数，负值只可能是调用方计算错误（曾出现 sheet.getLastRowNum() = -1 入库）
            int c = count == null ? 0 : Math.max(count, 0);
            FmsTaxRefundOperationLog entity = new FmsTaxRefundOperationLog();
            entity.setOrgId(user.getOrgId());
            entity.setOperationType(type.getValue());
            entity.setOperationCount(c);
            entity.setOperationDesc(type.getDescTemplate().replace("X", String.valueOf(c)));
            entity.setOperationBy(user.getUserId());
            entity.setOperationByName(user.getRealName());
            entity.setOperationTime(new Date());
            operationLogMapper.insert(entity);
        } catch (Exception e) {
            // 埋点失败不阻断主流程
            log.error("退税操作记录写入失败, type={}, count={}", type, count, e);
        }
    }
}
