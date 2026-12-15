package com.huake.erp.wms.vo.resp.inv;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Date;

/**
 * @author wangkai
 * @since 2023-10-08
 */
@Data
public class WmsMobileInvRecordVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2926017029466536758L;

    @ApiModelProperty(value = "仓位ID")
    private Long positionId;

    @ApiModelProperty(value = "仓位编码")
    private String positionCode;

    @ApiModelProperty(value = "操作类型")
    private Integer operateType;

    @ApiModelProperty(value = "操作类型名称")
    private String operateTypeName;

    @ApiModelProperty(value = "操作数量")
    private BigDecimal operateCount;

    @ApiModelProperty(value = "操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operateTime;

    @ApiModelProperty(value = "订单类型")
    private Integer orderType;

    @ApiModelProperty(value = "单据类型")
    private String orderTypeName;

    @ApiModelProperty(value = "单据编码")
    private String orderCode;

    @ApiModelProperty(value = "制单人")
    private String orderCreateName;


    @ApiModelProperty(value = "库存ID")
    private Long invId;

    @ApiModelProperty(value = "记录ID", hidden = true)
    @JsonIgnore
    private BigInteger recordId;
}
