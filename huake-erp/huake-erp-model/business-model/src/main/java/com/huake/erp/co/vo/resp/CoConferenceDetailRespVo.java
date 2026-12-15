package com.huake.erp.co.vo.resp;

import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.co.entity.CoConferenceRelatedItems;
import com.huake.erp.co.vo.common.UserDeptExt;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-02-25
 */
@Getter
@Setter
@ToString
@ApiModel("会议详情响应实体类")
public class CoConferenceDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2710151391417401988L;

    @ApiModelProperty("基础信息")
    private CoConferenceBaseInfo baseInfo;

    @ApiModelProperty("会议纪要/会议决议/智能转写/智能纪要")
    private List<CoConferenceRelatedItems> relatedItems;

    @ApiModelProperty("参会人员")
    private List<UserDeptExt> userIdNames;

    @ApiModelProperty("参会部门")
    private List<String> deptIdNames;

    @ApiModelProperty(value = "附件信息")
    private List<BizFileResp> files;

    @ApiModelProperty("编辑权限")
    private Boolean editPermission;

}
