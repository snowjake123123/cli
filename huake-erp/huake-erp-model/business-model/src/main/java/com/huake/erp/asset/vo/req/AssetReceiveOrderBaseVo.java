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
 * 资产领用单头表入参
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReceiveOrderBaseVo", description = "资产领用单头表入参")
public class AssetReceiveOrderBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("领用单id，新增不传，修改/提交必填")
    private Long receiveOrderId;

    @ApiModelProperty("领用单号，不传=后端取号，传=自定义（租户+组织内唯一）")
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

    @ApiModelProperty("领用人id")
    private Long receiveUserId;

    @ApiModelProperty("领用人姓名")
    private String receiveUserName;

    @ApiModelProperty("领用人部门id")
    private Long receiveDeptId;

    @ApiModelProperty("领用人部门名称")
    private String receiveDeptName;

    @ApiModelProperty("领用日期，提交必填，后端不代填当天")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    @ApiModelProperty("使用人id（可与领用人不同，未填则审批通过后档案使用人置空）")
    private Long useUserId;

    @ApiModelProperty("使用人姓名")
    private String useUserName;

    @ApiModelProperty("使用人部门id")
    private Long useDeptId;

    @ApiModelProperty("使用人部门名称")
    private String useDeptName;

    @ApiModelProperty("预计归还日期（提交校验不早于领用日期）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectReturnDate;

    @ApiModelProperty("领用原因（非必填，≤200字）")
    private String receiveReason;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("审批流模型id（前端流程选择组件回传；未部署审批流时提交会被拦截）")
    private Long instanceId;
}
