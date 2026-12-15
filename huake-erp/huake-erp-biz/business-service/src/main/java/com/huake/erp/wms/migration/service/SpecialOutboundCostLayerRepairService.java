package com.huake.erp.wms.migration.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.wms.vo.resp.SpecialCostLayerRepairRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 旧成本修数兼容保护；专项成本统一使用补修任务类型6预检、执行和数据库审计。
 *
 * <p>旧链仅供历史修数入口调用，不参与迁移主链。原独立拆转算法已收敛到
 * MigrationSpecialCostRepairPlanner，禁止旧入口继续绕过范围、预检和审计执行。</p>
 *
 * @author kimi0614
 * @since 2026-10-14
 */
@Slf4j
@Service
@Deprecated
public class SpecialOutboundCostLayerRepairService {
    /**
     * 阻止历史入口绕过统一任务审计；请提交 repairType=6 的明确范围任务。
     * @return 不再返回无任务ID的修数回执
     */
    public SpecialCostLayerRepairRespVo precheck() {
        log.warn("旧成本修数入口已停用，请使用 /wms/migrations/repairs/submit，repairType=6");
        throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
    }
    /**
     * 阻止历史入口绕过统一任务审计；请提交 repairType=6 的明确范围任务。
     * @return 不再返回无任务ID的修数回执
     */
    public SpecialCostLayerRepairRespVo repair() {
        log.warn("旧成本修数入口已停用，请使用 /wms/migrations/repairs/submit，repairType=6");
        throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
    }
}
