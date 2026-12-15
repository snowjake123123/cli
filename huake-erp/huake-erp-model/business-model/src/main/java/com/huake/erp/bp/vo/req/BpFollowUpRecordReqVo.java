package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Set;

/**
 * 业务伙伴跟进记录查询条件参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("业务伙伴跟进记录查询条件参数实体类")
public class BpFollowUpRecordReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 3929715406492395983L;


    @ApiModelProperty("联系人id")
    private Long contactId;

    @ApiModelProperty("关联id（供货商/承运商/服务商id）")
    private Long objId;

    @ApiModelProperty("关联类型;0：供货商，1：承运商，2：服务商")
    private Integer objType;

    @ApiModelProperty("联系方向;1:进，2:出")
    private Integer isInto;

    @ApiModelProperty("分管人id")
    private Long chargeUserId;

    @ApiModelProperty("联系人所有邮箱集合")
    private Set<String> contactMails;

    @ApiModelProperty("当前登陆人id")
    private Long userId;

    @ApiModelProperty("组织结构id")
    private Long orgId;

    @ApiModelProperty("记录类型；1：邮件记录，2：联系记录，空则查询全部")
    private Integer recordType;

    @ApiModelProperty("当前用户id")
    private Long currentUserId;

}
