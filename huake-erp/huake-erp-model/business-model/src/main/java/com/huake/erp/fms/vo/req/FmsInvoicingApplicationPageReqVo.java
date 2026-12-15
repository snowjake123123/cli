package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 开票申请查询条件
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "开票申请单分页查询条件")
public class FmsInvoicingApplicationPageReqVo extends PageVO implements Serializable {

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDateBegin;

    /**
     * 单据日期结束
     */
    @ApiModelProperty(value = "单据日期结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDateEnd;

    /**
     * 审核状态： 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空
     */
    @ApiModelProperty(value = "审核状态： 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    private List<Integer> flowStateList;

    @ApiModelProperty(value = "发票类型编码集合：1数电发票 2数电纸质发票 3增值税电子专用发票 4增值税电子普通发票 5增值税专用发票 6增值税普通发票 7其他票据")
    private List<Integer> invoiceTypeList;

    @ApiModelProperty(value = "源单类型编码集合（漏斗多选：出口订单/内销订单）")
    private List<Integer> sourceOrderTypeList;

    @ApiModelProperty(value = "申请人ID集合（漏斗多选）")
    private List<Long> createByList;

    @ApiModelProperty(value = "申请部门ID集合（漏斗多选）")
    private List<Long> deptIdList;

    @ApiModelProperty(value = "客户ID集合（漏斗多选）")
    private List<Long> customerIdList;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

}
