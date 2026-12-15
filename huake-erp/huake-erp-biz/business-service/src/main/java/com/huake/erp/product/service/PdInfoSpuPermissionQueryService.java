package com.huake.erp.product.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.product.dao.PdInfoSpuMapper;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 产品档案查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PRODUCT_ARCHIVES)
@Service
public class PdInfoSpuPermissionQueryService extends AbstractOrderQueryService<PdInfoSpuMapper, PdInfoSpu>
        implements IPanoramaService {

    @Resource
    private PdInfoSpuService pdInfoSpuService;

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        ProductPageSelVo productPage = new ProductPageSelVo();
        productPage.setCategoryId(NumberConstants.LONG_ZERO);
        pdInfoSpuService.productParam(productPage);
        productPage.setOrgId(permissionVo.getOrgId());
        productPage.setUserId(permissionVo.getUserId());
        productPage.setPdId(permissionVo.getOrderId());
        return baseMapper.isPanoramaPermission(productPage);
    }
}
