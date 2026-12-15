package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.PerfIndicatorAppraisalObject;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 考核对象返回数据
 *
 * @author heyangyang
 * @since 2024-07-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(description = "考核对象返回数据", value = "PerfIndicatorAppraisalObjectRespVo")
public class PerfIndicatorAppraisalObjectRespVo extends PerfIndicatorAppraisalObject implements Serializable {

    @ApiModelProperty(value = "考核对象名称")
    private String objName;

}
