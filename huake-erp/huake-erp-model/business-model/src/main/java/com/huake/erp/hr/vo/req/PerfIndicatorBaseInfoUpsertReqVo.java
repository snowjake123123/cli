package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.entity.PerfIndicatorAppraisalCriteria;
import com.huake.erp.hr.entity.PerfIndicatorAppraisalLabel;
import com.huake.erp.hr.entity.PerfIndicatorAppraisalObject;
import com.huake.erp.hr.entity.PerfIndicatorBaseInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 新增指标信息
 *
 * @author heyangyang
 * @since 2024-07-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "PerfIndicatorBaseInfoUpsertReqVo", description = "新增指标信息")
public class PerfIndicatorBaseInfoUpsertReqVo extends PerfIndicatorBaseInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9037201454306497904L;

    @ApiModelProperty(value = "考核对象列表")
    private List<PerfIndicatorAppraisalObject> appraisalObjectList;

    @Size(min = 1, message = "{Size.PerfIndicatorBaseInfoUpsertReqVo.appraisalCriteriaList}")
    @ApiModelProperty(value = "考核标准列表")
    private List<PerfIndicatorAppraisalCriteria> appraisalCriteriaList;

    @ApiModelProperty(value = "考核标签")
    private List<PerfIndicatorAppraisalLabel> appraisalLabelList;

}
