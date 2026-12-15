package com.huake.erp.mail.vo.account;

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
 * @author xiaokang
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailAccountReqVo", description = "MailAccountReqVo 对象")
public class MailAccountReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -2493125384521861097L;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("邮箱使用者id")
    private Long userId;

    /**
     * 0-启用
     * 1-停用
     */
    @ApiModelProperty("邮箱启用状态")
    private Integer accountStatus;

    /**
     * 邮箱启用状态
     */
    @ApiModelProperty("邮箱启用状态")
    private Set<Integer> accountStatusList;

    /**
     * 邮箱启用状态
     */
    @ApiModelProperty("服务器同步开关")
    private Set<Boolean> serverSyncSwitchList;


}
