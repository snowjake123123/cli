package com.huake.erp.mail.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 新增/修改 邮件归并
 *
 * @author heyangyang
 * @since 2023-09-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailMergerUpsertVo", description = "新增/修改 邮件归并")
public class MailMergerUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6583466280235516687L;

    /**
     * 邮件id
     */
    @ApiModelProperty(value = "邮件id")
    @NotNull(message = "{NotNull.MailMergerUpsertVo.mailId}")
    private Long mailId;

    @ApiModelProperty(value = "邮件发件人")
    @NotBlank(message = "{NotBlank.MailMergerUpsertVo.fromAddress}")
    private String fromAddress;

    /**
     * 源单类型(BizSourceBillTypeEnum)58 - 客户档案
     */
    @ApiModelProperty(value = "源单类型(BizSourceBillTypeEnum)58:客户档案 59:供货商 60:承运商 61:往来单位")
    @Range(min = 58, max = 61, message = "{Range.MailMergerUpsertVo.sourceBillType}")
    @NotNull(message = "{NotNull.MailMergerUpsertVo.sourceBillType}")
    private Integer sourceBillType;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "请选择要设置的档案数据")
    @NotNull(message = "{NotNull.MailMergerUpsertVo.sourceBillId}")
    private Long sourceBillId;

}
