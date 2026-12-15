package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 报关委托书基础信息表(WmsDeclarationEntrustBase)实体类
 *
 * @author jiangzc
 * @since 2023-06-02
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "wms_declaration_entrust_base")
@ApiModel(value = "WmsDeclarationEntrustBase", description = "报关委托书基础信息表-实体类")
public class WmsDeclarationEntrustBase implements Serializable {

    @Serial
    private static final long serialVersionUID = -65040813597824897L;
    /**
     * 委托书id
     */
    @ApiModelProperty("委托书id")
    @TableId(value = "entrust_id", type = IdType.ASSIGN_ID)
    private Long entrustId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String billCode;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;
    /**
     * 单据类型
     */
    @ApiModelProperty("单据类型")
    private String billType;
    /**
     * 单据状态 1-未完成 3-已完成
     */
    @ApiModelProperty("单据状态 1-未完成 3-已完成")
    private Integer billStatus;
    /**
     * 源报关合同id
     */
    @ApiModelProperty("源报关合同id")
    private Long sourceContractId;
    /**
     * 源报关合同编号
     */
    @ApiModelProperty("源报关编号")
    private String sourceContractCode;

    @ApiModelProperty("合同编号")
    private String contractNo;
    /**
     * 源合同日期
     */
    @ApiModelProperty("源合同日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sourceContractDate;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;
    /**
     * 客户原始id
     */
    @ApiModelProperty("客户原始id")
    private Long originalCustomerId;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 客户所在国家
     */
    @ApiModelProperty("客户所在国家")
    private String customerCountryName;
    /**
     * 销售公司
     */
    @ApiModelProperty("销售公司")
    private String orgName;
    /**
     * 原产地
     */
    @ApiModelProperty("原产地")
    private String originPlace;
    /**
     * 贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易
     */
    @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易")
    private Integer formCommerce;
    /**
     * 报关单号
     */
    @ApiModelProperty("报关单号")
    private String entrustNumber;
    /**
     * 提运单号
     */
    @ApiModelProperty("提运单号")
    private String waybillNumber;
    /**
     * 包装数量
     */
    @ApiModelProperty("包装数量")
    private Integer parcelCount;
    /**
     * 包装毛重
     */
    @ApiModelProperty("包装毛重")
    private BigDecimal grossWeight;
    /**
     * 包装净重
     */
    @ApiModelProperty("包装净重")
    private BigDecimal netWeight;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty(value = "打印模板")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long printTemplate;

    @ApiModelProperty(value = "打印模板名称")
    private String templateName;
    /**
     * 打印状态
     */
    @ApiModelProperty("打印状态")
    private Integer printStatus;
    /**
     * 打印次数
     */
    @ApiModelProperty("打印次数")
    private Integer printTimes;
    /**
     * 创建人id
     */
    @ApiModelProperty("创建人id")
    private Long createBy;
    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人名称")
    private String createName;
    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private Long createTime;
    /**
     * 更新人
     */
    @ApiModelProperty("更新人")
    private Long updateBy;
    /**
     * 更新时间
     */
    @ApiModelProperty("更新时间")
    private Long updateTime;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
