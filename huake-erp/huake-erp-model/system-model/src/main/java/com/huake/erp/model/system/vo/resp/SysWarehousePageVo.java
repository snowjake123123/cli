package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 仓库信息表(SysWarehouse)响应视图类
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-23
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysWarehousePageVo", description = "SysWarehousePageVo对象")
public class SysWarehousePageVo {

    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    private Long warehouseId;

    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    private String warehouseName;

    /**
     * 仓库编码
     */
    @ApiModelProperty("仓库编码")
    private String warehouseCode;

    /**
     * 仓库状态 0启用1禁用
     */
    @ApiModelProperty("仓库状态 0启用1禁用")
    private Integer warehouseStatus;

    /**
     * 仓库类型 1-标准 2-赠品 3-次品
     */
    @ApiModelProperty("仓库类型 1-标准 2-赠品 3-次品")
    private Integer warehouseType;

    /**
     * 分管部门id
     */
    @ApiModelProperty("分管部门id")
    private Long deptId;

    /**
     * 分管部门名称
     */
    @ApiModelProperty("分管部门名称")
    private String deptName;

    /**
     * 仓库主管id
     */
    @ApiModelProperty("仓库主管id")
    private Long warehouseLeader;

    /**
     * 仓库主管姓名
     */
    @ApiModelProperty("仓库主管姓名")
    private String warehouseLeaderName;

    /**
     * 是否允许负数0启用1禁用
     */
    @ApiModelProperty("是否允许负数0启用1禁用")
    private Integer allowNegative;

    /**
     * 是否启用仓位管理0启用1禁用
     */
    @ApiModelProperty("是否启用仓位管理0启用1禁用")
    private Integer positionManagement;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    private Long createBy;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    /**
     * 更新人
     */
    @ApiModelProperty("更新人")
    private Long updateBy;

    /**
     * 更新人姓名
     */
    @ApiModelProperty("更新人姓名")
    private String updateName;

    /**
     * 更新时间
     */
    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;


}
