package com.huake.erp.mail.vo.box;

import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 邮箱账号数量概览
 *
 * @author xiaokang
 * @since 2024-04-10
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
public class MailBoxCountVo {

    private Long accountId;

    private String accountNo;

    @ApiModelProperty("分管人id")
    private Long userId;

    @ApiModelProperty("分管人姓名")
    private String chargeUserName;

    private Long tenantId;

    private Long orgId;

    @ApiModelProperty("邮箱文件夹数量概览")
    private List<MailFolderCountVo> folderCountVos;

}
