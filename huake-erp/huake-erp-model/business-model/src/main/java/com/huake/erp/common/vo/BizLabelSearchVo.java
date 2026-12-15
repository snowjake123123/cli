package com.huake.erp.common.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class BizLabelSearchVo extends PageVO {
    /**
     * 类型(漏斗查询)
     */
    @ApiModelProperty("类型(漏斗查询)")
    private List<Long> type;
    
    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;
    
    @ApiModelProperty("创建人漏斗")
    private List<Long> createUser;
}
