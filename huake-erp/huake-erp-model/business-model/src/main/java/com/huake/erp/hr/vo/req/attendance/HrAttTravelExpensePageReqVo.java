package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 出差申请关联差旅报销单分页查询入参。
 *
 * <p>查询范围为本人或数据权限范围内的差旅报销单（bill_type=45，未作废），
 * 并排除已被其他审批中、已通过出差申请绑定的报销单；
 * 数据权限口径与差旅报销单列表页一致（fms_expense_apply.create_by）。</p>
 *
 * @author xiaokang
 * @since 2026-10-08
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class HrAttTravelExpensePageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 3908276104520136791L;

    @ApiModelProperty("当前编辑的出差申请ID；传入后该申请自身已绑定的报销单不会被排除")
    private Long excludeApplyId;

    @ApiModelProperty("单据状态集合 1未完成 2执行中 3已完成；作废(4)固定排除")
    private List<Integer> applyStatusList;

    @ApiModelProperty("付款状态集合 1已付款 2部分付款 3未付款；已付款视为已结算，绑定接口会拒绝，可仅作展示")
    private List<Integer> paymentStatusList;
}
