package com.huake.erp.system.service;

import com.huake.erp.wms.api.dto.PositionBatchDeleteReqDto;
import com.huake.erp.wms.api.dto.PositionBatchStatusSyncReqDto;
import com.huake.erp.wms.api.dto.PositionBatchSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseBatchDeleteReqDto;
import com.huake.erp.wms.api.dto.WarehouseBatchStatusSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseBatchSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;

/**
 * 主数据可靠派发端口：仓库、仓位主数据同步接入 WMS 派发底座的登记入口。
 *
 * <p>接口定义在 system-service、实现类位于 business-service 的派发包（单体应用
 * 同一 Spring 上下文按类型注入），规避 business-service 依赖 system-service 的
 * 单向 Maven 依赖反向引用。实现方法在调用方业务事务内登记派发组与明细并注册
 * 提交后执行，本地事务回滚时派发数据一并消失；入参请求信封（含 operationId、
 * orgId、effectiveAt 与明细数据）由调用方组装冻结，重试只按落库报文重放。</p>
 *
 * @author 杨海生
 * @since 2026-08-19
 */
public interface WmsMasterDataDispatchPort {
    /**
     * 同一事件内先确认删除，再同步新增仓位。
     *
     * @param deleteRequest 删除请求
     * @param syncRequest 新增请求
     */
    void dispatchPositionReplacement(WarehouseOperationReqDto<PositionBatchDeleteReqDto> deleteRequest,
                                     WarehouseOperationReqDto<PositionBatchSyncReqDto> syncRequest);


    /**
     * 登记仓库主数据快照同步派发（新增、修改仓库）。
     *
     * @param request 已组装的仓库快照批量同步请求
     */
    void dispatchWarehouseSync(WarehouseOperationReqDto<WarehouseBatchSyncReqDto> request);

    /**
     * 登记仓库启停状态同步派发。
     *
     * @param request 已组装的仓库状态批量同步请求
     */
    void dispatchWarehouseStatus(WarehouseOperationReqDto<WarehouseBatchStatusSyncReqDto> request);

    /**
     * 登记仓库快照删除派发。
     *
     * @param request 已组装的仓库批量删除请求
     */
    void dispatchWarehouseDelete(WarehouseOperationReqDto<WarehouseBatchDeleteReqDto> request);

    /**
     * 登记仓位主数据快照同步派发（新增仓位、库区货架改名联动重推）。
     *
     * @param request 已组装的仓位快照批量同步请求
     */
    void dispatchPositionSync(WarehouseOperationReqDto<PositionBatchSyncReqDto> request);

    /**
     * 登记仓位启停状态同步派发。
     *
     * @param request 已组装的仓位状态批量同步请求
     */
    void dispatchPositionStatus(WarehouseOperationReqDto<PositionBatchStatusSyncReqDto> request);

    /**
     * 登记仓位快照删除派发（删除仓位、库区货架删除联动）。
     *
     * @param request 已组装的仓位批量删除请求
     */
    void dispatchPositionDelete(WarehouseOperationReqDto<PositionBatchDeleteReqDto> request);
}
