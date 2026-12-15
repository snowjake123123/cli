package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 银行账号详情Vo
 *
 * @author kimi
 * @since 2022-12-01
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysBankAccountPageVo", description = "SysBankAccountPageVo对象")
public class SysBankAccountPageVo extends BaseVo {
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

    @ApiModelProperty("账户分类")
    private String accountCategoryName;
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
     * 所属组织
     */
    @ApiModelProperty("所属组织")
    private String orgName;
    /**
     * 二维码或账户确认书文件id
     */
    @ApiModelProperty("二维码或账户确认书文件id")
    private Long relatedId;
    /**
     * 所属模块id
     */
    @ApiModelProperty("所属模块id")
    private Long moduleId;
    /**
     * 所属模块
     */
    @ApiModelProperty("所属模块")
    private String moduleName;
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
    /**
     * 附件地址.
     */
    @ApiModelProperty("附件地址")
    private String file;
    /**
     * 营业执照文件是否上传：0已上传1未上传
     */
    @ApiModelProperty("营业执照路径")
    private String businessLicensePath;
    /**
     * 账户确认书文件是否上传：0已上传1未上传
     */
    @ApiModelProperty("账户确认书路径 ")
    private String accountConfirmPath;

    @ApiModelProperty("相关附件")
    private List<BizFileResp> fileResp;
}

