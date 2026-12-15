package com.huake.erp.business.vo.mail;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.SysContactSimpleVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 档案信息
 *
 * @author xiaokang
 * @since 2023-09-06
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
public class MailArchiveInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1729256361283569L;

    @ApiModelProperty("档案类型 (BizSourceBillTypeEnum)58:客户档案 59:供货商 60:承运商 61:服务商")
    private String archivesType;

    @ApiModelProperty("档案类型 (BizSourceBillTypeEnum)58:客户档案 59:供货商 60:承运商 61:服务商")
    private Integer sourceBillType;

    @ApiModelProperty("档案id")
    private Long archivesId;

    @ApiModelProperty("档案名称")
    private String archivesName;

    @ApiModelProperty("档案编码")
    private String archivesCode;

    @ApiModelProperty("档案状态")
    private Integer archivesStatus;

    @ApiModelProperty("联系时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date contactTime;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("1-已建档且包含当前分管人 2-已建档但不包含当前分管人 3-已建档公海客户")
    private Integer archivesFlag;

    @ApiModelProperty("归并邮件id")
    private Long mailId;

    @ApiModelProperty("是否归并 默认否")
    private Boolean isMerger = false;

    @ApiModelProperty("是否公海客户")
    private Boolean isPublic = false;

    @ApiModelProperty("客户回收状态 默认正常")
    private Integer recycleType = 0;

    @ApiModelProperty("档案分管人集合")
    private List<BusinessArchiveChargeUserVo> chargeUserVos = new ArrayList<>();

    @ApiModelProperty("档案联系人集合")
    private List<SysContactSimpleVo> contactVos = new ArrayList<>();

    @ApiModelProperty("档案联系人名称")
    private String contactNames;

    /**
     * 邮件建档信息排序 优先级按客户（正常优先，回收站次优先）、供货商、承运商、服务商
     */
    public static Set<MailArchiveInfo> sort(Set<MailArchiveInfo> finalArchiveInfos) {
        finalArchiveInfos = finalArchiveInfos.stream().sorted(
                        // 1、客户档案优先
                        Comparator.comparing(MailArchiveInfo::getSourceBillType)
                                // 2、私海、公海为第二优先级
                                .thenComparing(MailArchiveInfo::getArchivesFlag, Comparator.nullsLast(Integer::compareTo))
                                // 3、客户回收状态为第三优先级
                                .thenComparing(MailArchiveInfo::getRecycleType)
                                // 4、联系时间优先
                                .thenComparing(MailArchiveInfo::getContactTime, Comparator.nullsLast(Date::compareTo).reversed())
                                // 5、创建时间优先
                                .thenComparing(MailArchiveInfo::getCreateTime, Comparator.nullsLast(Date::compareTo).reversed()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return finalArchiveInfos;
    }

}
