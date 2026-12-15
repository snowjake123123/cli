package com.huake.erp.mail.api.vo;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

/**
 * 邮箱账号对应的档案信息 客户、业务伙伴等
 *
 * @author xiaokang
 * @since 2023-09-06
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "MailFromArchivesVo", description = "MailFromArchivesVo 对象")
public class MailFromArchivesVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2493125384521861097L;

    @ApiModelProperty("邮箱账号")
    private String fromAddress;

    @ApiModelProperty("是否建档")
    private Boolean isArchives = false;

    @ApiModelProperty("档案信息")
    private Set<MailArchiveInfo> archiveInfos = new HashSet<>();

    public void setArchiveInfos(Set<MailArchiveInfo> archiveInfos) {
        this.archiveInfos = MailArchiveInfo.sort(archiveInfos);
        if (CollUtil.isNotEmpty(this.archiveInfos)) {
            this.isArchives = true;
        }
    }

}
