package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈规则备选人员项（主谈人缺位时按选择顺序顶替，GGXM-2771 重构）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkCandidateUserVo", description = "面谈规则备选人员项")
public class HrTalkCandidateUserVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("备选人员账号id")
    private Long userId;

    @ApiModelProperty("备选人员姓名")
    private String userName;

    @ApiModelProperty("账号状态: 0 正常 1 已禁用 2 已删除(R-13 查看态标记,保存请求可不传)")
    private Integer status;
}
