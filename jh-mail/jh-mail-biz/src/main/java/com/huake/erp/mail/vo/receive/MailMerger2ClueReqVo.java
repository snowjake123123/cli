package com.huake.erp.mail.vo.receive;

import com.huake.erp.mail.entity.MailInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Set;


/**
 * 邮件接收触发 自动归并到线索邮件 入参VO
 *
 * @author xiaokang
 * @since 2024-06-02
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "MailMerger2ClueReqVo", description = "邮件接收触发 自动归并到线索邮件 入参VO")
public class MailMerger2ClueReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6783601735977345570L;

    @ApiModelProperty("被分发线索用户ids")
    private Set<Long> dispenseAccountUserIds;

    @ApiModelProperty("类型 1-分发 2-归并")
    private MailInfo mailInfo;


}
