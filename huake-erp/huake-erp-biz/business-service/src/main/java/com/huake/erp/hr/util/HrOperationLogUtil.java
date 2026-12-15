package com.huake.erp.hr.util;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.hr.entity.HrOperationRecord;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;

import java.util.Date;

/**
 * HR 操作日志工具类
 *
 * @author lwk
 * @since 2026-06-18
 */
public class HrOperationLogUtil {

    /**
     * 构建 HR 操作记录实体
     *
     * @param moduleId    模块数据 ID
     * @param moduleCode  模块数据编码
     * @param moduleType  模块类型（如 LEVEL, POST）
     * @param operateType 操作类型
     * @param reason      操作原因（diff 详情等）
     * @param user        操作人
     * @return HrOperationRecord
     */
    public static HrOperationRecord buildOperationRecord(Long moduleId, String moduleCode, String moduleType,
                                                         OperateTypeEnum operateType, String reason, SecurityUserInfo user) {
        HrOperationRecord record = new HrOperationRecord();
        record.setId(IdWorker.getId(record));
        record.setModuleId(moduleId);
        record.setModuleCode(moduleCode);
        record.setModuleType(moduleType);
        
        if (user != null) {
            record.setOperationId(user.getUserId());
            record.setOperationName(user.getRealName());
            record.setOrgId(user.getOrgId());
            record.setTenantId(user.getTenantId());
        }
        
        record.setTypeValue(operateType.getValue());
        record.setType(operateType.getOperateType());
        record.setReason(reason);
        record.setOperationTime(new Date());
        return record;
    }

    /**
     * 快速构建简单的操作原因文本
     *
     * @param operateType 操作类型
     * @param moduleName  模块名称（如 "职级"）
     * @param entityName  实体名称（如 "职级A"）
     * @param actionStr   自定义动作前缀（对于编辑生效，例如 "启用" 或 "停用"），若为空则默认 "修改"
     * @return 组装好的操作原因
     */
    public static String buildReasonStr(OperateTypeEnum operateType, String moduleName, String entityName, String actionStr) {
        String reason = "";
        switch (operateType) {
            case ADD:
                reason = ("新增" + moduleName + " " + entityName).trim();
                break;
            case DEL:
                reason = ("删除" + moduleName + " " + entityName).trim();
                break;
            case EDIT:
                if (StrUtil.isNotBlank(actionStr)) {
                    reason = (actionStr + moduleName + " " + entityName).trim();
                } else {
                    reason = ("修改" + moduleName + " " + entityName).trim();
                }
                break;
            default:
                break;
        }
        return reason;
    }
}
