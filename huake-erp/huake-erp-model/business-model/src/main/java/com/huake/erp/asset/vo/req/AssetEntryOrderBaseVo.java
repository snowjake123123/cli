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
 * 资产入库单头表入参
 * <p>
 * 源单三列（sourceBillId/Code/Type）由后端按关联的采购单写入，前端只传 sourceBillId；
 * 拆单产生的单据同样由后端带出源单信息，前端不可改。
 *
 * @author heyangyang
 * @since 2026-10-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetEntryOrderBaseVo", description = "资产入库单头表入参")
public class AssetEntryOrderBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("入库单id，新增不传，修改/提交必填")
    private Long entryId;

    @ApiModelProperty("入库单号，不传=后端取号，传=自定义（租户+组织内唯一）")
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

    @ApiModelProperty("入库类型 1采购入库 2调拨入库 3盘盈入库 4捐赠入库")
    private Integer entryType;

    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("购置日期（采购单带出可改，不校验与入库日期的先后）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date purchaseDate;

    @ApiModelProperty("验收人id")
    private Long acceptUserId;

    @ApiModelProperty("验收人姓名")
    private String acceptUserName;

    @ApiModelProperty("验收人部门id")
    private Long acceptDeptId;

    @ApiModelProperty("验收人部门名称")
    private String acceptDeptName;

    @ApiModelProperty("关联的资产采购单id（采购入库必填，其余类型不传）")
    private Long sourceBillId;

    @ApiModelProperty("供货商id（采购单带出）")
    private Long supplierId;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系方式")
    private String contactPhone;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("审批流模型id（前端流程选择组件回传；未部署审批流时提交会被拦截）")
    private Long instanceId;
}
