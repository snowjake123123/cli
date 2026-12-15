package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * WMS Saga 远程步骤动作类型，编码与 WMS 动作编码保持一致。
 *
 * <p>本枚举只登记已接入 Saga 底座的远程动作，其余动作编码见
 * 《数据库设计与DDL》1.11.1 action_type 注释，随业务链路接入逐步补充。
 * 主数据同步（SKU/仓库/仓位）在 WMS 侧归并为 22/26/27 三个动作编码，
 * ERP Saga 侧为区分同域内快照、状态、删除三类子端点，追加 101 起的
 * ERP 内部子端点编码，避开 WMS 动作注册表 0~36 区段，不会发送给 WMS。</p>
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Getter
@AllArgsConstructor
public enum WmsActionTypeEnum {

    /**
     * 保存库存分配，对应 WMS 动作 5。
     */
    ALLOCATE(5, "库存分配"),

    /**
     * 取消分配，对应 WMS 动作 6；按来源行释放尚未拣货的已分配量。
     */
    ALLOCATION_CANCEL(6, "取消分配"),

    /**
     * 确认拣货，对应 WMS 动作 7。
     */
    PICK(7, "确认拣货"),

    /**
     * 撤销拣货，对应 WMS 动作 8；把已拣待发量退回已分配状态。
     */
    PICK_CANCEL(8, "撤销拣货"),

    /**
     * 确认出库，扣减来源仓库存。
     */
    OUTBOUND(9, "出库"),

    /**
     * 冲销出库，对应 WMS 动作 10；按原出库事实追加逆向流水恢复库存。
     */
    SHIPMENT_REVERSE(10, "冲销出库"),

    /**
     * 释放占用，对应 WMS 动作 1；按来源行释放尚未分配的占用量。
     */
    RESERVATION_RELEASE(1, "释放占用"),

    /**
     * 创建占用，对应 WMS 动作 0；供货计划提交后按标准仓库存备货行创建目标占用。
     */
    RESERVE(0, "创建占用"),

    /**
     * 确认入库，对应 WMS 动作 3；采购、生产、委外、退货等入库共用该动作。
     */
    INBOUND(3, "确认入库"),

    /**
     * 冲销入库，对应 WMS 动作 4；按原实收事实追加逆向流水并恢复在途、补占与门禁。
     */
    INBOUND_REVERSE(4, "冲销入库"),

    /**
     * 入库并补占，对应 WMS 动作 36；WMS 在一个本地事务内先入库再补写占用。
     */
    INBOUND_AND_SUPPLEMENT_RESERVATION(36, "入库并补占"),

    /**
     * 操作门禁准备，对应 WMS 动作 18；单据作废、关闭或变更执行窗口的短时并发门禁。
     */
    GUARD_PREPARE(18, "门禁准备"),

    /**
     * 操作门禁提交，对应 WMS 动作 19；操作完成后解除门禁。
     */
    GUARD_COMMIT(19, "门禁提交"),

    /**
     * 操作门禁取消，对应 WMS 动作 20；操作回滚后解除门禁。
     */
    GUARD_CANCEL(20, "门禁取消"),

    /**
     * 拣货并确认出库，对应 WMS 动作 14；生产领料和供应退货共用该动作。
     *
     * <p>注意编码撞号：本枚举是 ERP 派发侧的请求级动作编码，而 WMS 流水级基础动作
     * {@code WarehouseBaseActionEnum.LOCK_INBOUND(14, "锁定入库实收")} 同为 14。
     * {@code inventory_movement.action_type} 落库按 WMS 基础动作语义存储，
     * 禁止用本枚举解释库存流水动作列；流水中的 14/15（锁定/解锁入库实收）为冲销链
     * 保护机制的内部审计事实，WMS 查询侧已统一排除不对外（2026-09-24）。</p>
     */
    PICK_AND_OUTBOUND(14, "拣货并出库"),

