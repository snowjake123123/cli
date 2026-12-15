package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.PerfIndicatorBaseInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 指标返回类
 *
 * @author heyangyang
 * @since 2024-07-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(description = "指标返回类", value = "PerfIndicatorBaseInfoPageRespVo")
public class PerfIndicatorBaseInfoPageRespVo extends PerfIndicatorBaseInfo implements Serializable {

    @ApiModelProperty("指标分类名称")
    private String categoryName;

    @ApiModelProperty("考核对象")
    private List<PerfIndicatorAppraisalObjectRespVo> perfIndicatorAppraisalObjectList;

}
