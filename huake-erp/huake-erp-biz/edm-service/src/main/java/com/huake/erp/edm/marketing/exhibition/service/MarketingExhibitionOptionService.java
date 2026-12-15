package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionOptionMapper;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionOption;
import com.huake.erp.model.edm.enums.MarketingExhibitionOptionTypeEnum;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionOptionListReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionOptionRespVo;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 展会公共选项服务。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Service
public class MarketingExhibitionOptionService extends ServiceImpl<MarketingExhibitionOptionMapper, MarketingExhibitionOption> {

    /**
     * 分页查询展会类别、频次、期数选项。
     *
     * @param reqVo 查询条件
     * @return 选项分页
     */
    public Page<MarketingExhibitionOptionRespVo> page(MarketingExhibitionOptionListReqVo reqVo) {
        if (Objects.isNull(reqVo) || !MarketingExhibitionOptionTypeEnum.contains(reqVo.getOptionType())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_OPTION_INVALID);
        }
        return baseMapper.findPage(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
    }

    /**
     * 校验并返回指定类型的公共选项。
     *
     * @param optionId   选项 ID
     * @param optionType 选项类型
     * @return 公共选项
     */
    public MarketingExhibitionOption requireOption(Long optionId, MarketingExhibitionOptionTypeEnum optionType) {
        if (Objects.isNull(optionType) || Objects.isNull(optionId)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_OPTION_INVALID);
        }
        MarketingExhibitionOption option = getOne(new LambdaQueryWrapper<MarketingExhibitionOption>()
                .eq(MarketingExhibitionOption::getId, optionId)
                .eq(MarketingExhibitionOption::getOptionType, optionType.getCode()), false);
        if (Objects.isNull(option)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_OPTION_INVALID);
        }
        return option;
    }

    /**
     * 按期数名称创建或复用公共期数选项。
     *
     * @param periodName 期数名称
     * @param orgId      当前组织 ID
     * @return 期数选项
     */
    public MarketingExhibitionOption createOrReusePeriod(String periodName, Long orgId) {
        String name = CharSequenceUtil.trim(periodName);
        if (CharSequenceUtil.isBlank(name)) {
            return null;
        }
        MarketingExhibitionOption existed = getOne(new LambdaQueryWrapper<MarketingExhibitionOption>()
                .eq(MarketingExhibitionOption::getOptionType, MarketingExhibitionOptionTypeEnum.PERIOD.getCode())
                .eq(MarketingExhibitionOption::getOptionName, name), false);
        if (Objects.nonNull(existed)) {
            return existed;
        }

        baseMapper.restoreByTypeName(MarketingExhibitionOptionTypeEnum.PERIOD.getCode(), name);
        existed = getOne(new LambdaQueryWrapper<MarketingExhibitionOption>()
                .eq(MarketingExhibitionOption::getOptionType, MarketingExhibitionOptionTypeEnum.PERIOD.getCode())
                .eq(MarketingExhibitionOption::getOptionName, name), false);
        if (Objects.nonNull(existed)) {
            return existed;
        }

        Long optionId = IdWorker.getId();
        MarketingExhibitionOption option = new MarketingExhibitionOption();
        option.setId(optionId);
        option.setOptionType(MarketingExhibitionOptionTypeEnum.PERIOD.getCode());
        option.setOptionName(name);
        option.setSortNo(0);
        option.setSystemFlag(0);
        option.setOrgId(orgId);
        save(option);
        return option;
    }
}
