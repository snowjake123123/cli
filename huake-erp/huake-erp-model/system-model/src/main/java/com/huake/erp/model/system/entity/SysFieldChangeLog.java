package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.FieldType;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 字段变更日志表
 * 用于记录所有业务对象的字段级别变更历史，支持国际化和枚举值翻译
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Getter
@Setter
@ToString
@Accessors(chain = true)
@TableName("sys_field_change_log")
@ApiModel(value = "字段变更日志", description = "记录业务对象字段级别的变更历史")
public class SysFieldChangeLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日志主键ID
     */
    @TableId(value = "log_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("日志主键ID")
    private Long logId;

    /**
     * 批次ID（同一次操作的多个字段变更使用相同的批次ID）
     */
    @ApiModelProperty("批次ID")
    private String batchId;

    /**
     * 链路追踪ID
     */
    @ApiModelProperty("链路追踪ID")
    private String traceId;

    /**
     * 操作类型（UPDATE-修改/CREATE-新增/DELETE-删除/SUBMIT-提交/APPROVE-审核/CANCEL-作废）
     */
    @ApiModelProperty(value = "操作类型", example = "UPDATE")
    private String actionType;

    /**
     * 行为标题（如：修改了单据基本信息、新增了产品）
     */
    @ApiModelProperty(value = "行为标题", example = "修改了单据基本信息")
    private String actionTitle;

    /**
     * 行为标题参数（如：修改了单据基本信息、新增了产品）
     */
    @ApiModelProperty(value = "标题参数信息", example = "多个参数以','分割")
    private String actionTitleParams;

    /**
     * 业务对象（如：SalesInquiry、PurchaseOrder）
     */
    @ApiModelProperty(value = "业务对象", example = "SalesInquiry", required = true)
    private String entityName;

    /**
     * 业务主键 ID
     */
    @ApiModelProperty(value = "业务主键ID", required = true)
    private Long entityId;

    /**
     * 修改的字段名（对应数据库或实体类属性）
     */
    @ApiModelProperty(value = "字段名", example = "userName", required = true)
    private String fieldKey;

    /**
     * 字段中文名称（如：询价单金额）
     */
    @ApiModelProperty(value = "字段中文名称", example = "用户名称")
    private String fieldLabel;

    /**
     * 字段国际化key（用于多语言翻译）
     */
    @ApiModelProperty(value = "字段国际化key", example = "field.user.name")
    private String fieldLabelI18n;

    /**
     * 字段类型（STRING/NUMBER/DATE/ENUM/BOOLEAN）
     */
    @ApiModelProperty(value = "字段类型", example = "STRING")
    private String fieldType;

    /**
     * 修改前的值（原始值）
     */
    @ApiModelProperty(value = "修改前的值（原始值）", example = "张三")
    private String oldValue;

    /**
     * 修改后的值（原始值）
     */
    @ApiModelProperty(value = "修改后的值（原始值）", example = "张三丰")
    private String newValue;

    /**
     * 枚举类型（如：UserStatus、OrderStatus，用于枚举值翻译）
     */
    @ApiModelProperty(value = "枚举类型", example = "UserStatus")
    private String enumType;

    /**
     * 操作人 ID
     */
    @ApiModelProperty("操作人ID")
    private Long operatorId;

    /**
     * 操作人姓名
     */
    @ApiModelProperty("操作人姓名")
    private String operatorName;

    /**
     * 操作IP地址
     */
    @ApiModelProperty("操作IP地址")
    private String remoteAddr;

    /**
     * 租户ID
     */
    @ApiModelProperty("租户ID")
    private Long tenantId;

    /**
     * 操作时间/创建时间
     */
    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 主表实体名称（当记录从表变更时，此字段指向主表）
     * 例如：当记录产品变更时，masterEntityName = "InqSaleInquiry"
     */
    @ApiModelProperty(value = "主表实体名称")
    private String masterEntityName;

    /**
     * 主表实体ID（当记录从表变更时，此字段指向主表记录ID）
     */
    @ApiModelProperty(value = "主表实体ID")
    private Long masterEntityId;

    /**
     * 从表记录标识符（用于显示"产品名称: xxx"等信息）
     */
    @ApiModelProperty(value = "从表记录标识符")
    private String detailIdentifier;

    /**
     * 从表记录标识符字段（用于显示"产品名称: xxx"等信息）
     */
    @ApiModelProperty(value = "从表记录标识符字段")
    private String detailIdentifierField;

    /**
     * 从表记录标识符枚举（用于显示"产品名称: xxx"等信息）
     */
    @ApiModelProperty(value = "从表记录标识符枚举")
    private String detailIdentifierEnum;


    public void fillField(String fieldKey, String fieldLabel, String fieldLabelI18n, FieldType fieldType, String enumType) {
        this.fieldKey = fieldKey;
        this.fieldLabel = fieldLabel;
        this.fieldLabelI18n = fieldLabelI18n;
        this.fieldType = fieldType.name();
        this.enumType = enumType;
    }


    public void fillField(String fieldKey, String fieldLabel, String fieldLabelI18n, FieldType fieldType) {
        this.fieldKey = fieldKey;
        this.fieldLabel = fieldLabel;
        this.fieldLabelI18n = fieldLabelI18n;
        this.fieldType = fieldType.name();
    }

}
