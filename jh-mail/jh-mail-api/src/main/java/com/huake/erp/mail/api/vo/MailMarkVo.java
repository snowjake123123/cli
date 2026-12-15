package com.huake.erp.mail.api.vo;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.mail.api.enums.MailMarkTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author xiaokang
 * @since 2023-02-14
 */
@Builder
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "MailMarkVo", description = "邮件批量标记VO对象")
public class MailMarkVo {

    @ApiModelProperty("邮件ids")
    @NotEmpty(message = "{NotEmpty.MailMarkVo.mailIds}")
    private List<Long> mailIds;

    @ApiModelProperty("邮件列表（包含邮件ID和类型）")
    private List<MailVo> mailVos;

    @ApiModelProperty("邮件箱类型 1-收件箱 2-发件箱")
    private Integer folderType;

    /**
     * //  0-已读|未读 1-已处理|未处理 2-标记重要邮件|取消标记重要邮件 3-回收
     *
     * @see MailMarkTypeEnum
     */
    @ApiModelProperty("操作类型")
    @NotNull(message = "{NotNull.MailMarkVo.markType}")
    private Integer markType;

    @ApiModelProperty("操作类型值")
    @NotNull(message = "{NotNull.MailMarkVo.markValue}")
    private Boolean markValue;

    public void setMailVos(List<MailVo> mailVos) {
        this.mailVos = mailVos;
        if (mailVos != null) {
            this.mailIds = mailVos.stream().map(MailVo::getMailId).collect(Collectors.toList());
        }
    }

    //todo 待前端传值后删除
    public void setMarkType(Integer markType) {
        this.markType = markType;
        // 当操作类型为回收或删除时，确保分发类型有默认值
        if ((MailMarkTypeEnum.RECYCLE.getKey() == markType || MailMarkTypeEnum.DEPRECATED.getKey() == markType)
                && CollUtil.isNotEmpty(mailVos)) {
            mailVos.stream()
                    .filter(mailVo -> mailVo.getDispenseType() == null)
                    .forEach(mailVo -> mailVo.setDispenseType(0));
        }
    }
}
