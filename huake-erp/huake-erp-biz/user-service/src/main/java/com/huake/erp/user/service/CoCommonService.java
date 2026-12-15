package com.huake.erp.user.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.entity.CoDocumentCategory;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.user.constant.InitConstant;
import com.huake.erp.user.dao.CoCommonMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
 * 协同办公公用类
 *
 * @author heyangyang
 * @since 2023-10-24
 */

@Service
@Slf4j
public class CoCommonService extends ServiceImpl<CoCommonMapper, CoDocumentCategory> {

    /**
     * 初始化协同办公-我的文档分类信息
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    public void initCoCategory(Long tenantId, Long orgId) {
        log.info("Initialize Co-working - My document classification information");
        CoDocumentCategory coDocumentCategory = initData(tenantId, orgId);
        save(coDocumentCategory);
    }

    /**
     * 封装数据
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     * @return 文档分类初始化信息
     */
    public CoDocumentCategory initData(Long tenantId, Long orgId) {
        CoDocumentCategory coDocumentCategory = new CoDocumentCategory();
        coDocumentCategory.setCategoryCnName(InitConstant.CATEGORY_NAME);
        coDocumentCategory.setCategoryEnName(StringUtils.EMPTY);
        coDocumentCategory.setParentId(0L);
        coDocumentCategory.setRemarks(StringUtils.EMPTY);
        coDocumentCategory.setOrgId(orgId);
        coDocumentCategory.setInit(Boolean.TRUE);
        coDocumentCategory.setSort(NumberConstants.ONE);
        coDocumentCategory.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        coDocumentCategory.setTenantId(tenantId);
        coDocumentCategory.setCreateBy(CommonConstants.SYSTEM_BY);
        coDocumentCategory.setCreateTime(new Date());
        coDocumentCategory.setUpdateBy(CommonConstants.SYSTEM_BY);
        coDocumentCategory.setUpdateTime(new Date());
        return coDocumentCategory;
    }

}
