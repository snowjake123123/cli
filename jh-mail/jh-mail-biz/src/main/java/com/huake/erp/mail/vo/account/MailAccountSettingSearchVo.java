package com.huake.erp.mail.vo.account;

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
 * 限制建档查询
 *
 * @author xiaokang
 * @since 2024-04-29
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailAccountSettingSearchVo", description = "MailAccountSettingSearchVo 对象")
public class MailAccountSettingSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -2703404221935084813L;

    @ApiModelProperty("限制建档类型 0-系统预置 1-内部邮箱 2-用户录入")
    private List<Integer> restrictArchiveType;

    @ApiModelProperty("业务类型 0-限制建档 1-建档例外 2-黑名单 3-自动清理")
    private Integer type;
}
