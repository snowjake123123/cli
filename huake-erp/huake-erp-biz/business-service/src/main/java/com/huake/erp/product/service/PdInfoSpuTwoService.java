package com.huake.erp.product.service;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.product.dao.PdInfoSpuMapper;
import com.huake.erp.product.enums.ProductTypeEnum;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.resp.PdInfoSpuBrandVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.DocCategoryAuthorizeService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author huixiao.song
 * @date 2024-10-15
 * @desc
 */
@Slf4j
@Service
public class PdInfoSpuTwoService {

    @Resource
    private DocCategoryAuthorizeService categoryAuthorizeService;

    @Resource
    private PdInfoSpuMapper pdInfoSpuMapper;

    /**
     * 查询权限产品集
     *
     * @return 产品集
     */
    public List<Long> queryPermissionPdIdList() {
        // 查询产品分类授权信息
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> authCategoryIds = categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        if (CollectionUtils.isEmpty(authCategoryIds) && !user.isOrgGeneralManager()) {
            return Collections.emptyList();
        }

        // 查询授权产品集
        ProductPageSelVo productPageSelVo = new ProductPageSelVo();
        productPageSelVo.setCategoryIds(authCategoryIds);
        productPageSelVo.setCategoryId(null);
        productPageSelVo.setOrgId(user.getOrgId());
        productPageSelVo.setPdTypeList(Collections.singletonList(ProductTypeEnum.ON_SALE.getType()));

        return pdInfoSpuMapper.queryPermissionPdIdList(productPageSelVo);
    }

    /**
     * 根据产品ID集获取对应的品牌信息
     *
     * @param pdIds 产品ID集
     * @return 品牌信息集
     */
    public List<PdInfoSpuBrandVo> queryPdBrandByPdIds(List<Long> pdIds) {
        if (CollectionUtils.isEmpty(pdIds)) {
            return Collections.emptyList();
        }
        return pdInfoSpuMapper.queryPdBrandByPdIds(pdIds);
    }

    public Map<Long, PdInfoSpuBrandVo> getBrandMapByPdIds(List<Long> pdIds) {
        List<PdInfoSpuBrandVo> pdInfoSpuBrandVos = queryPdBrandByPdIds(pdIds);
        return pdInfoSpuBrandVos.stream().collect(Collectors.toMap(PdInfoSpuBrandVo::getPdId, Function.identity()));
    }

}