    /**
     * 占用、分配、拣货并出库，对应 WMS 动作 25。
     */
    RESERVE_ALLOCATE_PICK_AND_OUTBOUND(25, "占用分配拣货并出库"),

    /**
     * 直发分配、拣货并出库，对应 WMS 动作 39；三个库存动作在 WMS 一个本地事务内合并执行。
     */
    DIRECT_ALLOCATE_PICK_AND_OUTBOUND(39, "直发分配拣货并出库"),

    /**
     * 销售库存整单撤回，对应 WMS 动作 40；在一个 WMS 本地事务内合并全部逆向库存动作。
     */
    SALES_INVENTORY_REVOKE(40, "销售库存整单撤回"),

    /**
     * 销售库存承诺调整，对应 WMS 动作 38；供货计划关闭清零或销售变更时按目标量调整占用与专项归属。
     */
    SALES_INVENTORY_COMMITMENT_ADJUST(38, "销售库存承诺调整"),

    /**
     * 成本结转结果回写，对应 WMS 动作 21。
     */
    COST_SYNC(21, "成本结果同步"),

    /**
     * 形成在途库存。
     */
    TRANSIT(11, "在途"),

    /**
     * 按目标有效形成数量调整在途，对应 WMS 动作 12 调整在途；目标低于已实收量时被 WMS 拒绝。
     */
    ADJUST_TRANSIT(12, "调整在途"),

    /**
     * 关闭并冲销未实收在途库存，对应 WMS 动作 13 在途冲销。
     */
    TRANSIT_REVERSE(13, "在途冲销"),

    /**
     * 供应退货提交占用并按指定批次分配，对应 WMS 动作 34 占用并按指定批次分配。
     */
    SUPPLY_RETURN_RESERVE_BATCH_ALLOCATE(34, "供应退货占用并按批次分配"),

    /**
     * 占用并分配，对应 WMS 动作 24；生产、委外辅料提交后按来源行目标量占用并自动分配。
     */
    RESERVE_AND_ALLOCATE(24, "占用并分配"),

    /**
     * 占用并按仓库、仓位和批次分配，对应 WMS 动作 35。
     */
    RESERVE_AND_DETAIL_ALLOCATE(35, "占用并按仓位批次分配"),

    /**
     * SKU 档案修改后同步已有快照，对应 WMS 动作 22 SKU 同步。
     */
    SKU_MODIFIED(22, "SKU档案修改同步"),

    /**
     * 仓库主数据快照同步，对应 WMS 动作 26 仓库同步。
     */
    WAREHOUSE_SYNC(26, "仓库同步"),

    /**
     * 仓库启停状态同步，WMS 侧归入动作 26，ERP 内部子端点编码 101。
     */
    WAREHOUSE_STATUS_SYNC(101, "仓库状态同步"),

    /**
     * 仓库快照删除，WMS 侧归入动作 26，ERP 内部子端点编码 102。
     */
    WAREHOUSE_DELETE_SYNC(102, "仓库删除同步"),

    /**
     * 仓位主数据快照同步，对应 WMS 动作 27 仓位同步。
     */
    POSITION_SYNC(27, "仓位同步"),

    /**
     * 仓位启停状态同步，WMS 侧归入动作 27，ERP 内部子端点编码 103。
     */
    POSITION_STATUS_SYNC(103, "仓位状态同步"),

    /**
     * 仓位快照删除，WMS 侧归入动作 27，ERP 内部子端点编码 104。
     */
    POSITION_DELETE_SYNC(104, "仓位删除同步");

    private final Integer actionType;
    private final String actionName;

    private static final Map<Integer, WmsActionTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(WmsActionTypeEnum::getActionType,
                    Function.identity()));

    /**
     * 按动作编码取枚举
     *
     * @param actionType 动作编码
     * @return 对应枚举，不存在返回 null
     */
    public static WmsActionTypeEnum of(Integer actionType) {
        return actionType == null ? null : KEY_MAP.get(actionType);
    }
}
