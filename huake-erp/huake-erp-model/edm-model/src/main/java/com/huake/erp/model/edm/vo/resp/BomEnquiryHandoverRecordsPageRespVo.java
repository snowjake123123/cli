package com.huake.erp.model.edm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-09-29
 */
@Getter
@Setter
public class BomEnquiryHandoverRecordsPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3008568728324823986L;

    @ApiModelProperty(value = "被分发人名称")
    private Long recipientId;

    @ApiModelProperty(value = "被分发人名称")
    private String recipientName;

    @ApiModelProperty(value = "分发人名称")
    private String dispenserName;

    @ApiModelProperty(value = "分发时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date dispenserTime;

    @ApiModelProperty(value = "月分发次数")
    private Long recordsMonthCount;

}
