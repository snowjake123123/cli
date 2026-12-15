package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 银行账号筛选条件
 *
 * @author kimi
 * @since 2022-11-24
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysBankAccountReqVo", description = "SysBankAccountReqVo对象")
public class SysBankAccountReqVo extends PageVO {

    private static final long serialVersionUID = 712829069231699477L;

    /**
     * 银行账号状态
     */
    @ApiModelProperty("银行账号状态")
    private Integer accountStatus;
    /**
     * 所属模块id 系统设置时为org_id，客户为客户id，业务伙伴同理
     */
    @ApiModelProperty("所属模块id")
    @NotNull(message = "{NotNull.SysBankAccountReqVo.moduleId}")
    private Long moduleId;
    /**
     * 所属模块
     */
    @NotBlank(message = "{NotBlank.SysBankAccountReqVo.moduleName}")
    @ApiModelProperty("所属模块")
    private String moduleName;

    @ApiModelProperty("银行账户分类")
    private List<Integer> accountCategoryIds;

    /**
     * 构造器
     *
     * @param moduleId module
     */
    public SysBankAccountReqVo(Long moduleId) {
        this.moduleId = moduleId;
    }
}

