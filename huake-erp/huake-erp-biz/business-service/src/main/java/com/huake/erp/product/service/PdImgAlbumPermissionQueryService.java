package com.huake.erp.product.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.product.dao.PdImgAlbumMapper;
import com.huake.erp.product.entity.PdImgAlbum;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 产品图集查询服务类
 *
 * @author heyangyang
 * @since 2025-10-11
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PD_IMG_ALBUM)
@Service
public class PdImgAlbumPermissionQueryService extends AbstractOrderQueryService<PdImgAlbumMapper, PdImgAlbum> {
}
