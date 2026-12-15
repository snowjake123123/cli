package com.huake.erp.hr.vo.req.scheme;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeDeptPostVo;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 列表查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("列表查询参数实体类")
public class PerfSchemeReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -1400063544922455296L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("方案类型")
    private List<Integer> schemeType;

    @ApiModelProperty("方案状态")
    private List<Integer> status;

    @ApiModelProperty("方案id集合")
    private List<Long> ids;

    @ApiModelProperty("考核部门")
    private List<Long> deptIds;

    @ApiModelProperty("考核岗位")
    private List<Long> postIds;

    @ApiModelProperty("考核周期")
    private List<Integer> cycleTypes;

    @ApiModelProperty("审核状态")
    private List<Integer> flowStatuses;

    @ApiModelProperty("排序字段，1：评估时间，2：创建时间")
    private String sortField;

    @ApiModelProperty("排序标记(asc:正序，desc：倒序)")
    private String sortMark;

    @ApiModelProperty("申诉状态")
    private List<Integer> appealStatuses;

    @ApiModelProperty(value = "权限用户集合", hidden = true)
    private Set<Long> authUserIds;

    @ApiModelProperty(value = "权限用户的部门岗位信息", hidden = true)
    private List<PerfSchemeDeptPostVo> deptPostList;

    @ApiModelProperty(value = "当前登录用户id", hidden = true)
    private Long currentUserId;

}
