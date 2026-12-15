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
 * 资产归还单头表入参
 * <p>
 * 关联领用单只收 {@code receiveOrderId}，单号快照由服务端按 id 反查写入；传别人的领用单 id
 * 会在越权闸门处被拦下，不会出现「单号与 id 不是一对」的脏行。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReturnOrderBaseVo", description = "资产归还单头表入参")
public class AssetReturnOrderBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("归还单id，新增不传，修改/提交必填")
    private Long returnOrderId;

    @ApiModelProperty("归还单号，不传=后端取号，传=自定义（租户+组织内唯一）")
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

    @ApiModelProperty("归还人id")
    private Long returnUserId;

    @ApiModelProperty("归还人姓名")
    private String returnUserName;

    @ApiModelProperty("归还人部门id")
    private Long returnDeptId;

    @ApiModelProperty("归还人部门名称")
    private String returnDeptName;

    @ApiModelProperty("归还日期，提交必填，后端不代填当天")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date returnDate;

    @ApiModelProperty("接收人id（验收资产的行政管理员）")
    private Long receiverId;

    @ApiModelProperty("接收人姓名")
    private String receiverName;

    @ApiModelProperty("关联资产领用单id（非必填；填写后仅可选该单未归还资产并回写归还状态）")
    private Long receiveOrderId;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("审批流模型id（前端流程选择组件回传；未部署审批流时提交会被拦截）")
    private Long instanceId;
}
