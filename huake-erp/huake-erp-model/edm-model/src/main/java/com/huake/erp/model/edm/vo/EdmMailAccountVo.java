package com.huake.erp.model.edm.vo;

import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.edm.entity.EdmMailAccount;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.util.List;
import java.util.Set;

/**
 * EDM邮箱账号信息表
 *
 * @author xiaokang
 * @since 2024-07-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmMailAccountVo邮箱账号", description = "EDM邮箱账号VO")
public class EdmMailAccountVo extends EdmMailAccount {

    @Serial
    private static final long serialVersionUID = 221114035559248956L;

    @ApiModelProperty("归属用户ids或部门ids")
    @NotEmpty(message = "{NotEmpty.EdmMailAccountVo.objIds}")
    private Set<Long> objIds;

    @ApiModelProperty("用户或部门list")
    private List<DownListVo> list;


}
