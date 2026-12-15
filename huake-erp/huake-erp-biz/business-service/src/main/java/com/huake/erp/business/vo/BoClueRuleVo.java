package com.huake.erp.business.vo;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.bo.dto.BoBasicsRuleParam;
import com.huake.erp.bo.dto.BoDeduplicationRuleParam;
import com.huake.erp.bo.enums.BoRuleTypeEnum;
import com.huake.erp.business.entity.BoClueRule;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.EdmErrorCode;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author lwk
 * @date 2025/03/06
 */
@EqualsAndHashCode(callSuper = true)
@ApiModel("线索规则设置Vo")
@Setter
@Getter
@ToString(callSuper = true)
public class BoClueRuleVo extends BoClueRule implements Serializable {

    @Serial
    private static final long serialVersionUID = -913847613736732813L;

    /**
     * 自动释放规则
     */
    @ApiModelProperty("自动释放规则")
    private List<BoBasicsRuleParam> autoReleaseRule;
    /**
     * 领取规则
     */
    @ApiModelProperty("领取规则")
    private List<BoBasicsRuleParam> receiveRule;

    /**
     * 去重规则
     */
    @ApiModelProperty("去重规则")
    private BoDeduplicationRuleParam deduplicationRule;

    /**
     * 将实体转为vo
     *
     * @return {@link BoClueRuleVo }
     */
    public BoClueRule convertVoToRule() {
        BoClueRule rule = new BoClueRule();
        BeanUtil.copyProperties(this, rule);
        String ruleParams = switch (BoRuleTypeEnum.getRuleTypeEnum(this.getRuleType())) {
            case AUTO_RELEASE_RULE -> JSON.toJSONString(this.getAutoReleaseRule());
            case RECEIVE_RULE -> JSON.toJSONString(this.getReceiveRule());
            case DEDUPLICATION_RULE -> JSON.toJSONString(this.getDeduplicationRule());
            default -> throw new ServiceException(EdmErrorCode.INCORRECT_RULE_TYPE);
        };
        rule.setRuleParams(ruleParams);
        return rule;
    }
}
