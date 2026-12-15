package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 银行账户信息表(SysBankAccount)实体类
 *
 * @author kimi
 * @since 2022-11-15
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_bank_account")
@ApiModel(value = "SysBankAccount", description = "银行账户实体")
public class SysBankAccount extends BaseModel {
    private static final long serialVersionUID = -90934615243425992L;
    /**
     * 银行账户id
     */
    @ApiModelProperty("银行账户id")
    @TableId(value = "account_id", type = IdType.ASSIGN_ID)
    private Long accountId;
    /**
     * 银行账户编号 系统设置模块通过编码规则生成
     */
    @ApiModelProperty("银行账户编号 系统设置模块通过编码规则生成")
    private String accountCode;
    /**
     * 银行账户名称
     */
    @ApiModelProperty("银行账户名称")
    private String accountName;
    /**
     * 银行账户状态0：启用1禁用
     */
    @ApiModelProperty("银行账户状态0：启用1禁用")
    private Integer accountStatus;
    /**
     * 银行账户类型 例如中行基本户，手动输入
     */
    @ApiModelProperty("银行账户类型 例如中行基本户，手动输入")
    private String bankAccountType;

    @ApiModelProperty("账户分类，0本币账户、1外币账户、2在线支付平台")
    private Integer accountCategory;
    /**
     * 银行名称 调用辅助资料 后期改为调用基础资料
     */
    @ApiModelProperty("银行名称 调用辅助资料 后期改为调用基础资料")
    private String bankName;
    /**
     * 银行账户号码 卡号
     */
    @ApiModelProperty("银行账户号码 卡号")
    private String bankAccount;
    /**
     * 开户行
     */
    @ApiModelProperty("开户行")
    private String bankOfDeposit;

    @ApiModelProperty("银行银联号")
    private String unionPayNo;
    /**
     * 所属模块id 系统设置时为org_id，客户为客户id，业务伙伴同理
     */
    @ApiModelProperty("所属模块id 系统设置时为org_id，客户为客户id，业务伙伴同理")
    private Long moduleId;
    /**
     * 所属模块
     */
    @ApiModelProperty("所属模块")
    private String moduleName;
    /**
     * swift账号
     */
    @ApiModelProperty("swift账号 ")
    private String swiftAccount;
    /**
     * 银行地址
     */
    @ApiModelProperty("银行地址")
    private String bankAddress;
    /**
     * 二维码或账户确认书文件id
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("二维码文件id")
    private Long relatedId;
    /**
     * 备注信息
     */
    @ApiModelProperty("备注信息")
    private String remarks;
    /**
     * 是否默认 0默认1不默认
     */
    @ApiModelProperty("是否默认 0默认1不默认")
    private Integer isDefault;
    private Long orgId;
}

