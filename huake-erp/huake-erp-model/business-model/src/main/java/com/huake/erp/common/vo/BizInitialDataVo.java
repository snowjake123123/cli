package com.huake.erp.common.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author xiaokang
 * @since 2024-01-11
 */

@Data
@ApiModel(value = "BizInitialDataVo", description = "期初数据")
public class BizInitialDataVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7299820117327646764L;

    @ApiModelProperty(value = "批次ID")
    private Long batchId;

    @ApiModelProperty(value = "批次号")
    private String batchNo;

    @ApiModelProperty(value = "导入业务类型")
    private Integer billType;

    @ApiModelProperty(value = "导入时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "导入人名称")
    private String createByName;

    @ApiModelProperty(value = "业务数据id")
    private Long billId;

    @ApiModelProperty(value = "业务数据编码")
    private String billCode;

    @ApiModelProperty(value = "业务数据二级id")
    private Long secondLevelBillId;

    @ApiModelProperty(value = "业务数据二级编码")
    private String secondLevelBillCode;

    @ApiModelProperty(value = "业务数据中文名称")
    private String billCnName;

    @ApiModelProperty(value = "业务数据英文名称")
    private String billEnName;

    @ApiModelProperty(value = "业务数据英文名称")
    private String wareHouseName;

    @ApiModelProperty(value = "库存总数")
    private BigDecimal invCount = BigDecimal.ZERO;


}
