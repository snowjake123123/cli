package com.huake.erp.form.vo.resp;

import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 自定义表单申请单打印数据视图对象
 * <p>作为统一打印引擎 CUSTOM_FORM_APPLY 单据的数据源，字段按申请单绑定的历史表单版本输出</p>
 *
 * @author 杨海生
 * @since 2026-08-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SysCustomFormApplyPrintRespVo", description = "自定义表单申请单打印数据")
public class SysCustomFormApplyPrintRespVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("表单名称（申请单快照）")
    private String formName;

    @ApiModelProperty("单据编号")
    private String code;

    @ApiModelProperty("申请时间（申请单创建时间，格式 yyyy-MM-dd HH:mm:ss）")
    private String applyTime;

    @ApiModelProperty("申请人姓名（优先最新，查不到用快照）")
    private String preparedName;

    @ApiModelProperty("申请部门名称（申请单快照）")
    private String deptName;

    @ApiModelProperty("单据状态名称")
    private String billStatusName;

    @ApiModelProperty("审批状态名称")
    private String flowStateName;

    @ApiModelProperty("业务字段列表（按历史版本设计顺序）")
    private List<SysCustomFormApplyPrintFieldRespVo> fieldList;

    @ApiModelProperty("审批记录列表")
    private List<SysCustomFormApplyApprovePrintRespVo> approveList;
}
