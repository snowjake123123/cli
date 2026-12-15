package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-22
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PerfIndicatorInfoReqVo", description = "信息管理数据查询条件实体类")
public class PerfIndicatorInfoReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 1632182950389125514L;

    /** PerfIndicatorInfoTypeEnum */
    @ApiModelProperty("信息类型，0:权重，1:来源，2:标签")
    private Integer type;

    @ApiModelProperty("状态")
    private Boolean status;

}
