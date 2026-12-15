package com.huake.erp.business.service.purchase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.purchase.BizProductSpuSnapshotVersionMapper;
import com.huake.erp.business.entity.purchase.version.BizProductSpuSnapshotVersion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 历史版本-订单SPU产品快照 Service 服务类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Slf4j
@Service
public class BizProductSpuSnapshotVersionService extends ServiceImpl<BizProductSpuSnapshotVersionMapper, BizProductSpuSnapshotVersion> {

    public void deleteByVersionId(Long versionId) {
        remove(new LambdaQueryWrapper<BizProductSpuSnapshotVersion>()
                .eq(BizProductSpuSnapshotVersion::getVersionId, versionId));
    }
}
