package com.huake.erp.wecom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 企微可信域名归属验证文件。
 *
 * <p>文件体积很小，原始字节直接保存在数据库中，不进入通用文件、OSS或MinIO体系。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true, exclude = "fileContent")
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_domain_verification")
public class WecomDomainVerification extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 域名验证记录主键。
     */
    @TableId(value = "verification_id", type = IdType.ASSIGN_ID)
    private Long verificationId;

    /**
     * ERP组织ID。首次接入时先归属组织草稿，创建企微应用后仍保留该归属。
     */
    private Long orgId;

    /**
     * 企微应用配置主键；域名接入草稿阶段为空。
     */
    private Long corpAppId;

    /**
     * 待验证或已启用的可信域名，不包含协议、端口和路径。
     */
    private String trustedDomain;

    /**
     * 企业微信下发的验证文件名。
     */
    private String fileName;

    /**
     * 验证文件原始字节。
     */
    private byte[] fileContent;

    /**
     * 验证文件内容SHA-256摘要。
     */
    private String contentSha256;

    /**
     * 验证状态：0待验证、1已启用、2已停用、3验证失败。
     */
    private Integer verifyStatus;

    /**
     * 最近一次外部访问检测时间。
     */
    private Date lastVerifyTime;

    /**
     * 最近一次检测结果说明，不保存底层异常或敏感信息。
     */
    private String lastVerifyMessage;
}
