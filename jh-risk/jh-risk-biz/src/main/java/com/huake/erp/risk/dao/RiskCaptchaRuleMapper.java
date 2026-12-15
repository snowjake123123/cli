package com.huake.erp.risk.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskCaptchaRule;
import com.huake.erp.risk.model.vo.req.RiskCaptchaRuleReqVo;
import com.huake.erp.risk.model.vo.resp.RiskCaptchaRuleRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 风控-人机交互验证规则表(RiskCaptchaRule)数据库访问层
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Mapper
public interface RiskCaptchaRuleMapper extends JhBaseMapper<RiskCaptchaRule> {

    /**
     * 验证规则分页查询(关联模块名)
     *
     * @param page 分页对象
     * @param vo   查询条件
     * @return 分页结果
     */
    Page<RiskCaptchaRuleRespVo> selectCaptchaRulePage(Page<RiskCaptchaRuleRespVo> page,
                                                     @Param("vo") RiskCaptchaRuleReqVo vo);

}