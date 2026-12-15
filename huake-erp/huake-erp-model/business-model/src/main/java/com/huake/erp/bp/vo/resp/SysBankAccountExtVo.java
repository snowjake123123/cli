package com.huake.erp.bp.vo.resp;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.system.entity.SysBankAccount;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-27
 */
@Getter
@Setter
@ToString
@ApiModel("业务伙伴对应银行账户信息")
public class SysBankAccountExtVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -5519870433728744122L;

    @ApiModelProperty("银行账户信息")
    private Page<SysBankAccount> page;

    @ApiModelProperty("银行账户对应业务伙伴名称")
    private String bpName;

}
