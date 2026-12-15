package com.huake.erp.hr.vo.resp.recruit;

import com.huake.erp.hr.entity.recruit.RecruitResumeManage;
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
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-07
 */
@Getter
@Setter
@ToString
@ApiModel("简历详情响应对象")
public class RecruitResumeManageRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -3268578151182460224L;

    @ApiModelProperty("简历信息")
    private RecruitResumeManage resumeManageVo;

    @ApiModelProperty("简历附件信息")
    private List<BizFileResp> fileResp;
}
