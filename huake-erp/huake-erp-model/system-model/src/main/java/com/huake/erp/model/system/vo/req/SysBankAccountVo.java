package com.huake.erp.model.system.vo.req;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 银行账号Vo
 *
 * @author kimi
 * @since 2022-11-24
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysBankAccountVo", description = "SysBankAccountVo对象")
public class SysBankAccountVo {
    /**
     * 银行账户id
     */
    @ApiModelProperty("银行账户id")
    private Long accountId;
    /**
     * 银行账户编号 系统设置模块通过编码规则生成
     */
    @ApiModelProperty("银行账户编号 系统设置模块通过编码规则生成")
    private String accountCode;
    /**
     * 银行账户名称.
     */
    @ApiModelProperty("银行账户名称")
    @Size(message = "{Size.SysBankAccountVo.accountName}", max = 64)
    private String accountName;
    /**
     * 银行账户类型 例如中行基本户，手动输入
     */
    @ApiModelProperty("银行账户类型 例如中行基本户，手动输入")
    @NotBlank(message = "{NotBlank.SysBankAccountVo.bankAccountType}")
    @Size(message = "{Size.SysBankAccountVo.bankAccountType}", max = 16)
    private String bankAccountType;

    @ApiModelProperty("账户分类，0本币账户、1外币账户、2在线支付平台")
    private Integer accountCategory;
    /**
     * 银行名称.
     */
    @ApiModelProperty("银行名称 调用辅助资料 后期改为调用基础资料")
    @Size(message = "{Size.SysBankAccountVo.bankName}", max = 200)
    private String bankName;
    /**
     * 银行账户号码.
     */
    @ApiModelProperty("银行账户号码 卡号")
    @NotBlank(message = "{NotBlank.SysBankAccountVo.bankAccount}")
    @Size(message = "{Size.SysBankAccountVo.bankAccount}", max = 60)
    private String bankAccount;
    /**
     * 开户行.
     */
    @ApiModelProperty("开户行")
    @Size(message = "{Size.SysBankAccountVo.bankOfDeposit}", max = 200)
    private String bankOfDeposit;

    @ApiModelProperty("银行银联号")
    private String unionPayNo;
    /**
     * swift账号.
     */
    @ApiModelProperty("swift账号")
    @Size(message = "{Size.SysBankAccountVo.swiftAccount}", max = 60)
    private String swiftAccount;
    /**
     * 银行地址.
     */
    @ApiModelProperty("银行地址")
    @Size(message = "{Size.SysBankAccountVo.bankAddress}", max = 500)
    private String bankAddress;
    /**
     * 备注信息.
     */
    @ApiModelProperty("备注信息")
    @Size(message = "{Size.SysBankAccountVo.remarks}", max = 200)
    private String remarks;
    /**
     * 所属模块id 系统设置时为org_id，客户为客户id，业务伙伴同理
     */
    @ApiModelProperty("所属模块id 系统设置时为org_id，客户为客户id，业务伙伴同理")
    private Long moduleId;
    /**
     * 所属模块
     */
    @ApiModelProperty("所属模块")
    @NotNull(message = "{NotNull.SysBankAccountVo.moduleName}")
    private String moduleName;
    /**
     * 是否默认 0默认1不默认
     */
    @ApiModelProperty("是否默认 0默认1不默认")
    private Integer isDefault;
    /**
     * 二维码或账户确认书文件id
     */
    @ApiModelProperty("二维码文件id,未修改传fileId，删除,修改,新增不用传fileId")
    private Long relatedId;
    /**
     * 银行账户状态0：启用1禁用
     */
    @ApiModelProperty("银行账户状态0：启用1禁用")
    private Integer accountStatus;

    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;

}

