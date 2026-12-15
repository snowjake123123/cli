package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.enums.OrderRemarkOperationEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.dao.WmsOrderRemarkLogMapper;
import com.huake.erp.wms.entity.WmsOrderRemarkLog;
import com.huake.erp.wms.vo.req.WmsOrderRemarkLogPageReq;
import com.huake.erp.wms.vo.resp.WmsOrderRemarkLogPageVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 业务-订单备注传递记录表(WmsOrderRemark) 服务实现类
 *
 * @author zhangfan
 * @since 2024-04-15
 */
@Service
public class WmsOrderRemarkLogService extends ServiceImpl<WmsOrderRemarkLogMapper, WmsOrderRemarkLog> {

    @Resource
    private SysUserQueryService sysUserQueryService;

    public BaseResult<Page<WmsOrderRemarkLogPageVo>> queryPageRemarkLog(WmsOrderRemarkLogPageReq req) {
        Page<WmsOrderRemarkLogPageVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<WmsOrderRemarkLogPageVo> result = baseMapper.queryPageRemarkLog(page, req);
        if (!result.getRecords().isEmpty()) {
            List<WmsOrderRemarkLogPageVo> records = result.getRecords();
            List<Long> createUsers = new ArrayList<>();
            for (WmsOrderRemarkLogPageVo re : records) {
                createUsers.add(re.getCreateBy());
            }
            Map<Long, SysUser> userMap = sysUserQueryService.getUserMapByUserIds(createUsers);
            for (WmsOrderRemarkLogPageVo pageVo : records) {
                pageVo.setOperationTypeName(OrderRemarkOperationEnum.getDescByValue(pageVo.getOperationType()));
                pageVo.setCreateName(userMap.get(pageVo.getCreateBy()).getRealName());
            }
        }
        return BaseResult.ofSuccess(result);
    }
}

