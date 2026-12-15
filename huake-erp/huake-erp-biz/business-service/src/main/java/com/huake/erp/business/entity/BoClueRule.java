package com.huake.erp.business.entity;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.bo.dto.BoBasicsRuleParam;
import com.huake.erp.bo.dto.BoDeduplicationRuleParam;
import com.huake.erp.bo.enums.BoRuleTypeEnum;
import com.huake.erp.business.vo.BoClueRuleVo;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @Author: rex
 * @Description: 线索规则设置表 Entity
 * @Date: 2025-03-05
 */
@EqualsAndHashCode(callSuper = true)
@ApiModel("线索规则设置表 Entity")
@Setter
@Getter
@ToString(callSuper = true)
@TableName("bo_clue_rule")
@Accessors(chain = true)
public class BoClueRule extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 3127516432412919005L;

    /**
     * 线索规则主键id
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "ruleId", value = "线索规则主键id")
    private Long ruleId;

    /**
     * 规则类型,参考 {@link BoRuleTypeEnum}
     */
    @ApiModelProperty(name = "ruleType", value = "规则类型")
    private Integer ruleType;

    /**
     * 规则参数（JSON格式）
     */
    @ApiModelProperty(name = "ruleParams", value = "规则参数（JSON格式）")
    private String ruleParams;

    /**
     * 是否启用
     */
    @ApiModelProperty(name = "isActive", value = "是否启用")
    private Boolean isActive;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;

    /**
     * 将实体转为vo
     *
     * @return {@link BoClueRuleVo }
     */
    public BoClueRuleVo convertRuleToVo() {
        BoClueRuleVo ruleVo = new BoClueRuleVo();
        BeanUtil.copyProperties(this, ruleVo);
        switch (BoRuleTypeEnum.getRuleTypeEnum(this.ruleType)) {
            case AUTO_RELEASE_RULE:
                List<BoBasicsRuleParam> autoReleaseRules = JSON.parseArray(this.ruleParams, BoBasicsRuleParam.class);
                ruleVo.setAutoReleaseRule(autoReleaseRules);
                break;
            case RECEIVE_RULE:
                List<BoBasicsRuleParam> releaseRules = JSON.parseArray(this.ruleParams, BoBasicsRuleParam.class);
                ruleVo.setReceiveRule(releaseRules);
                break;
            case DEDUPLICATION_RULE:
                BoDeduplicationRuleParam deduplicationRule = JSON.parseObject(this.ruleParams, BoDeduplicationRuleParam.class);
                ruleVo.setDeduplicationRule(deduplicationRule);
                break;
            default:
                throw new RuntimeException("规则类型错误");
        }
        return ruleVo;
    }
}
