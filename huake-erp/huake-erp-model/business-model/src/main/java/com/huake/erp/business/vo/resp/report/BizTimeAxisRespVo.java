package com.huake.erp.business.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 时间轴返回数据
 *
 * @author heyangyang
 * @since 2024-10-31
 */
@Getter
@Setter
public class BizTimeAxisRespVo implements Serializable {

    @ApiModelProperty("时间轴")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date startDate;

    @ApiModelProperty("时间轴")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date endDate;
}
