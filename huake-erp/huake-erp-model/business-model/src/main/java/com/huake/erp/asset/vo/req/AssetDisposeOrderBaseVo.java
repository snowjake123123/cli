package com.huake.erp.asset.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 资产处置单头表入参
 * <p>
 * 处置总额不接收前端值：头表金额由服务端按明细 {@code SUM} 重算，避免多传一行/少传一行时
 * 列表金额与明细对不上，生成收款单的剩余可收也以此为基数。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetDisposeOrderBaseVo", description = "资产处置单头表入参")
public class AssetDisposeOrderBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("处置单id，新增不传，修改/提交必填")
    private Long disposeOrderId;

    @ApiModelProperty("处置单号，不传=后端取号，传=自定义（租户+组织内唯一）")
    private String billCode;

    @ApiModelProperty("单据日期，新增不传由后端补当天；已有值不参与编辑，只读")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("制单人id，不传取当前登录人")
    private Long preparedBy;

    @ApiModelProperty("制单人姓名，不传取当前登录人")
    private String preparedName;

    @ApiModelProperty("制单人部门id（前端选人组件带出；后端不猜登录人部门，一人可属多部门）")
    private Long preparedDeptId;

    @ApiModelProperty("制单人部门名称")
    private String preparedDeptName;

    @ApiModelProperty("处置日期（资产实际退出/变卖日期）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date disposeDate;

    @ApiModelProperty("执行人id（保存可空，提交必填）")
    private Long execUserId;

    @ApiModelProperty("执行人姓名")
    private String execUserName;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("审批流模型id（前端流程选择组件回传；未部署审批流时提交会被拦截）")
    private Long instanceId;
}
