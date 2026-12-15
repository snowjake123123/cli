package com.huake.erp.bp.vo.req;

import com.huake.erp.model.system.vo.req.SysBankAccountVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 服务商档案信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-04
 */
@Getter
@Setter
@ToString
@ApiModel("服务商档案信息")
public class BpDealingsArchivesInfoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4093271759522513796L;

    @ApiModelProperty("服务商档案基础信息类")
    @NotNull(message = "{NotNull.BpDealingsArchivesInfoVo.dealingsArchivesBaseVo}")
    private BpDealingsArchivesBaseVo dealingsArchivesBaseVo;

    @ApiModelProperty("服务商档案详细信息类")
    @NotNull(message = "{NotNull.BpDealingsArchivesInfoVo.dealingsArchivesDetailsVo}")
    private BpDealingsArchivesDetailsVo dealingsArchivesDetailsVo;

    @ApiModelProperty("服务商档案修改信息")
    @NotNull(message = "{NotNull.BpDealingsArchivesInfoVo.bpDealingEditDataVo}")
    private BpDealingEditDataVo bpDealingEditDataVo;

    @ApiModelProperty("联系人信息")
    @Valid
    private List<SysContactVo> sysContactVo;

    @ApiModelProperty("银行账户信息")
    @Valid
    private List<SysBankAccountVo> bankAccountVo;

}
