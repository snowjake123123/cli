package com.huake.erp.model.system.entity.buildin;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-09-02
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("m_logistics_company_info")
@ApiModel(value = "MLogisticsCompanyInfo", description = "物流公司信息表")
public class MLogisticsCompanyInfo {

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty(value = "物流公司名称")
    private String companyName;

    @ApiModelProperty(value = "物流公司编码")
    private String companyCode;

    @ApiModelProperty("快递100编码")
    private String kuaidi100Code;

    @ApiModelProperty("启用状态：0-禁用，1-启用（默认启用）")
    private Integer status;

    @ApiModelProperty("是否系统内置：0-否，1-是（默认是）")
    private Integer isSystem;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("创建时间（年月日）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("最后修改人ID")
    private Long updateBy;

    @ApiModelProperty("最后修改时间（年月日）")
    private Date updateTime;

    @ApiModelProperty("排序号（值越大越靠前，支持手动调整）")
    private Integer sort;

    @ApiModelProperty("删除标志：0-正常，1-已删除（软删除）")
    private Integer deleteFlag;

}
