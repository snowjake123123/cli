package com.huake.erp.model.workflow.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-03-08
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "PcsMyApplyListReq", description = "我的申请列表-入参")
public class PcsMyApplyListReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 6321173449948005108L;

    @ApiModelProperty(value = "提交时间-开始")
    private Date startTime;

    @ApiModelProperty(value = "提交时间-结束")
    private Date endTime;

    @ApiModelProperty(value = "单据类型")
    private List<Integer> billTypeList;

    @ApiModelProperty(value = "发起人/制单人ID", hidden = true)
    private Long userId;

    @ApiModelProperty(value = "流程状态 0-待审核，1-审核通过，2-审核驳回，3-异常关闭，4-未提交，5-已取消")
    private List<Integer> flowStateList;

    @ApiModelProperty("组织id列表")
    private List<Long> orgIdList;
}
