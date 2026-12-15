package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.enums.ContractTypeEnum;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 合同表
 *
 * @author antigravity
 * @since 2026-05-15
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_contract")
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "SysContract", description = "合同表-实体类")
public class SysContract extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 合同id
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("合同id")
    private Long contractId;

    /**
     * 合同编码
     */
    @ApiModelProperty("合同编码")
    private String contractCode;

    /**
     * 合同名称
     */
    @ApiModelProperty("合同名称")
    private String contractName;

    /**
     * 合同主体
     */
    @ApiModelProperty("合同主体")
    private String contractEntity;

    /**
     * 合同类型 1行政合同 2业务合同 3商务合同
     * {@link ContractTypeEnum}
     */
    @ApiModelProperty("合同类型")
    private Integer contractType;

    /**
     * 合同签订时间
     */
    @ApiModelProperty("合同签订时间")
    private Date agreementDate;

    /**
     * 单据类型
     */
    @ApiModelProperty("单据类型")
    private Integer billType;

    /**
     * 单据ID
     */
    @ApiModelProperty("单据ID")
    private Long billId;

    /**
     * 单据编码
     */
    @ApiModelProperty("单据编码")
    private String billCode;

    /**
     * 单据制单人ID
     */
    @ApiModelProperty("单据制单人ID")
    private Long billSourceCreateBy;

    /**
     * 单据制单人名称
     */
    @ApiModelProperty("单据制单人名称")
    private String billSourceCreateName;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;


    @ApiModelProperty("单据日期")
    private Date billDate;

    @ApiModelProperty("签约主体")
    private String signingEntity;

    @ApiModelProperty("合同制单人")
    private Long preparedBy;

    @ApiModelProperty("来源提交人")
    private Long submitBy;

    @ApiModelProperty("合同开始日期")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date contractStartDate;

    @ApiModelProperty("合同结束日期")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date contractEndDate;

    @ApiModelProperty("归档状态：0未归档，1已归档")
    private Integer archiveStatus;

    @ApiModelProperty("归档人")
    private Long archivedBy;

    @ApiModelProperty("归档时间")
    private Date archivedTime;

    @ApiModelProperty("删除人")
    private Long deletedBy;

    @ApiModelProperty("删除时间")
    private Date deletedTime;

    @ApiModelProperty("记录来源：0新建，1生成")
    private Integer recordSource;

}
