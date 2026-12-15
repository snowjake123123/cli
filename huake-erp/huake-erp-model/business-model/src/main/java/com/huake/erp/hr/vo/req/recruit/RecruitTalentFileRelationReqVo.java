package com.huake.erp.hr.vo.req.recruit;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 人才档案关联信息列表请求对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-26
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("人才档案关联信息列表请求对象")
public class RecruitTalentFileRelationReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -5856398643287919920L;

    @ApiModelProperty("招聘职位")
    private List<String> postNames;

    @ApiModelProperty("求职状态")
    private List<Integer> seekStatuses;

    @ApiModelProperty("性别")
    private List<Integer> genders;

    @ApiModelProperty("学历")
    private List<Integer> educations;

    @ApiModelProperty("面试状态")
    private List<Integer> status;

    @ApiModelProperty("排序字段枚举")
    private String sortField;

    @ApiModelProperty("排序标识")
    private String sortMark;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("offer状态")
    private List<Integer> offerStatuses;

}
