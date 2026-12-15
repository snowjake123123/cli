package com.huake.erp.wms.vo.resp.inv;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 库存盘点单分页列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-05
 */
@Getter
@Setter
@ToString
@ApiModel("库存盘点单分页列表响应实体类")
public class WmsInventoryCheckBillPageVo implements Serializable {
    private static final long serialVersionUID = 5558759819101848674L;

    /**
     * 盘点单id
     */
    @ApiModelProperty("盘点单id")
    private Long checkId;
    /**
     * 盘点单编号
     */
    @ApiModelProperty("盘点单编号")
    private String checkCode;
    /**
     * 计划名称
     */
    @ApiModelProperty("计划名称")
    private String planName;
    /**
     * 盘点日期
     */
    @ApiModelProperty("盘点日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date stockDate;
    /**
     * 盘点单单状态
     */
    @ApiModelProperty("盘点单状态")
    private Integer checkState;
    /**
     * 盘点方式;1：全盘，2：按商品盘点
     */
    @ApiModelProperty("盘点方式")
    private Integer inventoryType;
    /**
     * 来源单据id
     */
    @ApiModelProperty("来源单据id")
    private Long sourceOrderId;
    /**
     * 来源单据编号
     */
    @ApiModelProperty("来源单据编号")
    private String sourceOrderCode;
    /**
     * 盘点说明
     */
    @ApiModelProperty("盘点说明")
    private String remark;
    /**
     * 创建人姓名
     */
    @ApiModelProperty("制单人")
    private String createName;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    private Integer flowState;
    /**
     * 盘点人姓名
     */
    @ApiModelProperty("盘点人姓名")
    private String checkerName;

}
