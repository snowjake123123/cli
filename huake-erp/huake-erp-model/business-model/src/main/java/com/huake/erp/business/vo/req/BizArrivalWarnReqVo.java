package com.huake.erp.business.vo.req;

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

/**
 * 入库通知单列表查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("入库通知单列表查询参数实体类")
public class BizArrivalWarnReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -3446641596239438330L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("排序字段，0：单据日期，1：入库日期")
    private Integer sortField;

    @ApiModelProperty("排序类型，ASC：升序，DESC：降序")
    private String sortType;

}
