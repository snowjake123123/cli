package com.huake.erp.asset.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 资产档案管理信息
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("asset_info_mgr")
@ApiModel(value = "AssetInfoMgr对象", description = "资产档案管理信息")
public class AssetInfoMgr implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 资产档案管理主键id
    */
    @ApiModelProperty(value = "资产档案管理主键id")
    @TableId(value = "asset_mgr_id", type = IdType.ASSIGN_ID)
    private Long assetMgrId;

    /**
    * 资产档案id
    */
    @ApiModelProperty(value = "资产档案id")
    @TableField("asset_id")
    private Long assetId;

    /**
    * 资产权属 1自有资产 2租用资产 3借入资产
    */
    @ApiModelProperty(value = "资产权属 1自有资产 2租用资产 3借入资产")
    @TableField("ownership")
    private Integer ownership;

    /**
    * 资产来源 1采购 2期初建账 3盘盈 4调入 5租入 6捐赠 7其他
    */
    @ApiModelProperty(value = "资产来源 1采购 2期初建账 3盘盈 4调入 5租入 6捐赠 7其他")
    @TableField("source_type")
    private Integer sourceType;

    /**
    * 资产状态 1在库 2在用 3维修中 4已处置
    */
    @ApiModelProperty(value = "资产状态 1在库 2在用 3维修中 4已处置")
    @TableField("asset_status")
    private Integer assetStatus;

    /**
    * 归属组织名称（默认登录人所属组织，文本记录）
    */
    @ApiModelProperty(value = "归属组织名称（默认登录人所属组织，文本记录）")
    @TableField("own_org_name")
    private String ownOrgName;

    /**
    * 归属部门
    */
    @ApiModelProperty(value = "归属部门")
    @TableField("own_dept_id")
    private Long ownDeptId;

    /**
    * 归属部门名称
    */
    @ApiModelProperty(value = "归属部门名称")
    @TableField("own_dept_name")
    private String ownDeptName;

    /**
    * 使用人(员工档案获取)
    */
    @ApiModelProperty(value = "使用人(员工档案获取)")
    @TableField("use_user_id")
    private Long useUserId;

    /**
    * 使用人名称(员工档案获取)
    */
    @ApiModelProperty(value = "使用人名称(员工档案获取)")
    @TableField("use_user_name")
    private String useUserName;

    /**
    * 使用部门（选人默认带出）
    */
    @ApiModelProperty(value = "使用部门（选人默认带出）")
    @TableField("use_dept_id")
    private Long useDeptId;

    /**
    * 使用部门名称(员工档案获取)
    */
    @ApiModelProperty(value = "使用部门名称(员工档案获取)")
    @TableField("use_dept_name")
    private String useDeptName;

    /**
    * 领用人
    */
    @ApiModelProperty(value = "领用人")
    @TableField("receive_user_id")
    private Long receiveUserId;

    /**
    * 领用人名称(员工档案获取)
    */
    @ApiModelProperty(value = "领用人名称(员工档案获取)")
    @TableField("receive_user_name")
    private String receiveUserName;

    /**
    * 领用部门
    */
    @ApiModelProperty(value = "领用部门")
    @TableField("receive_dept_id")
    private Long receiveDeptId;

    /**
    * 领用部门名称(员工档案获取)
    */
    @ApiModelProperty(value = "领用部门名称(员工档案获取)")
    @TableField("receive_dept_name")
    private String receiveDeptName;

    /**
    * 存放地点
    */
    @ApiModelProperty(value = "存放地点")
    @TableField("location")
    private String location;

    /**
    * 领用日期
    */
    @ApiModelProperty(value = "领用日期")
    @TableField("receive_date")
    private Date receiveDate;

    /**
    * 预计归还日期
    */
    @ApiModelProperty(value = "预计归还日期")
    @TableField("expect_return_date")
    private Date expectReturnDate;

    /**
    * 预计闲置时间
    */
    @ApiModelProperty(value = "预计闲置时间")
    @TableField("expect_idle_date")
    private Date expectIdleDate;

    /**
    * 使用年限（年）
    */
    @ApiModelProperty(value = "使用年限（年）")
    @TableField("use_years")
    private Integer useYears;

    /**
    * 闲置原因
    */
    @ApiModelProperty(value = "闲置原因")
    @TableField("idle_reason")
    private String idleReason;

    /**
    * 入库日期
    */
    @ApiModelProperty(value = "入库日期")
    @TableField("entry_date")
    private Date entryDate;

    /**
    * 保养周期 1每季度 2每半年 3每年 4无需保养
    */
    @ApiModelProperty(value = "保养周期 1每季度 2每半年 3每年 4无需保养")
    @TableField("maintain_cycle")
    private Integer maintainCycle;

    /**
    * 年检/年审提醒日 MM-DD
    */
    @ApiModelProperty(value = "年检/年审提醒日 MM-DD")
    @TableField("annual_check_date")
    private String annualCheckDate;

    /**
    * 是否购置保险
    */
    @ApiModelProperty(value = "是否购置保险")
    @TableField("insured")
    private Boolean insured;

    /**
    * 保险单号
    */
    @ApiModelProperty(value = "保险单号")
    @TableField("insurance_no")
    private String insuranceNo;

    /**
    * 组织id
    */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    /**
    * 租户id
    */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;


}
