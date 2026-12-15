package com.huake.erp.co.vo.req.work;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 工时统计查询
 *
 * @author zhangfan
 * @since 2024-05-15
 **/
@Getter
@Setter
@ApiModel(value = "CoWorkHourReqVo", description = "工时统计查询入参")
public class CoWorkHourReqVo extends PageVO implements Serializable {

    /**
     * 开始时间
     */
    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date beginTime;

    /**
     * 结束时间
     */
    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    /**
     * 类型
     */
    @ApiModelProperty("类型(计划:1/任务:2)")
    private Integer type;

}
