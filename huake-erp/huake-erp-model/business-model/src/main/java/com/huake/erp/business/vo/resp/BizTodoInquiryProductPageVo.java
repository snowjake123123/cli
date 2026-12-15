package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 待询价产品列表响应实体类
 *
 * @author lwk
 * @version 1.0
 * @since 2025-07-09
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("待询价产品列表响应实体类")
public class BizTodoInquiryProductPageVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -2744022554790034074L;

    @ApiModelProperty("销售询价单询价产品主键ID")
    private Long id;

    @ApiModelProperty("询价单主键id")
    private Long inquiryId;

    @ApiModelProperty("单据编号")
    private String sheetCode;

    @ApiModelProperty("询价人名称")
    private String preparedName;

    @ApiModelProperty("询价人名称")
    private String purPreparedName;

    @ApiModelProperty("询价人")
    private Long preparedBy;

    @ApiModelProperty("所属部门")
    private Long deptId;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("询价数量")
    private String inquiryNumber;

    @ApiModelProperty("备注")
    private String needDescription;

    @ApiModelProperty("创建日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty("产品数量")
    private String pdNumber;

    @ApiModelProperty(value = "产品备注(从采购询价单来)")
    private String pdRemark;

    @ApiModelProperty(value = "未建档的产品临时主图")
    private Long tempFileObjId;

    @ApiModelProperty("缩略图")
    private String pdMainPath;

    @ApiModelProperty("询价产品")
    private List<BizTodoInquiryProductPageVo> products;

}
