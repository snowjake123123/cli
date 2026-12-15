package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 提交库存预检或补修任务。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("库存补修提交请求")
public class InventoryRepairSubmitReqVo {
    /**
     * 操作组织，必须与当前认证组织相同。
     */
    private Long orgId;

    /**
     * 补修类型：1 至 8。
     */
    private Integer repairType;

    /**
     * 模式：0 预检，1 执行。
     */
    private Integer mode;

    /**
     * 请求幂等键，最多 100 字符。
     */
    private String requestKey;

    /**
     * 执行引用的已结束预检任务。
     */
    private Long precheckTaskId;

    /**
     * SKU 范围，最多 1000 项。
     */
    private List<Long> skuPdIds;

    /**
     * 业务单据范围，最多 1000 项。
     */
    private List<Long> billIds;

    /**
     * 是否明确扫描当前组织全部候选。
     */
    private Boolean allOrg;

    /**
     * 类型1阶段1已完成实收、2待入库FIFO；类型6阶段1专项拆转、2算法订正；类型8阶段1/2/3补链。
     */
    private List<Integer> steps;

}
