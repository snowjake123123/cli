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
 * 库存盘点计划分页列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ToString
@ApiModel("库存盘点计划分页列表响应实体类")
public class WmsInventoryCheckPlanPageVo implements Serializable {
    private static final long serialVersionUID = 9152838930375258455L;

    /**
     * 计划单id
     */
    @ApiModelProperty("计划单id,新增忽略")
    private Long planId;
    /**
     * 单据编号
     */
    @ApiModelProperty("计划编号")
    private String planCode;
    /**
     * 盘点日期
     */
    @ApiModelProperty("盘点日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date stockDate;
    /**
     * 计划名称
     */
    @ApiModelProperty("计划名称")
    private String planName;
    /**
     * 计划单状态
     */
    @ApiModelProperty("计划单状态；1：未生成，2：已生成")
    private Integer planState;
    /**
     * 盘点方式;1：全盘，2：按商品盘点
     */
    @ApiModelProperty("盘点方式;1：全盘，2：按商品盘点")
    private Integer inventoryType;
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
     * 盘点人姓名
     */
    @ApiModelProperty("盘点人姓名")
    private String checkerName;

}
