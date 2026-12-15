package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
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
 * 供货商档案信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-28
 */
@Getter
@Setter
@ToString
@ApiModel("供货商档案信息")
public class BpSupplierArchivesInfoVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8330743860542029483L;

    @ApiModelProperty("供货商档案基础信息类")
    @NotNull(message = "{NotNull.BpSupplierArchivesInfoVo.supplierArchivesBaseVo}")
    private BpSupplierArchivesBaseVo supplierArchivesBaseVo;

    @ApiModelProperty("供货商档案详细信息类")
    @NotNull(message = "{NotNull.BpSupplierArchivesInfoVo.supplierArchivesDetailsVo}")
    private BpSupplierArchivesDetailsVo supplierArchivesDetailsVo;

    @ApiModelProperty("供货商档案修改信息")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.BpSupplierArchivesInfoVo.bpSupplierEditDataVo}")
    private BpSupplierEditDataVo bpSupplierEditDataVo;

    @ApiModelProperty("联系人信息")
    @Valid
    private List<SysContactVo> sysContactVo;

    @ApiModelProperty("银行账户信息")
    @Valid
    private List<SysBankAccountVo> bankAccountVo;

}
