package com.huake.erp.co.vo.resp;

import com.google.common.collect.Lists;
import com.huake.erp.co.vo.common.UserDeptExt;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 会议详情响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@ApiModel("会议详情响应实体类")
public class CoConferenceRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3212492496456687516L;

    @ApiModelProperty("会议基础信息")
    private CoConferenceBaseRespVo baseRespVo;

    @ApiModelProperty("参会人员集合")
    private List<UserDeptExt> userIdNames = Lists.newArrayList();

    @ApiModelProperty("参会部门集合")
    private List<UserDeptExt> deptIdNames = Lists.newArrayList();

    @ApiModelProperty("会议时间")
    private List<Integer> conferenceTimes;

}
