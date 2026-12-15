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
 * 承运商档案信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString
@ApiModel("承运商档案信息")
public class BpCarrierArchivesInfoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9163592737343289628L;

    @ApiModelProperty("承运商档案基础信息类")
    @NotNull(message = "{NotNull.BpCarrierArchivesInfoVo.carrierArchivesBaseVo}")
    private BpCarrierArchivesBaseVo carrierArchivesBaseVo;

    @ApiModelProperty("承运商档案详细信息类")
    @NotNull(message = "{NotNull.BpCarrierArchivesInfoVo.carrierArchivesDetailsVo}")
    private BpCarrierArchivesDetailsVo carrierArchivesDetailsVo;

    @ApiModelProperty("承运商档案修改信息")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.BpCarrierArchivesInfoVo.bpCarrierEditDataVo}")
    private BpCarrierEditDataVo bpCarrierEditDataVo;

    @ApiModelProperty("联系人信息")
    @Valid
    private List<SysContactVo> sysContactVo;

    @ApiModelProperty("银行账户信息")
    @Valid
    private List<SysBankAccountVo> bankAccountVo;

    @ApiModelProperty("服务项目")
    private List<BpCarrierServiceItemVo> serviceItemList;

}
