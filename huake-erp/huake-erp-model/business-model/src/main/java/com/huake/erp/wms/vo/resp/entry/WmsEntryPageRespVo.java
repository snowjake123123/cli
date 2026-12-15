package com.huake.erp.wms.vo.resp.entry;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 其他订单获取入库单数据
 *
 * @author heyangyang
 * @since 2023-05-30
 */

@Setter
@Getter
@ToString
@ApiModel(value = "WmsEntryPageRespVo", description = "WmsEntryPageRespVo")
public class WmsEntryPageRespVo implements Serializable {
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long entryId;

    /**
     * 单据日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    private Date billDate;

    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String billCode;

    /**
     * 业务类型：3采购订单4入库检验单7生产任务单
     */
    @ApiModelProperty(value = "业务类型：3采购订单4入库检验单7生产任务单", hidden = true)
    @JsonIgnore
    private Integer entryType;

    /**
     * 业务类型名称
     */
    @ApiModelProperty(value = "业务类型名称")
    private String entryTypeName;

    /**
     * 业务伙伴
     */
    @ApiModelProperty("业务伙伴")
    private String corporationName;

    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;

    /**
     * 制单人名称
     */
    @ApiModelProperty("制单人名称")
    @TableField(exist = false)
    private String preparedName;

    /**
     * 承运商名称
     */
    @ApiModelProperty("承运商名称")
    private String carrierName;

    /**
     * 源单制单人
     */
    @ApiModelProperty("源单制单人")
    private String sourceBillPreparedName;

}
