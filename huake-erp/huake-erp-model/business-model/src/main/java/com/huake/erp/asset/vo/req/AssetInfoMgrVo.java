package com.huake.erp.asset.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 资产档案使用管理信息入参（asset_info_mgr）
 *
 * @author heyangyang
 * @since 2026-10-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoMgrVo", description = "资产档案使用管理信息入参")
public class AssetInfoMgrVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产权属 1自有 2租用 3借入")
    @NotNull(message = "{NotNull.AssetInfoMgrVo.ownership}")
    private Integer ownership;

    @ApiModelProperty("资产来源 1采购 2期初建账 3盘盈 4调入 5租入 6捐赠 7其他")
    @NotNull(message = "{NotNull.AssetInfoMgrVo.sourceType}")
    private Integer sourceType;

    @ApiModelProperty("资产状态 1在库 2在用 3维修中 4已处置")
    @NotNull(message = "{NotNull.AssetInfoMgrVo.assetStatus}")
    private Integer assetStatus;

    @ApiModelProperty("归属组织名称")
    private String ownOrgName;

    @ApiModelProperty("归属部门id")
    private Long ownDeptId;

    @ApiModelProperty("归属部门名称")
    private String ownDeptName;

    @ApiModelProperty("使用人id")
    private Long useUserId;

    @ApiModelProperty("使用人名称")
    private String useUserName;

    @ApiModelProperty("使用部门id")
    private Long useDeptId;

    @ApiModelProperty("使用部门名称")
    private String useDeptName;

    @ApiModelProperty("领用人id")
    private Long receiveUserId;

    @ApiModelProperty("领用人名称")
    private String receiveUserName;

    @ApiModelProperty("领用部门id")
    private Long receiveDeptId;

    @ApiModelProperty("领用部门名称")
    private String receiveDeptName;

    @ApiModelProperty("存放地点")
    private String location;

    @ApiModelProperty("领用日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    @ApiModelProperty("预计归还日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectReturnDate;

    @ApiModelProperty("预计闲置时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectIdleDate;

    @ApiModelProperty("使用年限（年）")
    private Integer useYears;

    @ApiModelProperty("闲置原因")
    private String idleReason;

    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("保养周期 1每季度 2每半年 3每年 4无需保养")
    private Integer maintainCycle;

    @ApiModelProperty("年检/年审提醒日 MM-DD")
    private String annualCheckDate;

    @ApiModelProperty("是否购置保险")
    private Boolean insured;

    @ApiModelProperty("保险单号")
    private String insuranceNo;
}
