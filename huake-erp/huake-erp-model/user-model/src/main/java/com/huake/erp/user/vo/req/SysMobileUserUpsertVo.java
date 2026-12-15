package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 新增|编辑用户Vo对象---移动端
 *
 * @author kimi
 * @since 2024-01-17
 **/
@Data
@ApiModel(value = "SysMobileUserUpsertVo", description = "新增|编辑用户Vo对象---移动端")
public class SysMobileUserUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6869199127752358732L;

    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysMobileUserUpsertVo.userId}")
    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("中文姓名")
    @Size(message = "{Size.SysMobileUserUpsertVo.realName}", max = NumberConstants.TWENTY)
    private String realName;

    @Size(message = "{Size.SysMobileUserUpsertVo.userEnName}", max = NumberConstants.TWENTY)
    @ApiModelProperty("用户英文名")
    private String userEnName;

    @ApiModelProperty("联系邮箱")
    @Size(message = "{Size.SysMobileUserUpsertVo.contactEmail}", max = NumberConstants.ONE_HUNDRED)
    @Email(message = "{Email.SysMobileUserUpsertVo.contactEmail}")
    private String contactEmail;

    @ApiModelProperty("联系电话")
    @Size(message = "{Size.SysMobileUserUpsertVo.contactNumber}", max = NumberConstants.TWENTY)
    private String contactNumber;
}
