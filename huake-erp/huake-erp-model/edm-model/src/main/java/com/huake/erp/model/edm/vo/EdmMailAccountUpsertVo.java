package com.huake.erp.model.edm.vo;

import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Set;

/**
 * EDM邮箱账号 新增编辑VO
 *
 * @author xiaokang
 * @since 2024-07-02
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "EdmMailAccountUpsertVo邮箱账号", description = "EDM邮箱账号 新增编辑VO")
public class EdmMailAccountUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 221114035559248956L;

    @ApiModelProperty("归属用户ids或部门ids")
    @NotEmpty(message = "{NotEmpty.EdmMailAccountUpsertVo.objIds}")
    private Set<Long> objIds;

    @ApiModelProperty("邮箱账号id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.EdmMailAccountUpsertVo.accountId}")
    private Long accountId;

    @ApiModelProperty("邮箱昵称")
    private String accountNickname;

    @ApiModelProperty("邮箱账号")
    @NotBlank(message = "{NotBlank.EdmMailAccountUpsertVo.accountNo}")
    @Email(message = "{Email.EdmMailAccountUpsertVo.accountNo}")
    private String accountNo;

    @ApiModelProperty("密码|授权码")
    @NotBlank(message = "{NotBlank.EdmMailAccountUpsertVo.accountPass}")
    private String accountPass;

    @ApiModelProperty("账号类型 1-用户 2-部门")
    private Integer accountType;

    @ApiModelProperty("邮箱品牌id")
    private Long brandId;

    @ApiModelProperty("回复地址")
    private String replyAddress;


}
