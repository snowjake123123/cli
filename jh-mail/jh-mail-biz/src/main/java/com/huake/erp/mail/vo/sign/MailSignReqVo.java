package com.huake.erp.mail.vo.sign;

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
 * @author xiaokang
 * @since 2023-02-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailSignReqVo", description = "邮件签名查询入参 对象")
public class MailSignReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -799411732006400014L;

    @ApiModelProperty("签名类型 0-公司 1-个人")
    private Integer signType;

    @ApiModelProperty("签名是否启用 0-启用 1-停用")
    private Integer signStatus;


    @ApiModelProperty("邮箱账号id")
    private Long accountId;

    @ApiModelProperty(value = "部门ids", hidden = true)
    private List<Long> deptIds;

    @ApiModelProperty(value = "角色ids", hidden = true)
    private List<Long> roleIds;

    @ApiModelProperty(value = "创建日期排序 asc 升序  desc降序")
    private String createTimeSort;

}
