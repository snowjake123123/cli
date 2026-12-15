package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 还款单详细信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("还款单详细信息响应实体类")
public class FmsRepaymentBillBaseDetailVo extends PrintModel {
    @Serial
    private static final long serialVersionUID = -4705837212311810464L;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("打印模板id")
    private Long printTemplateId;

    @ApiModelProperty("打印模板名称")
    private String printTemplateName;

    @ApiModelProperty("还款人部门id")
    private Long deptId;

    @ApiModelProperty("还款人部门名称")
    private String deptName;


    @ApiModelProperty("结算方式Id")
    private Long settlementModeId;

    @ApiModelProperty("结算方式")
    private String settlementMode;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @ApiModelProperty("还款总额")
    private BigDecimal totalRepayment;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人名称（还款人）")
    private String createName;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @ApiModelProperty("还款信息")
    private List<FmsRepaymentInfoRespVo> repaymentRecords;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileResps;

}
